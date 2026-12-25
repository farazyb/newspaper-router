from backend.days.adapters.http import MAX_UPLOAD_BYTES
from conftest import create_invite_code, open_on_phone
from fastapi import FastAPI
from fastapi.testclient import TestClient
from route_list_pdf import Line, Street, build_route_list_pdf

PDF = {"Content-Type": "application/pdf"}


def share(phone: TestClient, pdf: bytes) -> tuple[int, dict[str, object]]:
    response = phone.post("/api/days", content=pdf, headers=PDF)
    return response.status_code, response.json()


def join_phone(app: FastAPI, admin: TestClient, name: str) -> TestClient:
    phone = open_on_phone(app)
    phone.post("/api/join", json={"code": create_invite_code(admin, name)})
    return phone


def almere_poort(
    date_text: str = "23-O5-2O26", code: str = "1315 9OO", stop: Line | None = None
) -> bytes:
    stop = stop or Line("317", "HFD")
    return build_route_list_pdf(
        [[[Street("TESTSTRAAT"), stop, Line("331", "NRC")]]],
        code=code,
        date_text=date_text,
    )


def unresolved_stop(number: str, code: str) -> dict[str, object]:
    return {
        "street": "TESTSTRAAT",
        "number": number,
        "titles": [{"code": code, "count": None, "days": "", "name": ""}],
        "notes": [],
        "new_subscriber": False,
        "delivery_point": None,
    }


def test_sharing_a_route_list_returns_its_day_with_stops_in_pdf_order(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")

    status, day = share(phone, almere_poort())

    assert status == 200
    assert day == {
        "id": 1,
        "driver_code": "D001",
        "district_code": "1315 900",
        "district_name": "Almere Poort",
        "delivery_date": "2026-05-23",
        "stops": [
            unresolved_stop("317", "HFD"),
            unresolved_stop("331", "NRC"),
        ],
        "mutations": [],
    }


def test_sharing_again_replaces_the_stops_of_the_same_day(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    share(phone, almere_poort())

    share(phone, almere_poort(stop=Line("300", "VK")))

    days = phone.get("/api/days").json()
    assert [stop["number"] for stop in days[0]["stops"]] == ["300", "331"]
    assert len(days) == 1


def test_two_districts_on_one_date_are_two_days(app: FastAPI, logged_in_client: TestClient) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    share(phone, almere_poort(code="1315 9OO"))
    share(phone, almere_poort(code="1316 9O1"))

    days = phone.get("/api/days").json()

    assert [day["district_code"] for day in days] == ["1315 900", "1316 901"]


def test_days_come_newest_date_first(app: FastAPI, logged_in_client: TestClient) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    share(phone, almere_poort(date_text="23-O5-2O26"))
    share(phone, almere_poort(date_text="3O-O5-2O26"))

    days = phone.get("/api/days").json()

    assert [day["delivery_date"] for day in days] == ["2026-05-30", "2026-05-23"]


def printed_may_date(day_of_month: int) -> str:
    return f"{day_of_month:02d}-05-2026".replace("0", "O")


def test_a_driver_gets_only_their_14_newest_days(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    for day_of_month in range(1, 16):
        share(phone, almere_poort(date_text=printed_may_date(day_of_month)))

    days = phone.get("/api/days").json()

    assert [day["delivery_date"] for day in days] == [
        f"2026-05-{day_of_month:02d}" for day_of_month in range(15, 1, -1)
    ]


def test_the_admin_gets_the_14_newest_days_counted_across_drivers(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    share(anna, almere_poort(date_text=printed_may_date(1)))
    for day_of_month in range(2, 9):
        share(anna, almere_poort(date_text=printed_may_date(day_of_month)))
        share(bram, almere_poort(date_text=printed_may_date(day_of_month)))

    days = logged_in_client.get("/api/days").json()

    assert [(day["delivery_date"], day["driver_code"]) for day in days] == [
        (f"2026-05-{day_of_month:02d}", driver_code)
        for day_of_month in range(8, 1, -1)
        for driver_code in ("D001", "D002")
    ]


def test_a_file_that_is_not_a_route_list_is_refused_and_saves_nothing(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")

    status, body = share(phone, b"not a pdf")

    assert (status, body["code"]) == (422, "not_a_route_list")
    assert phone.get("/api/days").json() == []


def test_a_driver_sees_only_their_own_days(app: FastAPI, logged_in_client: TestClient) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    share(anna, almere_poort())

    assert bram.get("/api/days").json() == []
    assert share(bram, almere_poort())[1]["driver_code"] == "D002"
    assert [day["driver_code"] for day in anna.get("/api/days").json()] == ["D001"]


def test_the_admin_reads_every_drivers_days_with_driver_code(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    anna = join_phone(app, logged_in_client, "Anna")
    bram = join_phone(app, logged_in_client, "Bram")
    share(anna, almere_poort())
    share(bram, almere_poort())

    days = logged_in_client.get("/api/days").json()

    assert [day["driver_code"] for day in days] == ["D001", "D002"]


def test_the_admin_cannot_share_a_route_list(logged_in_client: TestClient) -> None:
    response = logged_in_client.post("/api/days", content=almere_poort(), headers=PDF)

    assert response.status_code == 403
    assert response.json()["code"] == "driver_only"


def test_upload_larger_than_the_limit_is_refused_with_413_and_saves_nothing(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")

    response = phone.post("/api/days", content=b"x" * (MAX_UPLOAD_BYTES + 1), headers=PDF)

    assert response.status_code == 413
    assert response.json()["code"] == "upload_too_large"
    assert phone.get("/api/days").json() == []
