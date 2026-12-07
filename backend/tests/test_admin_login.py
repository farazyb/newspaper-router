from fastapi.testclient import TestClient


def test_login_tells_the_admin_to_run_admin_password_when_none_is_set(client: TestClient) -> None:
    response = client.post("/api/admin/login", json={"password": "secret"})

    assert response.status_code == 409
    assert "admin-password" in response.json()["detail"]
