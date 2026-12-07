from fastapi.testclient import TestClient


def test_who_am_i_reports_the_admin_with_an_admin_session(logged_in_client: TestClient) -> None:
    response = logged_in_client.get("/api/me")

    assert response.status_code == 200
    assert response.json() == {"role": "admin"}


def test_who_am_i_refuses_a_caller_without_a_session(client: TestClient) -> None:
    response = client.get("/api/me")

    assert response.status_code == 401
