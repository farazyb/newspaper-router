import pytest
from fastapi.testclient import TestClient


@pytest.fixture
def anna(logged_in_client: TestClient) -> None:
    logged_in_client.post("/api/admin/drivers", json={"name": "Anna"})


@pytest.mark.usefixtures("anna")
def test_admin_renames_a_driver_and_keeps_their_driver_code(
    logged_in_client: TestClient,
) -> None:
    response = logged_in_client.patch("/api/admin/drivers/D001", json={"name": " Anne "})

    assert response.status_code == 200
    assert response.json() == {"code": "D001", "name": "Anne"}
    listed = logged_in_client.get("/api/admin/drivers").json()
    assert [(driver["code"], driver["name"]) for driver in listed] == [("D001", "Anne")]


@pytest.mark.usefixtures("anna")
def test_renaming_to_a_blank_name_is_refused(logged_in_client: TestClient) -> None:
    response = logged_in_client.patch("/api/admin/drivers/D001", json={"name": "  "})

    assert response.status_code == 422


@pytest.mark.usefixtures("anna")
def test_renaming_a_deleted_driver_is_refused(logged_in_client: TestClient) -> None:
    logged_in_client.delete("/api/admin/drivers/D001")

    response = logged_in_client.patch("/api/admin/drivers/D001", json={"name": "Anne"})

    assert response.status_code == 404
    assert response.json()["detail"] == "No driver has this driver code."
