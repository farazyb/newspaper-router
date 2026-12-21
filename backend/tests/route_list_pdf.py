from dataclasses import dataclass
from io import BytesIO

from reportlab.pdfgen.canvas import Canvas

PAGE_WIDTH, PAGE_HEIGHT = 842, 595
COLUMN_STARTS = (14, 289, 564)
COLUMN_WIDTH = 264
ROW_HEIGHT = 13


@dataclass
class Street:
    name: str


@dataclass
class Line:
    number: str
    title: str


@dataclass
class Note:
    text: str


Item = Street | Line | Note
Page = list[list[Item]]


def draw_header(canvas: Canvas, code: str, name: str, date_text: str) -> None:
    canvas.setFont("Helvetica", 11)
    canvas.drawString(17, PAGE_HEIGHT - 28, code)
    canvas.drawString(17, PAGE_HEIGHT - 48, name)
    canvas.setFont("Helvetica", 10)
    canvas.drawString(17, PAGE_HEIGHT - 70, f"WIJKLIJST zaterdag {date_text}")


def draw_item(canvas: Canvas, item: Item, x: int, top: int) -> None:
    baseline = PAGE_HEIGHT - top - 9
    match item:
        case Street(name):
            canvas.setFont("Helvetica-Bold", 9)
            canvas.drawString(x + 3, baseline, name)
            canvas.line(x, baseline - 2, x + COLUMN_WIDTH, baseline - 2)
        case Line(number, title):
            canvas.setFont("Helvetica-Bold", 9)
            canvas.drawString(x, baseline, number)
            canvas.setFont("Helvetica", 9)
            canvas.drawString(x + 62, baseline, title)
            canvas.drawString(x + 136, baseline, "ZA")
        case Note(text):
            canvas.setFont("Helvetica", 9)
            canvas.drawString(x + 14, baseline, text)


def build_route_list_pdf(
    pages: list[Page],
    code: str = "1315 9OO",
    name: str = "Almere Poort",
    date_text: str = "23-O5-2O26",
) -> bytes:
    """Build a route list PDF: A4 landscape, three columns per page, bold street headers with a rule."""
    buffer = BytesIO()
    canvas = Canvas(buffer, pagesize=(PAGE_WIDTH, PAGE_HEIGHT))
    for page_number, columns in enumerate(pages):
        if page_number == 0:
            draw_header(canvas, code, name, date_text)
        for x, items in zip(COLUMN_STARTS, columns, strict=False):
            for row, item in enumerate(items):
                draw_item(canvas, item, x, 110 + row * ROW_HEIGHT)
        canvas.showPage()
    canvas.save()
    return buffer.getvalue()
