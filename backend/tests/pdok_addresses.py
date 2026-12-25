from backend.days.domain.register_address import RegisterAddress
from backend.days.domain.register_district import RegisterDistrict

LISELOTT_LINSENHOFFSTRAAT_1 = RegisterAddress(
    bag_address_id="0034200000099691",
    street="Liselott Linsenhoffstraat",
    short_street="Liselott Linsenhoffstr",
    number=1,
    letter="",
    addition="",
    postcode="1361CH",
    city="Almere",
    latitude=52.34353266,
    longitude=5.14921357,
)

LISELOTT_LINSENHOFFSTRAAT_3 = RegisterAddress(
    bag_address_id="0034200000099694",
    street="Liselott Linsenhoffstraat",
    short_street="Liselott Linsenhoffstr",
    number=3,
    letter="",
    addition="",
    postcode="1361CH",
    city="Almere",
    latitude=52.34347794,
    longitude=5.14920922,
)

MARKERKANT_12_6_20 = RegisterAddress(
    bag_address_id="0034200000043263",
    street="Markerkant 12",
    short_street="Markerkant 12",
    number=6,
    letter="",
    addition="20",
    postcode="1314AK",
    city="Almere",
    latitude=52.38640144,
    longitude=5.21572058,
)

MARKERKANT_12_6_21 = RegisterAddress(
    bag_address_id="0034200000043264",
    street="Markerkant 12",
    short_street="Markerkant 12",
    number=6,
    letter="",
    addition="21",
    postcode="1314AK",
    city="Almere",
    latitude=52.38634296,
    longitude=5.21568621,
)

AUDRE_LORDESTRAAT_1_A = RegisterAddress(
    bag_address_id="0034200000111452",
    street="Audre Lordestraat",
    short_street="Audre Lordestr",
    number=1,
    letter="A",
    addition="",
    postcode="1349NC",
    city="Almere",
    latitude=52.33741382,
    longitude=5.34083228,
)

AUDRE_LORDESTRAAT_1_B = RegisterAddress(
    bag_address_id="0034200000114753",
    street="Audre Lordestraat",
    short_street="Audre Lordestr",
    number=1,
    letter="B",
    addition="",
    postcode="1349NC",
    city="Almere",
    latitude=52.33732463,
    longitude=5.34086754,
)

AUDRE_LORDESTRAAT_2 = RegisterAddress(
    bag_address_id="0034200000107168",
    street="Audre Lordestraat",
    short_street="Audre Lordestr",
    number=2,
    letter="",
    addition="",
    postcode="1349NC",
    city="Almere",
    latitude=52.33765315,
    longitude=5.33865736,
)

AUDRE_LORDESTRAAT_4 = RegisterAddress(
    bag_address_id="0034200000107169",
    street="Audre Lordestraat",
    short_street="Audre Lordestr",
    number=4,
    letter="",
    addition="",
    postcode="1349NC",
    city="Almere",
    latitude=52.3376294,
    longitude=5.3387267,
)

AUDRE_LORDESTRAAT_5 = RegisterAddress(
    bag_address_id="0034200000112343",
    street="Audre Lordestraat",
    short_street="Audre Lordestr",
    number=5,
    letter="",
    addition="",
    postcode="1349NC",
    city="Almere",
    latitude=52.33714482,
    longitude=5.34091389,
)

ALMERE_POORT_DISTRICTS = [
    RegisterDistrict(name="Overig Almere Poort Almere", municipality="Almere"),
    RegisterDistrict(name="Veluwse Poort Ede", municipality="Ede"),
    RegisterDistrict(name="Amsterdamse Poort e.o. Amsterdam", municipality="Amsterdam"),
]

NERGENSHUIZEN_NOORD_DISTRICTS = [
    RegisterDistrict(name="Wijk 00 Kortgene Noord-Beveland", municipality="Noord-Beveland"),
    RegisterDistrict(name="Wijk 01 Colijnsplaat Noord-Beveland", municipality="Noord-Beveland"),
]

RECORDED_ADDRESS_SEARCHES = {
    ("Almere", "LISELOTT LINSENHOFFSTR 3"): LISELOTT_LINSENHOFFSTRAAT_3,
    ("Almere", "LISELOTT LINSENHOFFSTR 10"): LISELOTT_LINSENHOFFSTRAAT_1,
    ("Almere", "MARKERKANT 12 6 20"): MARKERKANT_12_6_20,
    ("Almere", "MARKERKANT 12 6 21"): MARKERKANT_12_6_21,
    ("Almere", "AUDRE LORDESTR 1 A"): AUDRE_LORDESTRAAT_1_A,
    ("Almere", "AUDRE LORDESTR 1"): AUDRE_LORDESTRAAT_1_A,
}

RECORDED_SUGGESTION_SEARCHES = {
    ("Almere", "AUDRE LORDESTR 1"): [
        AUDRE_LORDESTRAAT_1_A,
        AUDRE_LORDESTRAAT_1_B,
        AUDRE_LORDESTRAAT_2,
        AUDRE_LORDESTRAAT_4,
        AUDRE_LORDESTRAAT_5,
    ],
    ("Almere", "Audre Lordstraat 5"): [
        AUDRE_LORDESTRAAT_5,
        AUDRE_LORDESTRAAT_1_A,
        AUDRE_LORDESTRAAT_1_B,
        AUDRE_LORDESTRAAT_2,
        AUDRE_LORDESTRAAT_4,
    ],
}

RECORDED_DISTRICT_SEARCHES = {
    "Almere Poort": ALMERE_POORT_DISTRICTS,
    "Nergenshuizen Noord": NERGENSHUIZEN_NOORD_DISTRICTS,
}
