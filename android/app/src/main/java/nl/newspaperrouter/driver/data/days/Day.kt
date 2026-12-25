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
 * One delivery point of a route list, with the [titles] to deliver there. [street] and [number] are as printed;
 * [deliveryPoint] is the BAG address they match, or `null` when no address matched.
 */
data class Stop(
    val street: String,
    val number: String,
    val titles: List<String>,
    val deliveryPoint: DeliveryPoint? = null,
)

/** One route list: the [stops] of a district on a delivery date, in PDF order; [id] stays when it is shared again. */
data class Day(
    val districtCode: String,
    val districtName: String,
    val deliveryDate: LocalDate,
    val stops: List<Stop>,
    val id: Long,
)
