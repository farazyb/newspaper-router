from datetime import date

import pytest
from backend.days.domain.not_a_route_list_error import NotARouteListError
from backend.days.domain.stop import Stop
from backend.days.domain.title import Title
from backend.days.use_cases.parse_route_list import parse_route_list
from route_list_pdf import (
    Continuation,
    EndOfList,
    Line,
    Note,
    Street,
    build_route_list_pdf,
)


def test_header_gives_district_and_date_with_letter_o_read_as_zero() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("8", "TEL")]]])

    route_list = parse_route_list(pdf)[0]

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

    assert parse_route_list(pdf)[0].stops == [
        Stop(street="VOORBEELDWEG", number="8", titles=[Title(code="TEL")]),
        Stop(street="VOORBEELDWEG", number="12", titles=[Title(code="VK")]),
        Stop(street="PROEFLAAN", number="5", titles=[Title(code="AD")]),
    ]


def test_letter_o_in_a_house_number_is_read_as_zero() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("3O7", "NRC"), Line("1OO", "HP")]]])

    numbers = [stop.number for stop in parse_route_list(pdf)[0].stops]

    assert numbers == ["307", "100"]


def test_addition_stays_part_of_the_number() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("24 42", "NRC")]]])

    assert parse_route_list(pdf)[0].stops == [
        Stop(street="VOORBEELDWEG", number="24 42", titles=[Title(code="NRC")])
    ]


def test_columns_are_read_top_to_bottom_then_left_to_right_then_page_by_page() -> None:
    pdf = build_route_list_pdf(
        [
            [[Street("A"), Line("1", "AD")], [Street("B"), Line("2", "AD")]],
            [[Street("C"), Line("3", "AD")]],
        ]
    )

    assert [stop.number for stop in parse_route_list(pdf)[0].stops] == ["1", "2", "3"]


def test_street_continues_in_the_next_column_without_a_repeated_header() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("8", "TEL")], [Line("12", "VK")]]])

    assert [stop.street for stop in parse_route_list(pdf)[0].stops] == [
        "VOORBEELDWEG",
        "VOORBEELDWEG",
    ]


def test_repeated_street_header_at_a_column_top_continues_the_street() -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL")], [Street("VOORBEELDWEG"), Line("12", "VK")]]]
    )

    assert [stop.street for stop in parse_route_list(pdf)[0].stops] == [
        "VOORBEELDWEG",
        "VOORBEELDWEG",
    ]


def test_lines_without_a_number_make_no_stop_of_their_own() -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL"), Note("achter het hek"), Line("12", "VK")]]]
    )

    assert [stop.number for stop in parse_route_list(pdf)[0].stops] == ["8", "12"]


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

    assert parse_route_list(pdf)[0].stops == [
        Stop(street="TESTSTRAAT", number="317", titles=[Title(code="HFD"), Title(code="HP")]),
        Stop(street="TESTSTRAAT", number="331", titles=[Title(code="NRC")]),
        Stop(street="TESTSTRAAT", number="317", titles=[Title(code="VK")]),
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


PAGE_WITHOUT_MEDIA_BOX = (
    b"%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n"
    b"2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n"
    b"3 0 obj<</Type/Page/Parent 2 0 R>>endobj\n"
    b"trailer<</Root 1 0 R/Size 4>>\n%%EOF"
)


def test_pdf_whose_page_cannot_be_read_is_refused() -> None:
    with pytest.raises(NotARouteListError):
        parse_route_list(PAGE_WITHOUT_MEDIA_BOX)


def test_route_list_without_any_readable_stop_is_refused() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Note("DUIN")]]])

    with pytest.raises(NotARouteListError):
        parse_route_list(pdf)


def test_district_code_with_a_letter_o_in_the_first_group_is_read_as_zero() -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line("8", "TEL")]]], code="13O5 9OO")

    assert parse_route_list(pdf)[0].district_code == "1305 900"


