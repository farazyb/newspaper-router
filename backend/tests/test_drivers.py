from datetime import timedelta
from pathlib import Path

import pytest
from backend.access.adapters.cli import main
from backend.access.adapters.sqlite_admin_repository import SqliteAdminRepository
from backend.database import migrate
from backend.main import create_app
from conftest import INVITE_LINK, FakeClock
from fastapi import FastAPI
from fastapi.testclient import TestClient

ANDROID_CHROME = (
    "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36"
    " (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
)
NO_USAGE = {"last_active": None, "days": 0, "tokens": 0, "cost": 0}


def create_driver(client: TestClient, name: str) -> dict[str, str]:
    response = client.post("/api/admin/drivers", json={"name": name})
    assert response.status_code == 201
    return response.json()


def test_admin_creates_a_driver_and_gets_its_driver_code_and_invite_link(
    logged_in_client: TestClient,
) -> None:
    driver = create_driver(logged_in_client, "Anna")

    assert driver["code"] == "D001"
    assert driver["name"] == "Anna"
    assert INVITE_LINK.fullmatch(driver["invite_link"])


def test_driver_codes_are_sequential(logged_in_client: TestClient) -> None:
    codes = [create_driver(logged_in_client, name)["code"] for name in ["Anna", "Bram", "Cees"]]

    assert codes == ["D001", "D002", "D003"]


def test_two_drivers_with_the_same_name_get_different_codes(
    logged_in_client: TestClient,
) -> None:
    first = create_driver(logged_in_client, "Anna")
    second = create_driver(logged_in_client, "Anna")

    assert first["code"] != second["code"]


def test_two_drivers_get_different_invite_links(logged_in_client: TestClient) -> None:
    first = create_driver(logged_in_client, "Anna")
    second = create_driver(logged_in_client, "Bram")

    assert first["invite_link"] != second["invite_link"]


def test_admin_lists_drivers_by_driver_code_and_name(logged_in_client: TestClient) -> None:
    create_driver(logged_in_client, "Anna")
    create_driver(logged_in_client, "Bram")

    response = logged_in_client.get("/api/admin/drivers")

    assert response.status_code == 200
    assert response.json() == [
        {"code": "D001", "name": "Anna", "devices": [], "usage": NO_USAGE},
        {"code": "D002", "name": "Bram", "devices": [], "usage": NO_USAGE},
    ]


def test_driver_list_shows_each_device_and_when_the_driver_was_last_active(
    app: FastAPI, logged_in_client: TestClient, clock: FakeClock
) -> None:
    invite_link = create_driver(logged_in_client, "Anna")["invite_link"]
    phone = TestClient(app, base_url="https://testserver", headers={"User-Agent": ANDROID_CHROME})
    phone.post("/api/join", json={"code": invite_link.split("#")[1]})
    clock.advance(timedelta(hours=2))
    phone.get("/api/me")

    response = logged_in_client.get("/api/admin/drivers")

    assert response.json() == [
        {
            "code": "D001",
            "name": "Anna",
            "devices": [
                {
                    "id": 1,
                    "created": "2026-12-07T09:00:00Z",
                    "last_seen": "2026-12-07T11:00:00Z",
                    "user_agent": ANDROID_CHROME,
                }
            ],
            "usage": {**NO_USAGE, "last_active": "2026-12-07T11:00:00Z"},
        }
    ]


def test_a_blank_driver_name_is_refused(logged_in_client: TestClient) -> None:
    response = logged_in_client.post("/api/admin/drivers", json={"name": "   "})

    assert response.status_code == 422


def test_listing_drivers_without_an_admin_session_is_refused(client: TestClient) -> None:
    response = client.get("/api/admin/drivers")

    assert response.status_code == 401


@pytest.mark.parametrize(
    ("method", "path"),
    [
        ("PATCH", "/api/admin/drivers/D001"),
        ("DELETE", "/api/admin/drivers/D001"),
        ("DELETE", "/api/admin/drivers/D001/devices/1"),
    ],
)
def test_changing_a_driver_without_an_admin_session_is_refused(
    client: TestClient, method: str, path: str
) -> None:
    response = client.request(method, path, json={"name": "Anne"})

    assert response.status_code == 401


def test_invite_code_appears_only_in_the_create_response(database_path: Path) -> None:
    migrate(database_path)
    main(prompt=lambda label: "secret", admin_repository=SqliteAdminRepository(database_path))
    with TestClient(
        create_app(database_path=database_path), base_url="https://testserver"
    ) as client:
        client.post("/api/admin/login", json={"password": "secret"})
        invite_link = create_driver(client, "Anna")["invite_link"]
        listed = client.get("/api/admin/drivers").text

    match = INVITE_LINK.fullmatch(invite_link)
    assert match
    assert match["code"] not in listed
    assert match["code"].encode() not in database_path.read_bytes()
