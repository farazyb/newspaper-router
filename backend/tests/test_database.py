from datetime import UTC, datetime
from pathlib import Path

import pytest
from backend.access.adapters.sqlite_device_repository import SqliteDeviceRepository
from backend.database import database_path_from_env, migrate, transaction
from backend.days.adapters.sqlite_day_repository import SqliteDayRepository
from backend.days.domain.house_number import read_house_number
from backend.days.use_cases.share_route_list import share_route_list
from backend.drivers.adapters.sqlite_driver_repository import SqliteDriverRepository
from backend.hashing import hash_secret
from backend.main import create_app
from conftest import MemoryAddressRegister
from fastapi.testclient import TestClient
from pdok_addresses import AUDRE_LORDESTRAAT_1_A, AUDRE_LORDESTRAAT_1_B
from route_list_pdf import Line, Street, build_route_list_pdf


def test_app_creates_its_database_file_on_start(database_path: Path) -> None:
    with TestClient(create_app(database_path=database_path)):
        pass

    assert database_path.exists()


def test_default_database_file_is_the_same_from_any_working_directory(
    monkeypatch: pytest.MonkeyPatch, tmp_path: Path
) -> None:
    monkeypatch.delenv("DATABASE_PATH", raising=False)
    from_start_directory = database_path_from_env().resolve()
    monkeypatch.chdir(tmp_path)

    assert database_path_from_env().resolve() == from_start_directory


def test_devices_that_joined_before_device_ids_keep_working_and_get_ids_in_join_order(
    database_path: Path,
) -> None:
    migrate(database_path, "0003")
    with transaction(database_path) as connection:
        connection.execute("INSERT INTO drivers (code, name) VALUES ('D001', 'Anna')")
        for session, joined in [("second", 10), ("first", 9)]:
            connection.execute(
                "INSERT INTO devices (session_hash, driver_id, created, last_seen, user_agent)"
                " VALUES (?, 1, ?, ?, 'Pixel 7')",
                (
                    hash_secret(session),
                    datetime(2026, 12, 7, joined, tzinfo=UTC).isoformat(),
                    datetime(2026, 12, 8, 9, tzinfo=UTC).isoformat(),
                ),
            )

    migrate(database_path)

    device_session = SqliteDeviceRepository(database_path).read_device_session(hash_secret("first"))
    assert device_session is not None
    assert device_session.driver.driver_code == "D001"
    devices = SqliteDriverRepository(database_path).list_drivers()[0].devices
    assert [(device.id, device.created.hour) for device in devices] == [(1, 9), (2, 10)]


def test_days_saved_with_newspaper_codes_only_keep_their_newspapers(database_path: Path) -> None:
    migrate(database_path, "0006")
    with transaction(database_path) as connection:
        connection.execute("INSERT INTO drivers (code, name) VALUES ('D001', 'Anna')")
        connection.execute(
            "INSERT INTO days (driver_id, district_code, district_name, delivery_date)"
            " VALUES (1, '1315 900', 'Almere Poort', '2026-05-23')"
        )
        connection.execute(
            "INSERT INTO stops (day_id, position, street, number, titles)"
            """ VALUES (1, 0, 'VOORBEELDWEG', '8', '["TEL", "NRC"]')"""
        )

    migrate(database_path)

    day = SqliteDayRepository(database_path).list_days(None, 1)[0].model_dump()
    assert day["stops"][0]["titles"] == [
        {"code": "TEL", "count": None, "days": "", "name": ""},
        {"code": "NRC", "count": None, "days": "", "name": ""},
    ]
    assert (day["stops"][0]["notes"], day["stops"][0]["new_subscriber"], day["mutations"]) == (
        [],
        False,
        [],
    )


def save_picked_line(database_path: Path, street: str, point_id: int, address: str) -> None:
    """Keep a driver's pick for line 1 of `street`, as saved before migration 0007."""
    with transaction(database_path) as connection:
        connection.execute(
            "INSERT INTO delivery_points (id, bag_address_id, street, number, letter, addition,"
            " postcode, city, latitude, longitude)"
            " VALUES (?, ?, 'Audre Lordestraat', 1, ?, '', '1364ZA', 'Almere', 52.3, 5.1)",
            (point_id, address, str(point_id)),
        )
        connection.execute(
            "INSERT INTO line_mappings (municipality, street, number, addition, delivery_point_id)"
            " VALUES ('Almere', ?, 1, '', ?)",
            (street, point_id),
        )


def test_an_address_picked_for_a_street_printed_with_its_city_still_matches(
    database_path: Path,
) -> None:
    """Issue #83 drops the city from a street header; picks of issue #84 were saved with it."""
    migrate(database_path, "0006")
    bag_address_id = AUDRE_LORDESTRAAT_1_B.bag_address_id
    save_picked_line(database_path, "AUDRE LORDESTR, ALMERE", 1, bag_address_id)
    with transaction(database_path) as connection:
        connection.execute("INSERT INTO drivers (code, name) VALUES ('D001', 'Anna')")
        connection.execute("INSERT INTO district_municipalities VALUES ('1315 900', 'Almere')")
        connection.execute(
            "INSERT INTO days (driver_id, district_code, district_name, delivery_date)"
            " VALUES (1, '1315 900', 'Almere Poort', '2026-05-16')"
        )
        connection.execute(
            "INSERT INTO stops (day_id, position, street, number, titles, delivery_point_id)"
            """ VALUES (1, 0, 'AUDRE LORDESTR, ALMERE', '1', '["NRC"]', 1)"""
        )
    migrate(database_path)
    repository = SqliteDayRepository(database_path)
    pdf = build_route_list_pdf(
        [[[Street("AUDRE LORDESTR, ALMERE"), Line("1", "NRC")]]], date_text="23-O5-2O26"
    )

    day = share_route_list(1, pdf, repository, MemoryAddressRegister())

    point = day.stops[0].delivery_point
    assert point is not None
    assert point.bag_address_id == bag_address_id
    assert [saved.stops[0].street for saved in repository.list_days(1, 2)] == [
        "AUDRE LORDESTR",
        "AUDRE LORDESTR",
    ]


def test_a_line_picked_both_with_and_without_the_city_keeps_the_pick_without_it(
    database_path: Path,
) -> None:
    """Issue #83: a street carries its city only where a route list prints it first."""
    migrate(database_path, "0006")
    save_picked_line(
        database_path, "AUDRE LORDESTR, ALMERE", 1, AUDRE_LORDESTRAAT_1_A.bag_address_id
    )
    save_picked_line(database_path, "AUDRE LORDESTR", 2, AUDRE_LORDESTRAAT_1_B.bag_address_id)

    migrate(database_path)

    point = SqliteDayRepository(database_path).find_delivery_point(
        "Almere", "AUDRE LORDESTR", read_house_number("1")
    )
    assert point is not None
    assert point.bag_address_id == AUDRE_LORDESTRAAT_1_B.bag_address_id
