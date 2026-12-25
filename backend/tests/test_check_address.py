"""Checking the address of an unresolved stop (issue #84)."""

from concurrent.futures import ThreadPoolExecutor
from datetime import date
from pathlib import Path
from threading import Barrier
from typing import Any

from backend.database import transaction
from backend.days.domain.route_list import RouteList
from backend.days.domain.stop import Stop
from backend.days.domain.title import Title
from backend.days.ports.day_repository import DayRepository
from conftest import MemoryAddressRegister, MemoryTables
from fastapi import FastAPI
from fastapi.testclient import TestClient
from pdok_addresses import (
    ALMERE_POORT_DISTRICTS,
    AUDRE_LORDESTRAAT_1_A,
    AUDRE_LORDESTRAAT_1_B,
    AUDRE_LORDESTRAAT_2,
    AUDRE_LORDESTRAAT_4,
    AUDRE_LORDESTRAAT_5,
    LISELOTT_LINSENHOFFSTRAAT_3,
)
from route_list_pdf import Item, Line, Street, build_route_list_pdf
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


def suggest(phone: TestClient, day_id: object, text: str) -> tuple[int, Any]:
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


def test_the_admin_cannot_resolve_a_stop(app: FastAPI, logged_in_client: TestClient) -> None:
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


def route_list_of(*numbers: str, name: str = "Almere Poort", code: str = "1315 9OO") -> bytes:
    items: list[Item] = [Street(STREET), *(Line(number, "NRC") for number in numbers)]
    return build_route_list_pdf([[items]], name=name, code=code, date_text="23-O5-2O26")


def listed_points(phone: TestClient) -> list[list[dict[str, object] | None]]:
    return [delivery_points(day) for day in phone.get("/api/days").json()]


def saved_day(
    day_repository: DayRepository, driver_id: int, municipality: str, stop: Stop
) -> object:
    route_list = RouteList(
        district_code="1315 900",
        district_name="Almere Poort",
        delivery_date=date(2026, 6, 6),
        stops=[stop],
    )
    return day_repository.save_day(driver_id, route_list, municipality).model_dump(mode="json")


