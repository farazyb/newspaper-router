package nl.newspaperrouter.driver.ui.days

import nl.newspaperrouter.driver.data.days.Day
import nl.newspaperrouter.driver.data.days.Stop

/** One item of the day screen's list; a stop card is one item per stop, so long days stay fast to scroll. */
internal sealed interface DayRow {
    data object Heading : DayRow
    data object Districts : DayRow
    data class DistrictName(val day: Day) : DayRow
    data class Mutations(val lines: List<String>) : DayRow
    data class StreetName(val name: String, val isFirst: Boolean) : DayRow
    data class StopLine(val day: Day, val stop: Stop, val isFirst: Boolean, val isLast: Boolean) : DayRow
}

/** The list of a day with the route lists [days]. */
internal fun dayRows(days: List<Day>): List<DayRow> =
    listOf(DayRow.Heading, DayRow.Districts) + days.flatMap(::districtRows)

private fun districtRows(day: Day): List<DayRow> = buildList {
    add(DayRow.DistrictName(day))
    if (day.mutations.isNotEmpty()) add(DayRow.Mutations(day.mutations))
    streets(day.stops).forEachIndexed { street, stops ->
        val name = stops.firstNotNullOfOrNull { it.deliveryPoint?.street } ?: stops.first().street
        add(DayRow.StreetName(name, isFirst = street == 0 && day.mutations.isEmpty()))
        stops.forEachIndexed { index, stop -> add(DayRow.StopLine(day, stop, index == 0, index == stops.lastIndex)) }
    }
}

/** The stops of each run along one printed street, in PDF order. */
private fun streets(stops: List<Stop>): List<List<Stop>> = buildList<MutableList<Stop>> {
    stops.forEach { stop ->
        if (lastOrNull()?.first()?.street != stop.street) add(mutableListOf())
        last().add(stop)
    }
}
