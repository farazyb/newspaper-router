from datetime import timedelta

from conftest import FakeClock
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
