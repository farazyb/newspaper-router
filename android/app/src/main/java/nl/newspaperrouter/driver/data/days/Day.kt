package nl.newspaperrouter.driver.data.days

import java.time.LocalDate

/** One BAG address, with the [letter] and [addition] that follow its house [number]. */
data class DeliveryPoint(
    val street: String,
    val number: Int,
    val letter: String,
    val addition: String,
    val postcode: String,
    val city: String,
) {
    /** The address as BAG writes it, e.g. `Markerkant 12 6-20, 1314AK Almere`; no postcode when BAG has none. */
    fun address(): String {
        val houseNumber = "$number$letter" + if (addition.isEmpty()) "" else "-$addition"
        val place = listOf(postcode, city).filter { it.isNotEmpty() }.joinToString(" ")
        return "$street $houseNumber, $place"
    }
}

/**
 * One newspaper line of a stop: the title's [code], the printed [count] or `null` when none is printed, and the
 * delivery [days] and subscriber [name] as printed, empty when the line has none.
 */
data class Title(val code: String, val count: Int? = null, val days: String = "", val name: String = "")

/**
 * One delivery point of a route list, with a [titles] entry for each newspaper to deliver there. [street] and [number]
 * are as printed; [deliveryPoint] is the BAG address they match, or `null` when no address matched. [notes] are the
 * printed lines about the stop, and [newSubscriber] says that a mutation on the sheet announces one at this address.
 */
data class Stop(
    val street: String,
    val number: String,
    val titles: List<Title>,
    val deliveryPoint: DeliveryPoint? = null,
    val notes: List<String> = emptyList(),
    val newSubscriber: Boolean = false,
)

/**
 * One route list: the [stops] of a district on a delivery date, in PDF order, and the [mutations] lines of the sheet
 * that flag no stop; [id] stays when it is shared again.
 */
data class Day(
    val districtCode: String,
    val districtName: String,
    val deliveryDate: LocalDate,
    val stops: List<Stop>,
    val id: Long,
    val mutations: List<String> = emptyList(),
)
