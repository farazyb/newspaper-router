import json
from pathlib import Path

import httpx
import pytest
import respx
from backend.days.adapters.pdok_address_register import PdokAddressRegister
from backend.days.domain.address_register_unavailable_error import (
    AddressRegisterUnavailableError,
)
from backend.days.domain.register_address import RegisterAddress
from pdok_addresses import (
    ALMERE_POORT_DISTRICTS,
    AUDRE_LORDESTRAAT_1_A,
    MARKERKANT_12_6_20,
)

PDOK_URL = "https://pdok.test/search/v3_1"
FIXTURES = Path(__file__).parent / "fixtures" / "pdok"


def recorded(name: str) -> httpx.Response:
    return httpx.Response(200, json=json.loads((FIXTURES / f"{name}.json").read_text()))


@respx.mock
def test_districts_come_with_their_municipality_best_first() -> None:
    search = respx.get(f"{PDOK_URL}/free", params={"q": "Almere Poort", "fq": "type:wijk"}).mock(
        return_value=recorded("districts-almere-poort")
    )

    districts = PdokAddressRegister(PDOK_URL).find_districts("Almere Poort")

    assert search.called
    assert districts[:3] == ALMERE_POORT_DISTRICTS


@pytest.mark.parametrize(
    ("search_text", "fixture", "expected"),
    [
        (("MARKERKANT 12", "6 20"), "address-markerkant-12-6-20", MARKERKANT_12_6_20),
        (("AUDRE LORDESTR", "1 A"), "address-audre-lordestr-1-a", AUDRE_LORDESTRAAT_1_A),
    ],
)
@respx.mock
def test_the_top_address_in_the_municipality_is_read_with_letter_and_addition(
    search_text: tuple[str, str], fixture: str, expected: RegisterAddress
) -> None:
    street, number = search_text
    search = respx.get(
        f"{PDOK_URL}/free",
        params={"q": f"{street} {number}", "fq": ['gemeentenaam:"Almere"', "type:adres"]},
    ).mock(return_value=recorded(fixture))

    address = PdokAddressRegister(PDOK_URL).find_address("Almere", street, number)

    assert search.called
    assert address == expected


@respx.mock
def test_no_address_found_in_the_municipality_is_none() -> None:
    respx.get(f"{PDOK_URL}/free").mock(return_value=recorded("address-none"))

    address = PdokAddressRegister(PDOK_URL).find_address(
        "Nergenshuizen", "LISELOTT LINSENHOFFSTR", "3"
    )

    assert address is None


@pytest.mark.parametrize(
    "failure",
    [httpx.Response(503), httpx.ConnectTimeout("timed out")],
    ids=["server error", "timeout"],
)
@respx.mock
def test_a_register_that_fails_or_times_out_is_unavailable(
    failure: httpx.Response | Exception,
) -> None:
    respx.get(f"{PDOK_URL}/free").mock(side_effect=[failure])

    with pytest.raises(AddressRegisterUnavailableError):
        PdokAddressRegister(PDOK_URL).find_districts("Almere Poort")


@respx.mock
def test_suggestions_are_the_top_addresses_of_the_municipality_in_pdoks_order() -> None:
    search = respx.get(
        f"{PDOK_URL}/free",
        params={
            "q": "AUDRE LORDESTR 1",
            "fq": ['gemeentenaam:"Almere"', "type:adres"],
            "rows": "5",
        },
    ).mock(return_value=recorded("suggestions-audre-lordestr-1"))

    found = PdokAddressRegister(PDOK_URL).search_addresses("Almere", "AUDRE LORDESTR 1", 5)

    assert search.called
    assert [(one.number, one.letter) for one in found] == [
        (1, "A"),
        (1, "B"),
        (2, ""),
        (4, ""),
        (5, ""),
    ]


@respx.mock
def test_an_address_is_read_by_its_bag_address_id_within_the_municipality() -> None:
    search = respx.get(
        f"{PDOK_URL}/free",
        params={
            "q": "*:*",
            "fq": [
                'nummeraanduiding_id:"0034200000111452"',
                'gemeentenaam:"Almere"',
                "type:adres",
            ],
        },
    ).mock(return_value=recorded("address-id-0034200000111452"))

    address = PdokAddressRegister(PDOK_URL).find_address_by_id("Almere", "0034200000111452")

    assert search.called
    assert address == AUDRE_LORDESTRAAT_1_A
