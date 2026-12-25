from conftest import join_phone, share
from fastapi import FastAPI
from fastapi.testclient import TestClient
from route_list_pdf import Line, Mutation, Note, Street, build_route_list_pdf


def test_mutation_lines_that_flag_no_stop_are_listed_as_printed_in_order(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL")]]],
        mutations=[
            Mutation("Voorbeeldweg 8, ALMERE", code="XX"),
            Mutation("Testlaan 2O, ALMERE", title="NRC", name="Jansen"),
        ],
    )

    day = share(phone, pdf)[1]

    assert day["mutations"] == [
        "XX · 23-05-2026 · TEL · 1 · ZA · Voorbeeldweg 8, ALMERE · Smit",
        "AF · 23-05-2026 · NRC · 1 · ZA · Testlaan 20, ALMERE · Jansen",
    ]
    assert [(stop["number"], stop["new_subscriber"]) for stop in day["stops"]] == [("8", False)]


def test_an_af_line_flags_every_stop_at_its_address_and_is_not_listed(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    pdf = build_route_list_pdf(
        [
            [
                [
                    Street("VOORBEELDWEG"),
                    Line("24", "NRC"),
                    Line("24 42", "VK"),
                    Line("24", "TEL"),
                    Street("PROEFLAAN"),
                    Line("24", "HP"),
                ]
            ]
        ],
        mutations=[Mutation("Voorbeeldweg 24, ALMERE")],
    )

    day = share(phone, pdf)[1]

    assert [(stop["street"], stop["number"], stop["new_subscriber"]) for stop in day["stops"]] == [
        ("VOORBEELDWEG", "24", True),
        ("VOORBEELDWEG", "24 42", False),
        ("VOORBEELDWEG", "24", True),
        ("PROEFLAAN", "24", False),
    ]
    assert day["mutations"] == []
    assert phone.get("/api/days").json()[0] == day


def test_an_af_line_with_the_full_street_name_flags_the_stop_that_prints_it_cut_off(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    pdf = build_route_list_pdf(
        [[[Street("AUDRE LORDESTR"), Line("1 A", "TEL")]]],
        mutations=[Mutation("Audre Lordestraat 1A, ALMERE")],
    )

    day = share(phone, pdf)[1]

    assert [stop["new_subscriber"] for stop in day["stops"]] == [True]
    assert day["mutations"] == []


def test_mutations_without_an_address_heading_are_all_listed(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL")]]],
        mutations=[Mutation("Voorbeeldweg 8, ALMERE")],
        address_heading="Adresregel",
    )

    status, day = share(phone, pdf)

    assert status == 200
    assert day["mutations"] == ["AF · 23-05-2026 · TEL · 1 · ZA · Voorbeeldweg 8, ALMERE · Smit"]
    assert [stop["new_subscriber"] for stop in day["stops"]] == [False]


def test_sharing_a_sheet_again_replaces_its_notes_flags_and_mutations(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")
    first = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL"), Note("achter het hek")]]],
        mutations=[
            Mutation("Voorbeeldweg 8, ALMERE"),
            Mutation("Testlaan 2, ALMERE", code="XX"),
        ],
    )
    share(phone, first)

    share(phone, build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("8", "TEL")]]]))

    day = phone.get("/api/days").json()[0]
    assert (day["stops"][0]["notes"], day["stops"][0]["new_subscriber"], day["mutations"]) == (
        [],
        False,
        [],
    )