def test_one_pick_fills_every_saved_stop_with_that_line_for_every_driver(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    day_id = share_unresolved(anna)
    share_unresolved(anna, date_text="3O-O5-2O26")
    share_unresolved(bram)

    pick(anna, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    resolved = [delivery_point(AUDRE_LORDESTRAAT_1_B)]
    assert listed_points(anna) == [resolved, resolved]
    assert listed_points(bram) == [resolved]


def test_a_route_list_shared_after_the_pick_is_not_asked_again(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    pick(anna, share_unresolved(anna), AUDRE_LORDESTRAAT_1_B.bag_address_id)
    searches = address_register.address_searches

    _, day = share(bram, unresolved_route_list())

    assert delivery_points(day) == [delivery_point(AUDRE_LORDESTRAAT_1_B)]
    assert address_register.address_searches == searches


def test_one_line_twice_in_a_day_and_printed_with_a_space_is_resolved_everywhere(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    _, day = share(anna, route_list_of("1 B", "3O7", "1 B"))
    share(bram, route_list_of("1B"))

    pick(anna, day["id"], AUDRE_LORDESTRAAT_1_B.bag_address_id, number="1 B")

    resolved = delivery_point(AUDRE_LORDESTRAAT_1_B)
    assert listed_points(anna) == [[resolved, None, resolved]]
    assert listed_points(bram) == [[resolved]]


def test_the_same_printed_line_in_another_municipality_is_left_alone(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    address_register.districts["Veluwse Poort"] = ALMERE_POORT_DISTRICTS[1:2]
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    day_id = share_unresolved(anna)
    share(bram, route_list_of("1", name="Veluwse Poort", code="6718 1OO"))

    pick(anna, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    assert listed_points(bram) == [[None]]


def test_a_stop_that_has_an_address_keeps_it_when_its_line_is_resolved(
    app: FastAPI, logged_in_client: TestClient, day_repository: DayRepository
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    day_id = share_unresolved(anna)
    pick(anna, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)
    own_address = LISELOTT_LINSENHOFFSTRAAT_3.to_delivery_point()
    looked_up_before_the_pick = Stop(
        street=STREET, number="1", titles=[Title(code="NRC")], delivery_point=own_address
    )
    saved_day(day_repository, 2, "Almere", looked_up_before_the_pick)

    pick(anna, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    assert listed_points(bram) == [[delivery_point(LISELOTT_LINSENHOFFSTRAAT_3)]]


def test_a_stop_saved_unresolved_after_its_line_was_resolved_takes_that_address(
    app: FastAPI, logged_in_client: TestClient, day_repository: DayRepository
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    pick(anna, share_unresolved(anna), AUDRE_LORDESTRAAT_1_B.bag_address_id)
    read_before_the_pick = Stop(street=STREET, number="1", titles=[Title(code="NRC")])

    day = saved_day(day_repository, 1, "Almere", read_before_the_pick)

    assert delivery_points(day) == [delivery_point(AUDRE_LORDESTRAAT_1_B)]


def test_typed_text_is_searched_without_the_spaces_around_it(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)

    status, suggestions = suggest(phone, day_id, "  Audre Lordstraat 5 ")

    assert status == 200
    assert suggestions[0] == delivery_point(AUDRE_LORDESTRAAT_5)


def test_typed_text_of_400_characters_is_searched_and_401_or_only_spaces_are_refused(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)

    longest = suggest(phone, day_id, "a" * 400)
    too_long = suggest(phone, day_id, "a" * 401)
    blank = suggest(phone, day_id, "   ")

    assert longest == (200, [])
    assert [too_long[0], blank[0]] == [422, 422]
    assert [too_long[1]["code"], blank[1]["code"]] == ["invalid_request", "invalid_request"]


def test_a_bag_address_id_that_is_not_16_digits_is_refused(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    day_id = share_unresolved(phone)

    status, body = pick(phone, day_id, '1" OR type:adres')

    assert (status, body["code"]) == (422, "invalid_request")


def test_a_different_pick_for_a_resolved_line_is_refused_and_the_first_one_stays(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    anna_day = share_unresolved(anna)
    bram_day = share_unresolved(bram)
    pick(anna, anna_day, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    by_bram = pick(bram, bram_day, AUDRE_LORDESTRAAT_1_A.bag_address_id)
    by_anna = pick(anna, anna_day, AUDRE_LORDESTRAAT_1_A.bag_address_id)

    assert [by_bram[0], by_anna[0]] == [409, 409]
    assert by_bram[1]["code"] == "line_already_resolved"
    resolved = [delivery_point(AUDRE_LORDESTRAAT_1_B)]
    assert listed_points(anna) == listed_points(bram) == [resolved]


def test_two_different_picks_sent_at_once_save_one_and_refuse_the_other(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    days = [share_unresolved(anna), share_unresolved(bram)]
    picks = [AUDRE_LORDESTRAAT_1_B, AUDRE_LORDESTRAAT_1_A]
    address_register.id_lookups_meet = Barrier(2, timeout=10)

    with ThreadPoolExecutor(max_workers=2) as at_once:
        answers = list(
            at_once.map(pick, [anna, bram], days, [address.bag_address_id for address in picks])
        )

    statuses = [status for status, _ in answers]
    assert sorted(statuses) == [200, 409]
    saved = [delivery_point(picks[statuses.index(200)])]
    assert listed_points(anna) == listed_points(bram) == [saved]


def forget_municipalities(storage: str, database_path: Path, tables: MemoryTables) -> None:
    """Leave the saved days as the release before delivery points saved them: no municipality."""
    if storage == "memory":
        tables.municipalities.clear()
        return
    with transaction(database_path) as connection:
        connection.execute("DELETE FROM district_municipalities")


def test_a_pick_fills_the_days_saved_before_their_municipality_was_remembered(
    app: FastAPI,
    logged_in_client: TestClient,
    storage: str,
    database_path: Path,
    memory_tables: MemoryTables,
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    day_id = share_unresolved(anna)
    share_unresolved(bram, date_text="3O-O5-2O26")
    forget_municipalities(storage, database_path, memory_tables)

    status, _ = pick(anna, day_id, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    assert status == 200
    saved = [delivery_point(AUDRE_LORDESTRAAT_1_B)]
    assert listed_points(anna) == listed_points(bram) == [saved]
