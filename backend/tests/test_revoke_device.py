import pytest
from conftest import invite_code, open_on_phone
from fastapi import FastAPI
from fastapi.testclient import TestClient


def join_on_new_phone(app: FastAPI, client: TestClient) -> TestClient:
    invite_link = client.post("/api/admin/drivers/D001/invite-link").json()["invite_link"]
    phone = open_on_phone(app)
    phone.post("/api/join", json={"code": invite_code(invite_link)})
    return phone


def device_ids(client: TestClient) -> list[int]:
    return [device["id"] for device in client.get("/api/admin/drivers").json()[0]["devices"]]


@pytest.fixture
def phones(app: FastAPI, logged_in_client: TestClient) -> tuple[TestClient, TestClient]:
    logged_in_client.post("/api/admin/drivers", json={"name": "Anna"})
    return join_on_new_phone(app, logged_in_client), join_on_new_phone(app, logged_in_client)


def test_revoking_a_device_shuts_out_only_that_device(
    logged_in_client: TestClient, phones: tuple[TestClient, TestClient]
) -> None:
    lost_phone, other_phone = phones
    lost_id, other_id = device_ids(logged_in_client)

    response = logged_in_client.delete(f"/api/admin/drivers/D001/devices/{lost_id}")

    assert response.status_code == 204
    assert lost_phone.get("/api/me").status_code == 401
    assert other_phone.get("/api/me").status_code == 200
    assert device_ids(logged_in_client) == [other_id]


@pytest.mark.usefixtures("phones")
def test_revoking_a_device_of_another_driver_is_refused(logged_in_client: TestClient) -> None:
    logged_in_client.post("/api/admin/drivers", json={"name": "Bram"})
    device_id = device_ids(logged_in_client)[0]

    response = logged_in_client.delete(f"/api/admin/drivers/D002/devices/{device_id}")

    assert response.status_code == 404
    assert response.json()["detail"] == "This driver has no device with this id."
