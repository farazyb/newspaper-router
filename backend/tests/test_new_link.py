import pytest
from fastapi import FastAPI
from fastapi.testclient import TestClient
from test_drivers import INVITE_LINK


def open_on_phone(app: FastAPI) -> TestClient:
    return TestClient(app, base_url="https://testserver")


def invite_code(invite_link: str) -> str:
    return invite_link.split("#")[1]


@pytest.fixture
def first_link(logged_in_client: TestClient) -> str:
    response = logged_in_client.post("/api/admin/drivers", json={"name": "Anna"})
    return response.json()["invite_link"]


def make_new_link(client: TestClient, driver_code: str) -> str:
    response = client.post(f"/api/admin/drivers/{driver_code}/invite-link")
    assert response.status_code == 201
    return response.json()["invite_link"]


def test_new_link_gives_the_driver_a_fresh_invite_link(
    logged_in_client: TestClient, first_link: str
) -> None:
    response = logged_in_client.post("/api/admin/drivers/D001/invite-link")

    assert response.status_code == 201
    driver = response.json()
    assert (driver["code"], driver["name"]) == ("D001", "Anna")
    assert INVITE_LINK.fullmatch(driver["invite_link"])
    assert driver["invite_link"] != first_link


def test_new_link_cancels_the_unused_link(
    app: FastAPI, logged_in_client: TestClient, first_link: str
) -> None:
    make_new_link(logged_in_client, "D001")

    response = open_on_phone(app).post("/api/join", json={"code": invite_code(first_link)})

    assert response.status_code == 404


def test_new_link_keeps_joined_devices_working(
    app: FastAPI, logged_in_client: TestClient, first_link: str
) -> None:
    phone = open_on_phone(app)
    phone.post("/api/join", json={"code": invite_code(first_link)})

    make_new_link(logged_in_client, "D001")

    assert phone.get("/api/me").json() == {"role": "driver", "driver_code": "D001"}


def test_a_second_phone_joins_the_same_driver_through_a_new_link(
    app: FastAPI, logged_in_client: TestClient, first_link: str
) -> None:
    first_phone = open_on_phone(app)
    first_phone.post("/api/join", json={"code": invite_code(first_link)})
    second_phone = open_on_phone(app)

    second_phone.post(
        "/api/join", json={"code": invite_code(make_new_link(logged_in_client, "D001"))}
    )

    driver = {"role": "driver", "driver_code": "D001"}
    assert first_phone.get("/api/me").json() == driver
    assert second_phone.get("/api/me").json() == driver


def test_new_link_for_an_unknown_driver_code_is_refused(logged_in_client: TestClient) -> None:
    response = logged_in_client.post("/api/admin/drivers/D404/invite-link")

    assert response.status_code == 404
