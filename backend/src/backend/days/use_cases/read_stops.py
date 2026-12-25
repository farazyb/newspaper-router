import re

from pdfplumber.page import Page

from backend.days.domain.stop import Stop
from backend.days.domain.title import Title
from backend.days.use_cases.page_layout import (
    POSITION_TOLERANCE,
    Word,
    is_bold,
    is_underlined,
    read_column_lines,
)
from backend.days.use_cases.read_zero import read_number_word, read_zero

NOTE_OFFSET = 14
NEWSPAPER_OFFSET = 48
COPIES_MARK_OFFSET = 90
NAME_OFFSET = 179

COUNT = re.compile(r"([\dO]*)st\.")


def read_stops(pages: list[Page]) -> list[Stop]:
    """Read the stops in the columns of every page, in printed order.

    A line without a house number, or a note, belongs to the numbered line above it on the
    same street, also in the next column or page; with none it is left out, as is a note
    while that house number has no newspaper yet.
    """
    stops: list[Stop] = []
    street, number = "", ""
    for page in pages:
        for left, line in read_column_lines(page):
            if is_street_header(line, page):
                header = read_street(line)
                if header != street:
                    street, number = header, ""
                continue
            if is_bold(line[0]):
                number = read_number(line)
                title = read_title(left, line)
            elif is_at(line, left, NEWSPAPER_OFFSET):
                title = read_title(left, line)
            else:
                if is_at(line, left, NOTE_OFFSET):
                    add_note(stops, street, number, line)
                continue
            if number and title is not None:
                add_title(stops, street, number, title)
    return stops


def is_street_header(line: list[Word], page: Page) -> bool:
    return all(is_bold(word) for word in line) and is_underlined(line[0], page)


def read_street(line: list[Word]) -> str:
    """Return the street a header names, without the city printed after its comma."""
    return " ".join(word["text"] for word in line).split(",")[0]


def read_number(line: list[Word]) -> str:
    """Return the house number the line's leading bold words print.

    It is empty when they do not start with a digit.
    """
    number_end = next((i for i, word in enumerate(line) if not is_bold(word)), len(line))
    number = " ".join(read_number_word(word["text"]) for word in line[:number_end])
    return number if number[:1].isdigit() else ""


def is_at(line: list[Word], left: int, offset: int) -> bool:
    return abs(line[0]["x0"] - left - offset) <= POSITION_TOLERANCE


def add_title(stops: list[Stop], street: str, number: str, title: Title) -> None:
    """Add the newspaper to the stop above when it is this address, else to a new one."""
    if stops and (stops[-1].street, stops[-1].number) == (street, number):
        stops[-1].titles.append(title)
    else:
        stops.append(Stop(street=street, number=number, titles=[title]))


def add_note(stops: list[Stop], street: str, number: str, line: list[Word]) -> None:
    if stops and (stops[-1].street, stops[-1].number) == (street, number):
        stops[-1].notes.append(" ".join(word["text"] for word in line))


def read_title(left: int, line: list[Word]) -> Title | None:
    """Read the newspaper a line prints, with its count, delivery days and name."""
    code = read_field(line, left, NEWSPAPER_OFFSET, COPIES_MARK_OFFSET)
    if not code:
        return None
    copies = read_field(line, left, COPIES_MARK_OFFSET, NAME_OFFSET).removeprefix("LV")
    printed = COUNT.search(copies)
    digits = "" if printed is None else printed.group(1)
    days = copies if printed is None else copies[printed.end() :]
    return Title(
        code=code,
        count=int(read_zero(digits)) if digits else None,
        days=days.strip(),
        name=read_field(line, left, NAME_OFFSET),
    )


def read_field(line: list[Word], left: int, start: int, end: float = float("inf")) -> str:
    """Return the words printed from `start` up to `end`, measured from the column's left edge."""
    return " ".join(
        word["text"]
        for word in line
        if start - POSITION_TOLERANCE <= word["x0"] - left < end - POSITION_TOLERANCE
    )
