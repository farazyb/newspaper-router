package nl.newspaperrouter.driver.ui.days

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.newspaperrouter.driver.data.days.DaysRepository
import nl.newspaperrouter.driver.data.days.UploadResult
import nl.newspaperrouter.driver.data.driver.DriverRepository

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
    private var lastPdf: ByteArray? = null

    /** Current screen state. */
    val uiState: StateFlow<DaysUiState> = mutableUiState.asStateFlow()

    /** Loads the driver code and the days, showing [LoadState.LOADING] while it waits. */
    fun refresh() {
        mutableUiState.update { it.copy(load = LoadState.LOADING) }
        viewModelScope.launch(dispatcher) { load() }
    }

    /** Uploads the PDF behind [file]; a second upload waits for the one running. */
    fun upload(file: Uri) {
        viewModelScope.launch(dispatcher) {
            readPdf(file)?.let { send(it) }
        }
    }

    /** Uploads the file of the last failed upload again. */
    fun retryUpload() {
        lastPdf?.let { pdf -> viewModelScope.launch(dispatcher) { send(pdf) } }
    }

    private suspend fun load() {
        val days = repository.fetchDays()
        val driverCode = driverRepository.fetchDriverCode()
        mutableUiState.update {
            it.copy(
                load = if (days == null) LoadState.FAILED else LoadState.LOADED,
                days = days ?: it.days,
                driverCode = driverCode ?: it.driverCode,
            )
        }
    }

    private suspend fun send(pdf: ByteArray) {
        uploading.withLock {
            lastPdf = pdf
            mutableUiState.update { it.copy(upload = UploadState.UPLOADING) }
            val result = repository.upload(pdf)
            mutableUiState.update { it.copy(upload = result.toUploadState()) }
            if (result == UploadResult.UPLOADED) load()
        }
    }
}

private fun UploadResult.toUploadState() = when (this) {
    UploadResult.UPLOADED -> UploadState.IDLE
    UploadResult.NOT_A_ROUTE_LIST -> UploadState.NOT_A_ROUTE_LIST
    UploadResult.FAILED -> UploadState.FAILED
}
