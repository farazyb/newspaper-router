import re
from collections.abc import Iterator
from datetime import date
from io import BytesIO
from typing import Any

import pdfplumber
from pdfplumber.page import Page
from pdfplumber.utils.exceptions import PdfminerException

from backend.days.domain.not_a_route_list_error import NotARouteListError
from backend.days.domain.route_list import RouteList
from backend.days.domain.stop import Stop
from backend.days.domain.title import Title

HEADER_WIDTH = 210
HEADER_HEIGHT = 75
COLUMN_COUNT = 3
SAME_LINE_TOLERANCE = 3
RULE_MIN_WIDTH = 100
RULE_BELOW_RANGE = (-2, 6)

DISTRICT_CODE = re.compile(r"^([\dO]{4} [\dO]{3})\b")
DELIVERY_DATE = re.compile(r"WIJKLIJST\s+\S+\s+([\dO]{2})-([\dO]{2})-([\dO]{4})")
TITLE_WORD = re.compile(r"^[A-Za-z]+$")

Word = dict[str, Any]


def read_zero(text: str) -> str:
    return text.replace("O", "0")


def read_number_word(text: str) -> str:
    """Read the letter O as a zero in a word that starts with a digit; leave letters alone."""
    return read_zero(text) if text[:1].isdigit() else text


def parse_route_list(pdf: bytes) -> RouteList:
    """Read a route list PDF in the basic layout.

    Raise NotARouteListError when the file is not a PDF, its first page lacks the header or
    no stop can be read.
    """
    try:
        with pdfplumber.open(BytesIO(pdf)) as document:
            if not document.pages:
                raise NotARouteListError
            district_code, district_name, delivery_date = read_header(document.pages[0])
            stops = read_stops(document.pages)
    except (PdfminerException, ValueError, TypeError, IndexError):
        raise NotARouteListError from None
    if not stops:
        raise NotARouteListError
    return RouteList(
        district_code=district_code,
        district_name=district_name,
        delivery_date=delivery_date,
        stops=stops,
    )


def read_header(page: Page) -> tuple[str, str, date]:
    text = page.crop((0, 0, HEADER_WIDTH, HEADER_HEIGHT)).extract_text() or ""
    lines = text.splitlines()
    date_match = DELIVERY_DATE.search(text)
    for index, line in enumerate(lines[:-1]):
        code_match = DISTRICT_CODE.match(line)
        if code_match is not None and date_match is not None:
            day, month, year = (int(read_zero(part)) for part in date_match.groups())
            return read_zero(code_match.group(1)), lines[index + 1], date(year, month, day)
    raise NotARouteListError


def read_stops(pages: list[Page]) -> list[Stop]:
    stops: list[Stop] = []
    street = ""
    for page in pages:
        for line in read_lines(page):
            if is_street_header(line, page):
                street = read_street(line)
            else:
                stop = read_stop(street, line)
                if stop is not None:
                    add_stop(stops, stop)
    return stops


def add_stop(stops: list[Stop], stop: Stop) -> None:
    previous = stops[-1] if stops else None
    if previous is not None and (previous.street, previous.number) == (stop.street, stop.number):
        previous.titles.extend(stop.titles)
    else:
        stops.append(stop)


def read_lines(page: Page) -> Iterator[list[Word]]:
    """Yield the page's lines column by column, each column top to bottom."""
    words = page.extract_words(extra_attrs=["fontname"])
    column_width = page.width / COLUMN_COUNT
    for column in range(COLUMN_COUNT):
        in_column = [w for w in words if int(w["x0"] // column_width) == column]
        in_column.sort(key=lambda word: (word["top"], word["x0"]))
        yield from group_lines(in_column)


def group_lines(words: list[Word]) -> Iterator[list[Word]]:
    line: list[Word] = []
    for word in words:
        if line and word["top"] - line[0]["top"] > SAME_LINE_TOLERANCE:
            yield sorted(line, key=lambda member: member["x0"])
            line = []
        line.append(word)
    if line:
        yield sorted(line, key=lambda member: member["x0"])


def is_bold(word: Word) -> bool:
    return "bold" in word["fontname"].lower()


def is_street_header(line: list[Word], page: Page) -> bool:
    if not all(is_bold(word) for word in line):
        return False
    return any(has_rule_below(line[0], rule) for rule in rules(page))


def read_street(line: list[Word]) -> str:
    """Return the street a header names, without the city printed after its comma."""
    return " ".join(word["text"] for word in line).split(",")[0]


def rules(page: Page) -> list[Word]:
    thin_rects = [rect for rect in page.rects if rect["height"] < 2]
    return [*page.lines, *thin_rects]


def has_rule_below(word: Word, rule: Word) -> bool:
    low, high = RULE_BELOW_RANGE
    covers = rule["x0"] <= word["x0"] + 1 and rule["x1"] >= word["x0"]
    return (
        rule["x1"] - rule["x0"] >= RULE_MIN_WIDTH
        and covers
        and low <= rule["top"] - word["bottom"] <= high
    )


def read_stop(street: str, line: list[Word]) -> Stop | None:
    """Read a stop: the leading bold words are the house number, the first plain word the title."""
    number_end = next((i for i, word in enumerate(line) if not is_bold(word)), len(line))
    number_words = [read_number_word(word["text"]) for word in line[:number_end]]
    title = next((w["text"] for w in line[number_end:] if TITLE_WORD.match(w["text"])), None)
    if not number_words or not number_words[0][:1].isdigit() or title is None:
        return None
    return Stop(street=street, number=" ".join(number_words), titles=[Title(code=title)])
