package nl.newspaperrouter.driver.data.days

import java.time.LocalDate

/** One delivery point of a route list, with the [titles] to deliver there. */
data class Stop(val street: String, val number: String, val titles: List<String>)

/** One route list: the [stops] of a district on a delivery date, in PDF order. */
data class Day(val districtCode: String, val districtName: String, val deliveryDate: LocalDate, val stops: List<Stop>)
