package nl.newspaperrouter.driver.data.days

import java.time.LocalDate

val vouwwijk = Day(
    districtCode = "9901 100",
    districtName = "Vouwwijk",
    deliveryDate = LocalDate.of(2026, 12, 24),
    stops = listOf(
        Stop(
            "VOUWPAD",
            "1",
            listOf(Title("TEL", days = "ZA", name = "Jansma")),
            DeliveryPoint("Vouwpad", 1, "", "", "0123AB", "Voorbeeldstad"),
        ),
        Stop("VOUWPAD", "3", listOf(Title("NRC", days = "DO-ZA"), Title("AD", count = 3, name = "Kiosk Vouwpad"))),
        Stop("DRUKKERSLN", "5", listOf(Title("HP", count = 1))),
    ),
    id = 1,
)

val inkthaven = Day(
    districtCode = "9901 200",
    districtName = "Inkthaven",
    deliveryDate = LocalDate.of(2026, 12, 24),
    stops = listOf(
        Stop(
            "LETTERKD",
            "2",
            listOf(Title("VK")),
            DeliveryPoint("Letterkade", 2, "", "", "0123CD", "Voorbeeldstad"),
        ),
    ),
    id = 2,
)

/** Vouwwijk two days earlier, with every address found. */
val vouwwijkEarlier = vouwwijk.copy(
    deliveryDate = LocalDate.of(2026, 12, 22),
    stops = vouwwijk.stops.take(1),
    id = 3,
)
