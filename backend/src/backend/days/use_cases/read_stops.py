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
from backend.days.use_cases.read_zero import read_number_word

NOTE_OFFSET = 14
NEWSPAPER_OFFSET = 48
COPIES_MARK_OFFSET = 90
COUNT_OFFSET = 112
DAYS_OFFSET = 136
NAME_OFFSET = 179

COUNT_WORD = re.compile(r"(\d+)st\.")


def read_stops(pages: list[Page]) -> list[Stop]:
    """Read the stops in the columns of every page, in printed order.

    A line without a house number, or a note, belongs to the stop above it on the same
    street, also in the next column or page; with no such stop it is left out.
    """
    stops: list[Stop] = []
    street = ""
    for page in pages:
        for left, line in read_column_lines(page):
            if is_street_header(line, page):
                street = read_street(line)
            elif is_bold(line[0]):
                add_numbered_line(stops, street, left, line)
            elif stops and stops[-1].street == street:
                add_to_stop(stops[-1], left, line)
    return stops


def is_street_header(line: list[Word], page: Page) -> bool:
    return all(is_bold(word) for word in line) and is_underlined(line[0], page)


def read_street(line: list[Word]) -> str:
    """Return the street a header names, without the city printed after its comma."""
    return " ".join(word["text"] for word in line).split(",")[0]


def add_numbered_line(stops: list[Stop], street: str, left: int, line: list[Word]) -> None:
    """Add the line's newspaper to the stop above when its number is the same, else to a new one.

    The leading bold words are the house number.
    """
    number_end = next((i for i, word in enumerate(line) if not is_bold(word)), len(line))
    number = " ".join(read_number_word(word["text"]) for word in line[:number_end])
    title = read_title(left, line)
    if not number[:1].isdigit() or title is None:
        return
    previous = stops[-1] if stops else None
    if previous is not None and (previous.street, previous.number) == (street, number):
        previous.titles.append(title)
    else:
        stops.append(Stop(street=street, number=number, titles=[title]))


def add_to_stop(stop: Stop, left: int, line: list[Word]) -> None:
    """Add a note, or the newspaper of a line without a house number, to the stop."""
    offset = line[0]["x0"] - left
    if abs(offset - NOTE_OFFSET) <= POSITION_TOLERANCE:
        stop.notes.append(" ".join(word["text"] for word in line))
    elif abs(offset - NEWSPAPER_OFFSET) <= POSITION_TOLERANCE:
        title = read_title(left, line)
        if title is not None:
            stop.titles.append(title)


def read_title(left: int, line: list[Word]) -> Title | None:
    """Read the newspaper a line prints, with its count, delivery days and name."""
    code = read_field(line, left, NEWSPAPER_OFFSET, COPIES_MARK_OFFSET)
    if not code:
        return None
    count = COUNT_WORD.match(read_number_word(read_field(line, left, COUNT_OFFSET, DAYS_OFFSET)))
    return Title(
        code=code,
        count=None if count is None else int(count.group(1)),
        days=read_field(line, left, DAYS_OFFSET, NAME_OFFSET),
        name=read_field(line, left, NAME_OFFSET),
    )


def read_field(line: list[Word], left: int, start: int, end: float = float("inf")) -> str:
    """Return the words printed from `start` up to `end`, measured from the column's left edge."""
    return " ".join(
        word["text"]
        for word in line
        if start - POSITION_TOLERANCE <= word["x0"] - left < end - POSITION_TOLERANCE
    )
