import re
from datetime import date
from io import BytesIO

import pdfplumber
from pdfplumber.page import Page
from pdfplumber.utils.exceptions import PdfminerException

from backend.days.domain.not_a_route_list_error import NotARouteListError
from backend.days.domain.route_list import RouteList
from backend.days.use_cases.read_stops import read_stops
from backend.days.use_cases.read_zero import read_zero

HEADER_WIDTH = 210
HEADER_HEIGHT = 75

DISTRICT_CODE = re.compile(r"^([\dO]{4} [\dO]{3})\b")
DELIVERY_DATE = re.compile(r"WIJKLIJST\s+\S+\s+([\dO]{2})-([\dO]{2})-([\dO]{4})")


def parse_route_list(pdf: bytes) -> RouteList:
    """Read a route list PDF in the supplier's layout.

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
