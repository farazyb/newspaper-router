from datetime import UTC, datetime
from pathlib import Path

import pytest
from backend.access.adapters.sqlite_device_repository import SqliteDeviceRepository
from backend.database import database_path_from_env, migrate, transaction
from backend.days.adapters.sqlite_day_repository import SqliteDayRepository
from backend.drivers.adapters.sqlite_driver_repository import SqliteDriverRepository
from backend.hashing import hash_secret
from backend.main import create_app
from fastapi.testclient import TestClient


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
