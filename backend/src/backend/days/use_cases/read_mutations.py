from pdfplumber.page import Page

from backend.days.domain.mutation import Mutation
from backend.days.use_cases.page_layout import (
    POSITION_TOLERANCE,
    Word,
    group_lines,
    read_columns_bounds,
    read_words,
)
from backend.days.use_cases.read_zero import read_number_word

TABLE_FIRST_HEADING = "Mutatie"
ADDRESS_HEADING = "Adres"
CELL_GAP = 10
CELL_SEPARATOR = " · "


def read_mutations(first_page: Page) -> list[Mutation]:
    """Read the mutation table of the first page, one mutation per row, in printed order.

    The table runs from its row of headings down to the columns; without headings there is none.
    """
    upper, _ = read_columns_bounds(first_page)
    lines = list(group_lines([word for word in read_words(first_page) if word["top"] < upper]))
    headings = next((line for line in lines if line[0]["text"] == TABLE_FIRST_HEADING), None)
    if headings is None:
        return []
    address_left = next(
        (word["x0"] for word in headings if word["text"] == ADDRESS_HEADING), float("inf")
    )
    return [
        read_mutation(line, address_left)
        for line in lines
        if line[0]["top"] > headings[0]["top"] + POSITION_TOLERANCE
    ]


def read_mutation(line: list[Word], address_left: float) -> Mutation:
    cells = read_cells(line)
    texts = [" ".join(read_number_word(word["text"]) for word in cell) for cell in cells]
    address = next(
        (
            text
            for cell, text in zip(cells, texts, strict=True)
            if abs(cell[0]["x0"] - address_left) <= POSITION_TOLERANCE
        ),
        "",
    )
    return Mutation(code=texts[0], address=address, text=CELL_SEPARATOR.join(texts))


def read_cells(line: list[Word]) -> list[list[Word]]:
    """Split a table row where the gap between two words is wider than a space."""
    cells = [[line[0]]]
    for word in line[1:]:
        if word["x0"] - cells[-1][-1]["x1"] > CELL_GAP:
            cells.append([])
        cells[-1].append(word)
    return cells
