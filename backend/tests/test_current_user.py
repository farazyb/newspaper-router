from datetime import timedelta

import pytest
from conftest import FakeClock, create_invite_code, join_from_app, open_on_phone
from fastapi import FastAPI
from fastapi.testclient import TestClient


def test_who_am_i_reports_the_admin_with_an_admin_session(logged_in_client: TestClient) -> None:
    response = logged_in_client.get("/api/me")

    assert response.status_code == 200
    assert response.json() == {"role": "admin"}


def test_who_am_i_refuses_a_caller_without_a_session(client: TestClient) -> None:
    response = client.get("/api/me")

    assert response.status_code == 401
    assert response.json()["code"] == "not_signed_in"


def test_admin_session_ends_after_thirty_days_without_use(
    logged_in_client: TestClient, clock: FakeClock
) -> None:
    clock.advance(timedelta(days=30, minutes=1))

    response = logged_in_client.get("/api/me")

    assert response.status_code == 401


def test_admin_session_is_extended_each_time_it_is_used(
    logged_in_client: TestClient, clock: FakeClock
) -> None:
    clock.advance(timedelta(days=20))
    assert logged_in_client.get("/api/me").status_code == 200
    clock.advance(timedelta(days=20))

    response = logged_in_client.get("/api/me")

    assert response.status_code == 200


def test_using_the_admin_session_renews_its_cookie_for_thirty_days(
    logged_in_client: TestClient,
) -> None:
    response = logged_in_client.get("/api/me")

    cookie = response.headers["set-cookie"]
    assert cookie.startswith("__Host-admin-session=")
    assert "Max-Age=2592000" in cookie


def make_bearer_header(device_session: str) -> dict[str, str]:
    return {"Authorization": f"Bearer {device_session}"}


def test_who_am_i_reports_the_driver_of_the_bearer_device_session_and_sets_no_cookie(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    device_session = join_from_app(open_on_phone(app), create_invite_code(logged_in_client, "Anna"))

    response = open_on_phone(app).get("/api/me", headers=make_bearer_header(device_session))

    assert response.status_code == 200
    assert response.json() == {"role": "driver", "driver_code": "D001"}
    assert "set-cookie" not in response.headers


def test_the_bearer_wins_over_a_device_session_cookie_of_another_driver(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = open_on_phone(app)
    phone.post("/api/join", json={"code": create_invite_code(logged_in_client, "Anna")})
    device_session = join_from_app(open_on_phone(app), create_invite_code(logged_in_client, "Bram"))

    response = phone.get("/api/me", headers=make_bearer_header(device_session))

    assert response.json() == {"role": "driver", "driver_code": "D002"}


@pytest.mark.parametrize("device_session", ["unknown", ""])
def test_a_bearer_that_is_no_device_session_is_refused_even_with_a_valid_admin_session(
    logged_in_client: TestClient, device_session: str
) -> None:
    response = logged_in_client.get("/api/me", headers=make_bearer_header(device_session))

    assert response.status_code == 401
    assert response.json()["code"] == "not_signed_in"


def test_the_bearer_of_a_revoked_device_is_refused(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    device_session = join_from_app(open_on_phone(app), create_invite_code(logged_in_client, "Anna"))
    device_id = logged_in_client.get("/api/admin/drivers").json()[0]["devices"][0]["id"]
    logged_in_client.delete(f"/api/admin/drivers/D001/devices/{device_id}")

    response = open_on_phone(app).get("/api/me", headers=make_bearer_header(device_session))

    assert response.status_code == 401
    assert response.json()["code"] == "not_signed_in"


def test_the_bearer_of_a_deleted_driver_is_refused(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    device_session = join_from_app(open_on_phone(app), create_invite_code(logged_in_client, "Anna"))
    logged_in_client.delete("/api/admin/drivers/D001")

    response = open_on_phone(app).get("/api/me", headers=make_bearer_header(device_session))

    assert response.status_code == 401
    assert response.json()["code"] == "not_signed_in"


def test_the_openapi_offers_the_device_session_as_a_bearer_token(app: FastAPI) -> None:
    schemes = app.openapi()["components"]["securitySchemes"].values()

    assert {"type": "http", "scheme": "bearer"} in [
        {"type": scheme["type"], "scheme": scheme.get("scheme")} for scheme in schemes
    ]