@pytest.mark.parametrize("street", ["1E OOSTERTESTSTRAAT", "OP DE DIJK"])
def test_street_header_starting_with_a_number_like_word_still_starts_a_street(street: str) -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL"), Street(street), Line("12", "NRC")]]]
    )

    assert parse_route_list(pdf)[0].stops == [
        Stop(street="VOORBEELDWEG", number="8", titles=[Title(code="TEL")]),
        Stop(street=street, number="12", titles=[Title(code="NRC")]),
    ]


@pytest.mark.parametrize("number", ["123 A", "10BIS", "12-14", "6 A 2"])
def test_letter_addition_stays_part_of_the_number_and_the_title_is_the_next_word(
    number: str,
) -> None:
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), Line(number, "TEL")]]])

    assert parse_route_list(pdf)[0].stops == [
        Stop(street="VOORBEELDWEG", number=number, titles=[Title(code="TEL")])
    ]


def test_a_stop_on_the_last_row_of_a_full_column_is_read() -> None:
    lines = [Line(str(number), "TEL") for number in range(1, 30)]
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), *lines]]])

    assert [stop.number for stop in parse_route_list(pdf)[0].stops] == [
        line.number for line in lines
    ]


def test_a_street_header_is_read_without_the_city_printed_after_it() -> None:
    pdf = build_route_list_pdf([[[Street("TESTLAAN, ALMERE"), Line("36", "NRC")]]])

    assert [stop.street for stop in parse_route_list(pdf)[0].stops] == ["TESTLAAN"]


def test_each_newspaper_carries_its_printed_count_delivery_days_and_name() -> None:
    pdf = build_route_list_pdf(
        [
            [
                [
                    Street("VOORBEELDWEG"),
                    Line("70", "AD", name="Winkel Voorbeeld-", count=3),
                    Line("72", "HP", count=1),
                    Line("74", "NRC", days="DO-ZA", name="De Boer"),
                ]
            ]
        ]
    )

    assert [stop.titles for stop in parse_route_list(pdf)[0].stops] == [
        [Title(code="AD", count=3, name="Winkel Voorbeeld-")],
        [Title(code="HP", count=1)],
        [Title(code="NRC", days="DO-ZA", name="De Boer")],
    ]


@pytest.mark.parametrize("count_offset", [112, 106.6], ids=["starts", "ends"])
def test_a_count_of_two_digits_is_read_wherever_it_is_aligned(count_offset: float) -> None:
    line = Line("70", "AD", days="DO-ZA", count=12, count_offset=count_offset)
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), line]]])

    assert parse_route_list(pdf)[0].stops[0].titles == [Title(code="AD", count=12, days="DO-ZA")]


@pytest.mark.parametrize(
    ("mark", "printed", "count"),
    [("XX", 3, 3), ("LV", "", None)],
    ids=["another-mark", "no-digits"],
)
def test_only_the_digits_before_st_are_read_as_the_count(
    mark: str, printed: int | str, count: int | None
) -> None:
    line = Line("70", "AD", days="ZA", count=printed, copies_mark=mark)
    pdf = build_route_list_pdf([[[Street("VOORBEELDWEG"), line]]])

    assert parse_route_list(pdf)[0].stops[0].titles == [Title(code="AD", count=count, days="ZA")]


def test_a_numbered_line_without_a_newspaper_still_owns_the_lines_below_it() -> None:
    pdf = build_route_list_pdf(
        [
            [
                [
                    Street("VOORBEELDWEG"),
                    Line("8", "TEL"),
                    Line("12", ""),
                    Note("zonder adres"),
                    Continuation("NRC"),
                    Note("achter het hek"),
                ]
            ]
        ]
    )

    assert parse_route_list(pdf)[0].stops == [
        Stop(street="VOORBEELDWEG", number="8", titles=[Title(code="TEL")]),
        Stop(
            street="VOORBEELDWEG",
            number="12",
            titles=[Title(code="NRC")],
            notes=["achter het hek"],
        ),
    ]


