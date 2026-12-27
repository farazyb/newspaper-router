package nl.newspaperrouter.driver.ui.days

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.DaysRepository
import nl.newspaperrouter.driver.data.days.UploadResult
import nl.newspaperrouter.driver.data.driver.DriverRepository
import java.io.IOException
import java.time.LocalDate

/**
 * Holds the Route lists screen state; loads days from [repository] and the driver code from [driverRepository],
 * and reads a picked or shared file with [readPdf], all on [dispatcher].
 */
class DaysViewModel(
    private val repository: DaysRepository,
    private val driverRepository: DriverRepository,
    private val readPdf: (Uri) -> ByteArray?,
    private val dispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DaysUiState())
    private val uploading = Mutex()
    private val loading = Mutex()
    private var lastPdf: ByteArray? = null
    private var pickButton: BarControl? = null

    /** Current screen state. */
    val uiState: StateFlow<DaysUiState> = mutableUiState.asStateFlow()

    /** Loads the driver code and the days, showing [LoadState.LOADING] while it waits. */
    fun refresh() {
        mutableUiState.update { it.copy(load = LoadState.LOADING) }
        viewModelScope.launch(dispatcher) {
            loading.withLock {
                val days = repository.fetchDays()
                val driverCode = driverRepository.fetchDriverCode()
                mutableUiState.update {
                    it.copy(
                        load = if (days == null) LoadState.FAILED else LoadState.LOADED,
                        days = days ?: it.days,
                        driverCode = driverCode ?: it.driverCode,
                        isRetryingLoad = false,
                    )
                }
            }
        }
    }

    /** Notes that [button] opened the file picker, so the upload of the picked file is shown in it. */
    fun pickFrom(button: BarControl) {
        pickButton = button
    }

    /**
     * Uploads the PDF behind [file]; a second upload waits for the one running. A file [readPdf] gives nothing for or
     * cannot read, such as one above the size limit or one the sender withdrew, is shown as not a route list.
     * [isPicked] says the file came from the picker, so the button that opened it shows the upload.
     */
    fun upload(file: Uri, isPicked: Boolean = false) = send(pickButton.takeIf { isPicked }) { readPdf.orNull(file) }

    /** Uploads the file of the last failed upload again, or else loads the days again. */
    fun tryAgain() {
        val upload = uiState.value.upload
        if (upload == UploadState.FAILED || upload == UploadState.ADDRESSES_UNAVAILABLE) {
            lastPdf?.let { pdf -> send(BarControl.TRY_AGAIN) { pdf } }
        } else {
            mutableUiState.update { it.copy(isRetryingLoad = true) }
            refresh()
        }
    }

    /** Shows the [day] the server answered with after an address was saved for [stop], and keeps it open. */
    fun addressSaved(stop: CheckedStop, day: Day) {
        viewModelScope.launch(dispatcher) {
            loading.withLock {
                mutableUiState.update { it.copy(days = it.days.with(day), picked = it.picked + stop) }
            }
        }
    }

    /** Forgets everything of the driver that was joined, so the next driver on this phone starts clean. */
    fun reset() {
        viewModelScope.coroutineContext.cancelChildren()
        lastPdf = null
        mutableUiState.value = DaysUiState()
    }

    /** Shows [notice] about the last address check, or none. */
    fun showCheckNotice(notice: CheckNotice?) {
        mutableUiState.update { it.copy(checkNotice = notice) }
    }

    /** Shows the route lists delivered on [date]. */
    fun selectDate(date: LocalDate) {
        mutableUiState.update { it.copy(selectedDate = date) }
    }

    /** Opens the address of [stop] on its row, or closes it again. */
    fun toggleAddress(stop: CheckedStop) {
        mutableUiState.update {
            it.copy(expanded = if (stop in it.expanded) it.expanded - stop else it.expanded + stop)
        }
    }

    private fun send(button: BarControl?, pdf: () -> ByteArray?) {
        viewModelScope.launch(dispatcher) {
            uploading.withLock {
                mutableUiState.update {
                    it.copy(upload = UploadState.UPLOADING, uploadButton = button, checkNotice = null)
                }
                val bytes = pdf()
                lastPdf = bytes
                val result = bytes?.let { repository.upload(it) } ?: UploadResult.NotARouteList
                mutableUiState.update { it.copy(upload = result.toUploadState()) }
                if (result is UploadResult.Uploaded) open(result.day)
            }
        }
    }

    private suspend fun open(day: Day) = loading.withLock {
        mutableUiState.update {
            it.copy(
                load = LoadState.LOADED,
                days = it.days.with(day),
                selectedDate = day.deliveryDate,
                openedUploads = it.openedUploads + 1,
            )
        }
    }
}

private fun UploadResult.toUploadState() = when (this) {
    is UploadResult.Uploaded -> UploadState.IDLE
    UploadResult.NotARouteList -> UploadState.NOT_A_ROUTE_LIST
    UploadResult.DistrictNotFound -> UploadState.DISTRICT_NOT_FOUND
    UploadResult.AddressesUnavailable -> UploadState.ADDRESSES_UNAVAILABLE
    UploadResult.Failed -> UploadState.FAILED
}

private fun ((Uri) -> ByteArray?).orNull(file: Uri): ByteArray? = try {
    this(file)
} catch (_: IOException) {
    null
} catch (_: SecurityException) {
    null
}
