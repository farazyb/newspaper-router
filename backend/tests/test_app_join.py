from datetime import timedelta

import pytest
from conftest import FakeClock, invite_code, join_from_app, open_on_phone
from fastapi import FastAPI
from fastapi.testclient import TestClient

DRIVER_APP = "NewspaperRouter/0.1.0 (Android 16; Pixel 9)"


@pytest.fixture
def code(logged_in_client: TestClient) -> str:
    response = logged_in_client.post("/api/admin/drivers", json={"name": "Anna"})
    return invite_code(response.json()["invite_link"])


def test_joining_from_the_app_returns_the_device_session_and_sets_no_cookie(
    app: FastAPI, code: str
) -> None:
    response = open_on_phone(app).post("/api/app/join", json={"code": code})

    assert response.status_code == 200
    assert list(response.json()) == ["device_session"]
    assert "set-cookie" not in response.headers


def test_the_app_is_refused_an_invite_link_used_before(app: FastAPI, code: str) -> None:
    join_from_app(open_on_phone(app), code)

    response = open_on_phone(app).post("/api/app/join", json={"code": code})

    assert response.status_code == 409
    assert response.json()["code"] == "link_used"


def test_the_app_is_refused_an_invite_link_older_than_seven_days(
    app: FastAPI, code: str, clock: FakeClock
) -> None:
    clock.advance(timedelta(days=7, minutes=1))

    response = open_on_phone(app).post("/api/app/join", json={"code": code})

    assert response.status_code == 410
    assert response.json()["code"] == "link_expired"


def test_the_app_is_refused_an_unknown_invite_link(app: FastAPI, code: str) -> None:
    response = open_on_phone(app).post("/api/app/join", json={"code": "unknown"})

    assert response.status_code == 404
    assert response.json()["code"] == "link_invalid"


def test_the_admin_device_list_shows_the_user_agent_the_app_joined_with(
    app: FastAPI, code: str, logged_in_client: TestClient
) -> None:
    phone = open_on_phone(app)
    phone.headers["User-Agent"] = DRIVER_APP
    join_from_app(phone, code)

    response = logged_in_client.get("/api/admin/drivers")

    assert response.json()[0]["devices"][0]["user_agent"] == DRIVER_APP