def test_lines_below_a_bold_line_without_a_house_number_are_left_out() -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("8", "TEL"), Line("A", "VK"), Continuation("NRC")]]]
    )

    assert parse_route_list(pdf)[0].stops == [
        Stop(street="VOORBEELDWEG", number="8", titles=[Title(code="TEL")])
    ]


def test_a_name_printed_a_little_above_its_row_stays_with_its_newspaper() -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("101", "NRC", name="De Boer", name_rise=1.5)]]]
    )

    assert parse_route_list(pdf)[0].stops[0].titles == [Title(code="NRC", name="De Boer")]


def test_a_line_without_a_number_adds_its_newspaper_to_the_stop_above() -> None:
    pdf = build_route_list_pdf(
        [[[Street("VOORBEELDWEG"), Line("70", "AD"), Continuation("TEL", "ZA", "Jansen", 2)]]]
    )

    assert parse_route_list(pdf)[0].stops == [
        Stop(
            street="VOORBEELDWEG",
            number="70",
            titles=[Title(code="AD"), Title(code="TEL", count=2, days="ZA", name="Jansen")],
        )
    ]


def test_notes_stay_as_printed_with_the_stop_above_and_newspapers_around_them_too() -> None:
    pdf = build_route_list_pdf(
        [
            [
                [
                    Street("VOORBEELDWEG"),
                    Line("70", "AD"),
                    Note("achter het hek"),
                    Continuation("TEL"),
                    Note("bel 2O6, niet 208."),
                ]
            ]
        ]
    )

    assert parse_route_list(pdf)[0].stops == [
        Stop(
            street="VOORBEELDWEG",
            number="70",
            titles=[Title(code="AD"), Title(code="TEL")],
            notes=["achter het hek", "bel 2O6, niet 208."],
        )
    ]


def test_a_stop_that_continues_in_the_next_column_and_page_stays_one_stop() -> None:
    pdf = build_route_list_pdf(
        [
            [
                [Street("VOORBEELDWEG"), Line("24", "NRC")],
                [Street("VOORBEELDWEG"), Line("24", "VK"), Note("achter het hek")],
            ],
            [[Continuation("TEL")]],
        ]
    )

    assert parse_route_list(pdf)[0].stops == [
        Stop(
            street="VOORBEELDWEG",
            number="24",
            titles=[Title(code="NRC"), Title(code="VK"), Title(code="TEL")],
            notes=["achter het hek"],
        )
    ]


def test_a_note_or_line_without_a_number_under_a_new_street_header_is_skipped() -> None:
    pdf = build_route_list_pdf(
        [
            [
                [
                    Note("boven de eerste straat"),
                    Street("VOORBEELDWEG"),
                    Line("8", "TEL"),
                    Street("PROEFLAAN"),
                    Note("zonder adres"),
                    Continuation("VK"),
                    Line("5", "AD"),
                ]
            ]
        ]
    )

    assert parse_route_list(pdf)[0].stops == [
        Stop(street="VOORBEELDWEG", number="8", titles=[Title(code="TEL")]),
        Stop(street="PROEFLAAN", number="5", titles=[Title(code="AD")]),
    ]


def test_tables_page_headers_footers_and_the_end_line_are_not_read() -> None:
    pdf = build_route_list_pdf(
        [
            [[Street("VOORBEELDWEG"), Line("8", "TEL")], [Line("12", "VK")]],
            [[Line("14", "AD"), EndOfList()], [Line("16", "HP")]],
        ]
    )

    stops = parse_route_list(pdf)[0].stops

    assert [(stop.number, [title.code for title in stop.titles], stop.notes) for stop in stops] == [
        ("8", ["TEL"], []),
        ("12", ["VK"], []),
        ("14", ["AD"], []),
        ("16", ["HP"], []),
    ]
