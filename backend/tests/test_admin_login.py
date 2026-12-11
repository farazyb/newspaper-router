from collections.abc import Callable
from datetime import timedelta

from conftest import FakeClock
from fastapi.testclient import TestClient


def log_in_wrong(client: TestClient, times: int, clock: FakeClock, gap: timedelta) -> None:
    for _ in range(times):
        client.post("/api/admin/login", json={"password": "wrong"})
        clock.advance(gap)


def test_login_tells_the_admin_to_run_admin_password_when_none_is_set(client: TestClient) -> None:
    response = client.post("/api/admin/login", json={"password": "secret"})

    assert response.status_code == 409
    assert response.json()["code"] == "no_admin_password"


def test_login_with_the_password_set_by_admin_password_succeeds(
    client: TestClient, set_admin_password: Callable[[str], None]
) -> None:
    set_admin_password("secret")

    response = client.post("/api/admin/login", json={"password": "secret"})

    assert response.status_code == 204


def test_login_with_a_wrong_password_is_refused(
    client: TestClient, set_admin_password: Callable[[str], None]
) -> None:
    set_admin_password("secret")

    response = client.post("/api/admin/login", json={"password": "wrong"})

    assert response.status_code == 401
    assert response.json()["code"] == "wrong_password"


def test_login_sets_a_host_only_admin_session_cookie_for_thirty_days(
    client: TestClient, set_admin_password: Callable[[str], None]
) -> None:
    set_admin_password("secret")

    response = client.post("/api/admin/login", json={"password": "secret"})

    cookie = response.headers["set-cookie"]
    assert cookie.startswith("__Host-admin-session=")
    attributes = {attribute.strip().lower() for attribute in cookie.split(";")[1:]}
    assert attributes == {"max-age=2592000", "path=/", "samesite=strict", "secure", "httponly"}


def test_logout_ends_the_admin_session_and_clears_its_cookie(logged_in_client: TestClient) -> None:
    session = logged_in_client.cookies["__Host-admin-session"]

    response = logged_in_client.post("/api/admin/logout")

    assert response.status_code == 204
    assert "__Host-admin-session" not in logged_in_client.cookies
    replayed = logged_in_client.get(
        "/api/me", headers={"Cookie": f"__Host-admin-session={session}"}
    )
    assert replayed.status_code == 401


def test_logout_without_a_valid_admin_session_is_refused(logged_in_client: TestClient) -> None:
    session = logged_in_client.cookies["__Host-admin-session"]
    logged_in_client.post("/api/admin/logout")

    response = logged_in_client.post(
        "/api/admin/logout", headers={"Cookie": f"__Host-admin-session={session}"}
    )

    assert response.status_code == 401


def test_login_after_five_wrong_passwords_is_refused_even_with_the_right_one(
    client: TestClient, set_admin_password: Callable[[str], None], clock: FakeClock
) -> None:
    set_admin_password("secret")
    log_in_wrong(client, 5, clock, gap=timedelta(minutes=1))

    response = client.post("/api/admin/login", json={"password": "secret"})

    assert response.status_code == 429
    assert response.json()["code"] == "too_many_attempts"


def test_login_after_four_wrong_passwords_still_works(
    client: TestClient, set_admin_password: Callable[[str], None], clock: FakeClock
) -> None:
    set_admin_password("secret")
    log_in_wrong(client, 4, clock, gap=timedelta(minutes=1))

    response = client.post("/api/admin/login", json={"password": "secret"})

    assert response.status_code == 204


def test_login_works_again_fifteen_minutes_after_the_first_counted_wrong_password(
    client: TestClient, set_admin_password: Callable[[str], None], clock: FakeClock
) -> None:
    set_admin_password("secret")
    log_in_wrong(client, 5, clock, gap=timedelta(0))
    clock.advance(timedelta(minutes=15))

    response = client.post("/api/admin/login", json={"password": "secret"})

    assert response.status_code == 204


def test_wrong_passwords_spread_over_more_than_fifteen_minutes_never_refuse_login(
    client: TestClient, set_admin_password: Callable[[str], None], clock: FakeClock
) -> None:
    set_admin_password("secret")
    log_in_wrong(client, 5, clock, gap=timedelta(minutes=4))

    response = client.post("/api/admin/login", json={"password": "secret"})

    assert response.status_code == 204
