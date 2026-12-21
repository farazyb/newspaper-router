package nl.newspaperrouter.driver.ui.days

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.newspaperrouter.driver.data.days.DaysRepository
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

    /** Current screen state. */
    val uiState: StateFlow<DaysUiState> = mutableUiState.asStateFlow()

    /** Loads the driver code and the days, showing [LoadState.LOADING] while it waits. */
    fun refresh(): Unit = TODO()

    /** Uploads the PDF behind [file]; a second upload waits for the one running. */
    fun upload(file: Uri): Unit = TODO()

    /** Uploads the file of the last failed upload again. */
    fun retryUpload(): Unit = TODO()
}
