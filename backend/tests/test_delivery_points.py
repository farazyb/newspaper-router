from backend.days.domain.day import Day
from backend.days.domain.register_address import RegisterAddress
from conftest import MemoryAddressRegister
from fastapi import FastAPI
from fastapi.testclient import TestClient
from pdok_addresses import (
    AUDRE_LORDESTRAAT_1_A,
    LISELOTT_LINSENHOFFSTRAAT_3,
    MARKERKANT_12_6_20,
    MARKERKANT_12_6_21,
)
from route_list_pdf import Line, Street, build_route_list_pdf
from test_days import join_phone, share


def route_list(
    *items: Street | Line, name: str = "Almere Poort", date_text: str = "23-O5-2O26"
) -> bytes:
    return build_route_list_pdf([[list(items)]], name=name, date_text=date_text)


def delivery_point(address: RegisterAddress) -> dict[str, object]:
    return address.model_dump(exclude={"short_street"})


def delivery_points(day: object) -> list[dict[str, object] | None]:
    stops = Day.model_validate(day).stops
    return [
        None if stop.delivery_point is None else stop.delivery_point.model_dump() for stop in stops
    ]


def test_a_stop_shows_the_bag_address_its_cut_off_street_name_matches(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")

    status, day = share(phone, route_list(Street("LISELOTT LINSENHOFFSTR"), Line("3", "HFD")))

    assert status == 200
    assert delivery_points(day) == [delivery_point(LISELOTT_LINSENHOFFSTRAAT_3)]


def test_a_letter_after_the_house_number_matches_the_bag_house_letter(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")

    _, day = share(phone, route_list(Street("AUDRE LORDESTR"), Line("1 A", "NRC")))

    assert delivery_points(day) == [delivery_point(AUDRE_LORDESTRAAT_1_A)]


def test_two_apartments_at_one_house_number_are_two_delivery_points(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    pdf = route_list(Street("MARKERKANT 12"), Line("6 20", "TEL"), Line("6 21", "AD"))

    _, day = share(phone, pdf)

    assert delivery_points(day) == [
        delivery_point(MARKERKANT_12_6_20),
        delivery_point(MARKERKANT_12_6_21),
    ]


def test_a_line_without_an_exact_bag_match_is_unresolved_and_the_rest_of_the_day_is_saved(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    pdf = route_list(Street("LISELOTT LINSENHOFFSTR"), Line("3", "HFD"), Line("10", "NRC"))

    share(phone, pdf)

    days = phone.get("/api/days").json()
    assert delivery_points(days[0]) == [delivery_point(LISELOTT_LINSENHOFFSTRAAT_3), None]


def test_a_known_line_is_resolved_from_its_line_mapping_without_asking_the_register(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    pdf = route_list(Street("LISELOTT LINSENHOFFSTR"), Line("3", "HFD"))
    share(phone, pdf)
    address_register.addresses.clear()

    _, day = share(phone, pdf)

    assert delivery_points(day) == [delivery_point(LISELOTT_LINSENHOFFSTRAAT_3)]
    assert address_register.address_searches == 1


def test_one_bag_address_on_two_drivers_route_lists_is_one_delivery_point(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    share(anna, route_list(Street("LISELOTT LINSENHOFFSTR"), Line("3", "HFD")))
    moved = LISELOTT_LINSENHOFFSTRAAT_3.model_copy(update={"latitude": 52.3435})
    address_register.addresses["Almere", "LISELOTT LINSENHOFFSTRAAT 3"] = moved

    _, day = share(bram, route_list(Street("LISELOTT LINSENHOFFSTRAAT"), Line("3", "NRC")))

    assert delivery_points(day) == [delivery_point(LISELOTT_LINSENHOFFSTRAAT_3)]


def test_the_municipality_of_a_district_is_looked_up_once(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    share(phone, route_list(Street("LISELOTT LINSENHOFFSTR"), Line("3", "HFD")))

    share(phone, route_list(Street("AUDRE LORDESTR"), Line("1 A", "NRC"), date_text="3O-O5-2O26"))

    assert address_register.district_searches == 1


def test_a_district_the_register_does_not_know_refuses_the_share_and_saves_nothing(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    pdf = route_list(Street("LISELOTT LINSENHOFFSTR"), Line("3", "HFD"), name="Nergenshuizen Noord")

    status, body = share(phone, pdf)

    assert (status, body["code"]) == (422, "district_not_found")
    assert phone.get("/api/days").json() == []


def test_an_unreachable_register_refuses_the_share_and_saves_nothing(
    app: FastAPI, logged_in_client: TestClient, address_register: MemoryAddressRegister
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    address_register.is_down = True

    status, body = share(phone, route_list(Street("LISELOTT LINSENHOFFSTR"), Line("3", "HFD")))

    assert (status, body["code"]) == (503, "address_lookup_unavailable")
    assert phone.get("/api/days").json() == []
