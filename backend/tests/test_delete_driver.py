import pytest
from fastapi import FastAPI
from fastapi.testclient import TestClient


def open_on_phone(app: FastAPI) -> TestClient:
    return TestClient(app, base_url="https://testserver")


def invite_code(invite_link: str) -> str:
    return invite_link.split("#")[1]


@pytest.fixture
def invite_link(logged_in_client: TestClient) -> str:
    response = logged_in_client.post("/api/admin/drivers", json={"name": "Anna"})
    return response.json()["invite_link"]


def test_deleting_a_driver_shuts_out_every_device_at_once(
    app: FastAPI, logged_in_client: TestClient, invite_link: str
) -> None:
    phone = open_on_phone(app)
    phone.post("/api/join", json={"code": invite_code(invite_link)})

    response = logged_in_client.delete("/api/admin/drivers/D001")

    assert response.status_code == 204
    assert phone.get("/api/me").status_code == 401


def test_deleting_a_driver_cancels_their_unused_invite_link(
    app: FastAPI, logged_in_client: TestClient, invite_link: str
) -> None:
    logged_in_client.delete("/api/admin/drivers/D001")

    response = open_on_phone(app).post("/api/join", json={"code": invite_code(invite_link)})

    assert response.status_code == 404


def test_a_deleted_driver_leaves_the_list_and_their_code_is_not_reused(
    logged_in_client: TestClient, invite_link: str
) -> None:
    logged_in_client.delete("/api/admin/drivers/D001")

    created = logged_in_client.post("/api/admin/drivers", json={"name": "Bram"}).json()

    assert created["code"] == "D002"
    assert [driver["code"] for driver in logged_in_client.get("/api/admin/drivers").json()] == [
        "D002"
    ]


def test_new_link_for_a_deleted_driver_is_refused(
    logged_in_client: TestClient, invite_link: str
) -> None:
    logged_in_client.delete("/api/admin/drivers/D001")

    response = logged_in_client.post("/api/admin/drivers/D001/invite-link")

    assert response.status_code == 404


def test_deleting_an_unknown_driver_is_refused(logged_in_client: TestClient) -> None:
    response = logged_in_client.delete("/api/admin/drivers/D404")

    assert response.status_code == 404
    assert response.json()["detail"] == "No driver has this driver code."
