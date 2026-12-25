"""Checking the address of an unresolved stop (issue #84)."""

from conftest import MemoryAddressRegister
from fastapi import FastAPI
from fastapi.testclient import TestClient
from pdok_addresses import (
    AUDRE_LORDESTRAAT_1_A,
    AUDRE_LORDESTRAAT_1_B,
    AUDRE_LORDESTRAAT_2,
    AUDRE_LORDESTRAAT_4,
    AUDRE_LORDESTRAAT_5,
)
from route_list_pdf import Line, Street, build_route_list_pdf
from test_days import join_phone, share
from test_delivery_points import delivery_point, delivery_points

STREET = "AUDRE LORDESTR"


def unresolved_route_list(date_text: str = "23-O5-2O26", number: str = "1") -> bytes:
    """A route list whose one stop has no exact BAG match: the real ones are 1A and 1B."""
    return build_route_list_pdf([[[Street(STREET), Line(number, "NRC")]]], date_text=date_text)


def share_unresolved(phone: TestClient, date_text: str = "23-O5-2O26") -> object:
    """Share the route list and return the saved day's id."""
    _, day = share(phone, unresolved_route_list(date_text))
    return day["id"]


def suggest(phone: TestClient, day_id: object, text: str) -> tuple[int, object]:
    response = phone.get(f"/api/days/{day_id}/addresses", params={"q": text})
    return response.status_code, response.json()


def pick(
    phone: TestClient,
    day_id: object,
    bag_address_id: str,
    number: str = "1",
    street: str = STREET,
) -> tuple[int, dict[str, object]]:
    body = {"street": street, "number": number, "bag_address_id": bag_address_id}
    response = phone.post(f"/api/days/{day_id}/addresses", json=body)
    return response.status_code, response.json()


def test_the_printed_line_gets_the_registers_five_closest_addresses(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)

    status, suggestions = suggest(phone, day_id, "AUDRE LORDESTR 1")

    assert status == 200
    assert suggestions == [
        delivery_point(address)
        for address in [
            AUDRE_LORDESTRAAT_1_A,
            AUDRE_LORDESTRAAT_1_B,
            AUDRE_LORDESTRAAT_2,
            AUDRE_LORDESTRAAT_4,
            AUDRE_LORDESTRAAT_5,
        ]
    ]


def test_picking_a_suggestion_links_the_stop_to_that_delivery_point(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)

    status, day = pick(phone, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    assert status == 200
    assert delivery_points(day) == [delivery_point(AUDRE_LORDESTRAAT_1_B)]
    assert phone.get("/api/days").json() == [day]


def test_the_same_pick_sent_again_is_saved_once_and_answers_the_same(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)
    first = pick(phone, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    again = pick(phone, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    assert first[0] == 200
    assert again == first


def test_a_day_keeps_its_id_when_its_route_list_is_shared_again(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")

    assert share_unresolved(phone) == share_unresolved(phone)


def test_another_drivers_day_is_not_found_and_stays_unresolved(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    day_id = share_unresolved(anna)

    searched = suggest(bram, day_id, "AUDRE LORDESTR 1")
    picked = pick(bram, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    assert [searched[0], picked[0]] == [404, 404]
    assert picked[1]["code"] == "stop_not_found"
    assert delivery_points(anna.get("/api/days").json()[0]) == [None]


def test_the_admin_cannot_fix_a_stop(app: FastAPI, logged_in_client: TestClient) -> None:
    day_id = share_unresolved(join_phone(app, logged_in_client, "Anna"))

    searched = suggest(logged_in_client, day_id, "AUDRE LORDESTR 1")
    picked = pick(logged_in_client, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    assert [searched[0], picked[0]] == [403, 403]
    assert picked[1]["code"] == "driver_only"


def test_a_stop_the_route_list_does_not_have_is_not_found(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)

    status, body = pick(phone, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id, number="7")

    assert (status, body["code"]) == (404, "stop_not_found")


def test_an_address_the_register_does_not_have_in_the_municipality_is_refused(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)

    status, body = pick(phone, day_id, "0363200000000000")

    assert (status, body["code"]) == (422, "address_not_found")
    assert delivery_points(phone.get("/api/days").json()[0]) == [None]


def test_a_register_that_is_down_leaves_the_stop_unresolved(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)
    address_register.is_down = True

    searched = suggest(phone, day_id, "AUDRE LORDESTR 1")
    picked = pick(phone, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    assert [searched[0], picked[0]] == [503, 503]
    assert picked[1]["code"] == "address_lookup_unavailable"
    assert delivery_points(phone.get("/api/days").json()[0]) == [None]


def test_a_known_delivery_point_is_saved_while_the_register_is_down(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    share(phone, unresolved_route_list(number="1 A"))
    day_id = share_unresolved(phone, date_text="3O-O5-2O26")
    address_register.is_down = True

    status, day = pick(phone, day_id, AUDRE_LORDESTRAAT_1_A.bag_address_id)

    assert status == 200
    assert delivery_points(day) == [delivery_point(AUDRE_LORDESTRAAT_1_A)]
