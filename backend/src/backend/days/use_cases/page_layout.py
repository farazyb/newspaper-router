from collections.abc import Iterator
from typing import Any

from pdfplumber.page import Page

COLUMN_LEFTS = (14, 289, 564)
POSITION_TOLERANCE = 3
FULL_WIDTH_RULE = 800
UNDERLINE_MIN_WIDTH = 100
UNDERLINE_BELOW_RANGE = (-2, 6)

Word = dict[str, Any]


def read_words(page: Page) -> list[Word]:
    """Split words at gaps over 2 points: a count and the days next to it are 2.4 apart."""
    return page.extract_words(x_tolerance=2, extra_attrs=["fontname"])


def rules(page: Page) -> list[Word]:
    thin_rects = [rect for rect in page.rects if rect["height"] < 2]
    return [*page.lines, *thin_rects]


def read_columns_bounds(page: Page) -> tuple[float, float]:
    """Return the tops of the two full-width rules the page's columns are printed between.

    The footer rule is the lowest one and the rule above the columns the one before it.
    Raise ValueError when the page has fewer than two.
    """
    tops = sorted(
        {rule["top"] for rule in rules(page) if rule["x1"] - rule["x0"] >= FULL_WIDTH_RULE}
    )
    upper, footer = tops[-2:]
    return upper, footer


def read_column_lines(page: Page) -> Iterator[tuple[int, list[Word]]]:
    """Yield each column's left edge and line, column by column, each column top to bottom.

    Words above or below the columns, such as the tables and the page footer, are left out.
    """
    upper, footer = read_columns_bounds(page)
    words = [word for word in read_words(page) if upper < word["top"] < footer]
    right_edges = [*COLUMN_LEFTS[1:], page.width + POSITION_TOLERANCE]
    for left, right in zip(COLUMN_LEFTS, right_edges, strict=True):
        in_column = [
            word
            for word in words
            if left - POSITION_TOLERANCE <= word["x0"] < right - POSITION_TOLERANCE
        ]
        for line in group_lines(in_column):
            yield left, line


def group_lines(words: list[Word]) -> Iterator[list[Word]]:
    """Group words whose tops are close into lines, each read left to right."""
    line: list[Word] = []
    for word in sorted(words, key=lambda member: (member["top"], member["x0"])):
        if line and word["top"] - line[0]["top"] > POSITION_TOLERANCE:
            yield sorted(line, key=lambda member: member["x0"])
            line = []
        line.append(word)
    if line:
        yield sorted(line, key=lambda member: member["x0"])


def is_bold(word: Word) -> bool:
    return "bold" in word["fontname"].lower()


def is_underlined(word: Word, page: Page) -> bool:
    return any(has_rule_below(word, rule) for rule in rules(page))


def has_rule_below(word: Word, rule: Word) -> bool:
    low, high = UNDERLINE_BELOW_RANGE
    covers = rule["x0"] <= word["x0"] + 1 and rule["x1"] >= word["x0"]
    return (
        rule["x1"] - rule["x0"] >= UNDERLINE_MIN_WIDTH
        and covers
        and low <= rule["top"] - word["bottom"] <= high
    )
