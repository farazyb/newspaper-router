package nl.newspaperrouter.driver.ui.days

import nl.newspaperrouter.driver.data.address.CheckedStop
import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.Stop
import nl.newspaperrouter.driver.data.driver.DriverCode
import java.time.LocalDate

/** Whether the days could be loaded. */
enum class LoadState { LOADING, LOADED, FAILED }

/** How the last upload went. */
enum class UploadState { IDLE, UPLOADING, NOT_A_ROUTE_LIST, DISTRICT_NOT_FOUND, ADDRESSES_UNAVAILABLE, FAILED }

/** What the address check of a stop ended with that the driver still has to hear. */
enum class CheckNotice { LINE_ALREADY_RESOLVED, STOP_GONE }

/** A button of the day screen's bar; [ADD] is the round plus button, [CHECK] checks the missing addresses. */
enum class BarControl { PICK, ADD, TRY_AGAIN, CHECK }

/** What the Route lists screen shows. */
data class DaysUiState(
    val load: LoadState = LoadState.LOADING,
    val days: List<Day> = emptyList(),
    val upload: UploadState = UploadState.IDLE,
    val driverCode: DriverCode? = null,
    val checkNotice: CheckNotice? = null,
    /** The date picked from the date chips, or `null` for the newest one. */
    val selectedDate: LocalDate? = null,
    /** The stops whose address the driver tapped open. */
    val expanded: Set<CheckedStop> = emptySet(),
    /** The button that started the running upload, `null` for a shared file. */
    val uploadButton: BarControl? = null,
    /** Whether the running load was started by Try again. */
    val isRetryingLoad: Boolean = false,
    /** How many uploads have opened their day, so the screen starts each one at its top. */
    val openedUploads: Int = 0,
    /** The stops the driver picked an address for, which stays shown on their row. */
    val picked: Set<CheckedStop> = emptySet(),
) {
    /** The delivery dates there are route lists for, newest first. */
    val dates: List<LocalDate> get() = days.map { it.deliveryDate }.distinct().sortedDescending()

    /** The date on screen, or `null` without route lists. */
    val shownDate: LocalDate? get() = selectedDate?.takeIf { it in dates } ?: dates.firstOrNull()

    /** The route lists of [shownDate], in district order. */
    val shownDays: List<Day> get() = daysOn(shownDate)

    /** The route lists delivered on [date], in district order. */
    fun daysOn(date: LocalDate?): List<Day> = days.filter { it.deliveryDate == date }.sortedBy { it.districtCode }
}

/** These days with [day] in place of the one it replaces, newest date first. */
fun List<Day>.with(day: Day): List<Day> = (filterNot { it.id == day.id } + day)
    .sortedWith(compareByDescending<Day> { it.deliveryDate }.thenBy { it.districtCode })

/** Names [stop] of this route list for the address check. */
fun Day.checkedStop(stop: Stop) = CheckedStop(id, stop.street, stop.number, stop.titles.map { it.code })

/** The stops that still have no address, in the order shown. */
fun List<Day>.openStops(): List<CheckedStop> =
    flatMap { day -> day.stops.filter { it.deliveryPoint == null }.map(day::checkedStop) }
