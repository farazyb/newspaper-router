from datetime import timedelta

import pytest
from conftest import FakeClock
from fastapi import FastAPI
from fastapi.testclient import TestClient


def open_on_phone(app: FastAPI) -> TestClient:
    return TestClient(app, base_url="https://testserver")


def join(phone: TestClient, invite_code: str) -> int:
    return phone.post("/api/join", json={"code": invite_code}).status_code


@pytest.fixture
def invite_code(logged_in_client: TestClient) -> str:
    response = logged_in_client.post("/api/admin/drivers", json={"name": "Anna"})
    return response.json()["invite_link"].split("#")[1]


@pytest.fixture
def joined_phone(app: FastAPI, invite_code: str) -> TestClient:
    phone = open_on_phone(app)
    join(phone, invite_code)
    return phone


def test_joining_sets_a_host_only_device_session_cookie_for_four_hundred_days(
    app: FastAPI, invite_code: str
) -> None:
    response = open_on_phone(app).post("/api/join", json={"code": invite_code})

    assert response.status_code == 204
    cookie = response.headers["set-cookie"]
    assert cookie.startswith("__Host-session=")
    attributes = {attribute.strip().lower() for attribute in cookie.split(";")[1:]}
    assert attributes == {"max-age=34560000", "path=/", "samesite=strict", "secure", "httponly"}


def test_who_am_i_reports_the_driver_with_their_driver_code_on_a_joined_phone(
    joined_phone: TestClient,
) -> None:
    response = joined_phone.get("/api/me")

    assert response.status_code == 200
    assert response.json() == {"role": "driver", "driver_code": "D001"}


def test_the_same_invite_link_a_second_time_is_refused_as_already_used(
    app: FastAPI, invite_code: str, joined_phone: TestClient
) -> None:
    response = open_on_phone(app).post("/api/join", json={"code": invite_code})

    assert response.status_code == 409
    assert response.json()["detail"] == "Link already used. Ask your admin for a new link."


def test_an_invite_link_older_than_seven_days_is_refused_as_expired(
    app: FastAPI, invite_code: str, clock: FakeClock
) -> None:
    clock.advance(timedelta(days=7, minutes=1))

    response = open_on_phone(app).post("/api/join", json={"code": invite_code})

    assert response.status_code == 410
    assert response.json()["detail"] == "Link expired. Ask your admin for a new link."


def test_an_unknown_invite_link_is_refused(app: FastAPI, invite_code: str) -> None:
    response = open_on_phone(app).post("/api/join", json={"code": "unknown"})

    assert response.status_code == 404
    assert response.json()["detail"] == "Link not valid. Ask your admin for a new link."


def test_a_driver_session_on_an_admin_route_is_refused(joined_phone: TestClient) -> None:
    response = joined_phone.get("/api/admin/drivers")

    assert response.status_code == 403


def test_device_session_ends_after_four_hundred_days_without_use(
    joined_phone: TestClient, clock: FakeClock
) -> None:
    clock.advance(timedelta(days=400, minutes=1))

    response = joined_phone.get("/api/me")

    assert response.status_code == 401


def test_device_session_is_extended_each_time_it_is_used(
    joined_phone: TestClient, clock: FakeClock
) -> None:
    clock.advance(timedelta(days=300))
    assert joined_phone.get("/api/me").status_code == 200
    clock.advance(timedelta(days=300))

    response = joined_phone.get("/api/me")

    assert response.status_code == 200


def test_using_the_device_session_renews_its_cookie_for_four_hundred_days(
    joined_phone: TestClient,
) -> None:
    response = joined_phone.get("/api/me")

    cookie = response.headers["set-cookie"]
    assert cookie.startswith("__Host-session=")
    assert "Max-Age=34560000" in cookie


def test_an_ended_admin_session_does_not_hide_the_device_session(
    joined_phone: TestClient,
) -> None:
    joined_phone.cookies.set("__Host-admin-session", "ended")

    response = joined_phone.get("/api/me")

    assert response.json() == {"role": "driver", "driver_code": "D001"}
