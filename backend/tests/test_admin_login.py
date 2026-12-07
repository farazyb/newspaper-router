from collections.abc import Callable

from fastapi.testclient import TestClient


def test_login_tells_the_admin_to_run_admin_password_when_none_is_set(client: TestClient) -> None:
    response = client.post("/api/admin/login", json={"password": "secret"})

    assert response.status_code == 409
    assert "admin-password" in response.json()["detail"]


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
