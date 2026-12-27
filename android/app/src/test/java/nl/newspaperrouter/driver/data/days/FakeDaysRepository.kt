package nl.newspaperrouter.driver.data.days

import java.time.LocalDate

val almerePoort = Day(
    districtCode = "1315 900",
    districtName = "Almere Poort",
    deliveryDate = LocalDate.of(2026, 5, 23),
    stops = listOf(
        Stop("TESTSTRAAT", "307", listOf(Title("NRC"))),
        Stop("TESTSTRAAT", "317", listOf(Title("HFD"), Title("HP"))),
        Stop("TESTZICHT", "5", listOf(Title("AD"))),
    ),
    id = 1,
)

val almerePoortWithAddresses = almerePoort.copy(
    stops = listOf(
        Stop(
            "LISELOTT LINSENHOFFSTR",
            "3",
            listOf(Title("HFD")),
            DeliveryPoint("Liselott Linsenhoffstraat", 3, "", "", "1361CH", "Almere"),
        ),
        Stop("LISELOTT LINSENHOFFSTR", "10", listOf(Title("NRC"))),
        Stop(
            "MARKERKANT 12",
            "6 20",
            listOf(Title("TEL")),
            DeliveryPoint("Markerkant 12", 6, "", "20", "1314AK", "Almere"),
        ),
        Stop(
            "AUDRE LORDESTR",
            "1 A",
            listOf(Title("AD")),
            DeliveryPoint("Audre Lordestraat", 1, "A", "", "1349NC", "Almere"),
        ),
    ),
)

/** Serves [days] and answers each upload with the next of [uploadResults], remembering the uploaded files. */
class FakeDaysRepository(
    private val days: List<Day>? = emptyList(),
    private val uploadResults: MutableList<UploadResult> = mutableListOf(UploadResult.Uploaded(almerePoort)),
) : DaysRepository {
    val uploads = mutableListOf<List<Byte>>()
    var fetches = 0

    override suspend fun fetchDays(): List<Day>? {
        fetches += 1
        return days
    }

    override suspend fun upload(pdf: ByteArray): UploadResult {
        uploads += pdf.toList()
        return uploadResults.removeFirst()
    }
}
