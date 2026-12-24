import re
import string

from pydantic import BaseModel

SEPARATORS = re.compile(r"[\s-]")


class HouseNumber(BaseModel):
    """A house number with its addition: BAG house letter and addition as one upper-case text."""

    number: int
    addition: str


def read_addition(text: str) -> str:
    """Return `text` with spaces and dashes dropped, in upper case."""
    return SEPARATORS.sub("", text).upper()


def read_house_number(text: str) -> HouseNumber:
    """Split a printed house number such as `5 11` or `123 A`: leading digits, then the rest."""
    rest = text.lstrip(string.digits)
    return HouseNumber(number=int(text[: len(text) - len(rest)]), addition=read_addition(rest))
