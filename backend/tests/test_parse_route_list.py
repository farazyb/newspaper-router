from datetime import date

import pytest
from backend.days.domain.not_a_route_list_error import NotARouteListError
from backend.days.domain.stop import Stop
from backend.days.use_cases.parse_route_list import parse_route_list
from route_list_pdf import Line, Note, Street, build_route_list_pdf


def test_header_gives_district_and_date_with_letter_o_read_as_zero() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("8", "TEL")]]])

    route_list = parse_route_list(pdf)

    assert route_list.district_code == "1315 900"
    assert route_list.district_name == "Almere Poort"
    assert route_list.delivery_date == date(2026, 5, 23)


def test_numbered_lines_follow_their_street_header_with_number_as_printed() -> None:
    pdf = build_route_list_pdf(
        [
            [
                [
                    Street("VOORBEELDWEG"),
                    Line("8", "TEL"),
                    Line("12", "VK"),
                    Street("PROEFLAAN"),
                    Line("5", "AD"),
                ]
            ]
        ]
    )

    assert parse_route_list(pdf).stops == [
        Stop(street="VOORBEELDWEG", number="8", titles=["TEL"]),
        Stop(street="VOORBEELDWEG", number="12", titles=["VK"]),
        Stop(street="PROEFLAAN", number="5", titles=["AD"]),
    ]


def test_letter_o_in_a_house_number_is_read_as_zero() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("3O7", "NRC"), Line("1OO", "HP")]]])

    numbers = [stop.number for stop in parse_route_list(pdf).stops]

    assert numbers == ["307", "100"]


def test_addition_stays_part_of_the_number() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("24 42", "NRC")]]])

    assert parse_route_list(pdf).stops == [
        Stop(street="VOORBEELDWEG", number="24 42", titles=["NRC"])
    ]


def test_columns_are_read_top_to_bottom_then_left_to_right_then_page_by_page() -> None:
    pdf = build_route_list_pdf(
        [
            [[Street("A"), Line("1", "AD")], [Street("B"), Line("2", "AD")]],
            [[Street("C"), Line("3", "AD")]],
        ]
    )

    assert [stop.number for stop in parse_route_list(pdf).stops] == ["1", "2", "3"]


def test_street_continues_in_the_next_column_without_a_repeated_header() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("8", "TEL")], [Line("12", "VK")]]])

    assert [stop.street for stop in parse_route_list(pdf).stops] == ["VOORBEELDWEG", "VOORBEELDWEG"]


def test_repeated_street_header_at_a_column_top_continues_the_street() -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL")], [Street("VOORBEELDWEG"), Line("12", "VK")]]]
    )

    assert [stop.street for stop in parse_route_list(pdf).stops] == ["VOORBEELDWEG", "VOORBEELDWEG"]


def test_lines_without_a_number_are_left_out_and_the_file_is_still_accepted() -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL"), Note("DUIN"), Line("12", "VK")]]]
    )

    assert [stop.number for stop in parse_route_list(pdf).stops] == ["8", "12"]


def test_same_street_and_number_on_neighbouring_lines_merge_into_one_stop() -> None:
    pdf = build_route_list_pdf(
        [
            [
                [
                    Street("TESTSTRAAT"),
                    Line("317", "HFD"),
                    Line("317", "HP"),
                    Line("331", "NRC"),
                    Line("317", "VK"),
                ]
            ]
        ]
    )

    assert parse_route_list(pdf).stops == [
        Stop(street="TESTSTRAAT", number="317", titles=["HFD", "HP"]),
        Stop(street="TESTSTRAAT", number="331", titles=["NRC"]),
        Stop(street="TESTSTRAAT", number="317", titles=["VK"]),
    ]


def test_pdf_without_the_route_list_header_is_refused() -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL")]]], code="Invoice", date_text="x"
    )

    with pytest.raises(NotARouteListError):
        parse_route_list(pdf)


@pytest.mark.parametrize("content", [b"", b"just some text"])
def test_empty_or_non_pdf_file_is_refused(content: bytes) -> None:
    with pytest.raises(NotARouteListError):
        parse_route_list(content)
