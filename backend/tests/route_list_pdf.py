from collections.abc import Sequence
from dataclasses import dataclass
from io import BytesIO

from reportlab.pdfgen.canvas import Canvas

PAGE_WIDTH, PAGE_HEIGHT = 842, 595
COLUMN_STARTS = (14, 289, 564)
COLUMN_WIDTH = 264
FULL_WIDTH_END = 828
ROW_HEIGHT = 12.75
FOOTER_RULE_TOP = 569.8
LATER_UPPER_RULE_TOP = 34
MUTATION_ROW_HEIGHT = 14
FONT_SIZE = 9
MUTATION_FONT_SIZE = 10


@dataclass
class Street:
    name: str


@dataclass
class Line:
    number: str
    title: str
    days: str = ""
    name: str = ""
    count: int | str | None = None
    name_rise: float = 0
    count_offset: float = 112
    copies_mark: str = "LV"


@dataclass
class Continuation:
    title: str
    days: str = ""
    name: str = ""
    count: int | None = None


@dataclass
class Note:
    text: str


@dataclass
class EndOfList:
    pass


@dataclass
class Mutation:
    address: str
    code: str = "AF"
    title: str = "TEL"
    name: str = "Smit"


Item = Street | Line | Continuation | Note | EndOfList
Page = list[list[Item]]


def draw_text(
    canvas: Canvas, x: float, top: float, text: str, font: str = "Courier", size: int = FONT_SIZE
) -> None:
    """Draw `text` so that pdfplumber reads it at `x`, `top`."""
    canvas.setFont(font, size)
    canvas.drawString(x, PAGE_HEIGHT - top - size * 0.843, text)


def draw_rule(canvas: Canvas, x0: float, x1: float, top: float) -> None:
    canvas.line(x0, PAGE_HEIGHT - top, x1, PAGE_HEIGHT - top)


def draw_header(canvas: Canvas, code: str, name: str, date_text: str) -> None:
    canvas.setFont("Helvetica", 11)
    canvas.drawString(17, PAGE_HEIGHT - 28, code)
    canvas.drawString(17, PAGE_HEIGHT - 48, name)
    canvas.setFont("Helvetica", 10)
    canvas.drawString(17, PAGE_HEIGHT - 70, f"WIJKLIJST zaterdag {date_text}")


def draw_totals(canvas: Canvas) -> None:
    draw_text(canvas, 218, 17.5, "Titel")
    draw_text(canvas, 303, 46, "Totaal oplage")
    draw_text(canvas, 337, 60, "TEL")
    draw_rule(canvas, 215, FULL_WIDTH_END, 141.7)


def draw_mutations(canvas: Canvas, mutations: Sequence[Mutation], address_heading: str) -> float:
    """Draw the mutation table and return the top of the full-width rule that closes it."""
    for x, heading in zip(
        (17, 162, 215, 281, 313, 363, 646),
        ("Mutatie", "Datum", "Titel", "Aant", "Abovorm", address_heading, "Naam"),
        strict=True,
    ):
        draw_text(canvas, x, 151.1, heading, size=MUTATION_FONT_SIZE)
    upper = 164.6
    for mutation in mutations:
        cells = (mutation.code, "23-O5-2O26", mutation.title, "1", "ZA")
        for x, cell in zip((17, 147, 236, 290, 328), cells, strict=True):
            draw_text(canvas, x, upper - 0.2, cell, size=MUTATION_FONT_SIZE)
        draw_text(canvas, 363, upper - 0.2, mutation.address, size=MUTATION_FONT_SIZE)
        draw_text(canvas, 646, upper - 0.2, mutation.name, size=MUTATION_FONT_SIZE)
        upper += MUTATION_ROW_HEIGHT
        draw_rule(canvas, 14, FULL_WIDTH_END, upper - 3)
    draw_rule(canvas, 14, FULL_WIDTH_END, upper)
    return upper


def draw_newspaper(
    canvas: Canvas,
    item: Line | Continuation,
    x: int,
    top: float,
    count_offset: float = 112,
    copies_mark: str = "LV",
) -> None:
    draw_text(canvas, x + 48, top, item.title)
    if item.count is not None:
        draw_text(canvas, x + 90, top, copies_mark)
        draw_text(canvas, x + count_offset, top, f"{item.count}st.")
    if item.days:
        draw_text(canvas, x + 136, top, item.days)


def draw_item(canvas: Canvas, item: Item, x: int, top: float) -> None:
    match item:
        case Street(name):
            draw_text(canvas, x + 3, top, name, "Courier-Bold")
            draw_rule(canvas, x, x + COLUMN_WIDTH, top + 10.2)
        case Line():
            draw_text(canvas, x, top, item.number, "Courier-Bold")
            draw_newspaper(canvas, item, x, top, item.count_offset, item.copies_mark)
            if item.name:
                draw_text(canvas, x + 179, top - item.name_rise, item.name)
        case Continuation():
            draw_newspaper(canvas, item, x, top)
            if item.name:
                draw_text(canvas, x + 179, top, item.name)
        case Note(text):
            draw_text(canvas, x + 14, top, text)
        case EndOfList():
            draw_text(canvas, x + 96, top, "EINDE WIJKLIJST")


def draw_page_frame(canvas: Canvas, date_text: str, code: str) -> None:
    draw_text(canvas, 17, 17.9, f"WIJKLIJST : zaterdag {date_text}")
    draw_text(canvas, 303, 17.9, f"Bezorger {code}")
    draw_rule(canvas, 14, FULL_WIDTH_END, LATER_UPPER_RULE_TOP)


def build_route_list_pdf(
    pages: list[Page],
    code: str = "1315 9OO",
    name: str = "Almere Poort",
    date_text: str = "23-O5-2O26",
    mutations: Sequence[Mutation] = (),
    address_heading: str = "Adres",
) -> bytes:
    """Build a route list PDF at the positions of the supplier's sheet.

    A4 landscape, three columns between two full-width rules, bold street headers underlined.
    The first page carries the totals and mutation tables; 30 items fill its column to the
    last row when there are no mutations.
    """
    buffer = BytesIO()
    canvas = Canvas(buffer, pagesize=(PAGE_WIDTH, PAGE_HEIGHT))
    for page_number, columns in enumerate(pages):
        if page_number == 0:
            draw_header(canvas, code, name, date_text)
            draw_totals(canvas)
            bottom = draw_mutations(canvas, mutations, address_heading)
            first_top = bottom + (187.05 - 164.6)
        else:
            draw_page_frame(canvas, date_text, code)
            first_top = 46.8
        for x, items in zip(COLUMN_STARTS, columns, strict=False):
            for row, item in enumerate(items):
                draw_item(canvas, item, x, first_top + row * ROW_HEIGHT)
        draw_rule(canvas, 14, FULL_WIDTH_END, FOOTER_RULE_TOP)
        draw_text(canvas, 28, 574.1, "Gedrukt op 22-O5-2O26")
        canvas.showPage()
    canvas.save()
    return buffer.getvalue()
