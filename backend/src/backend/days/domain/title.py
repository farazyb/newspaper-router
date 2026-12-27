from pydantic import BaseModel


class Title(BaseModel):
    """One newspaper line of a stop: its code and what the route list prints beside it.

    `count` is None, and `days` and `name` are empty, when nothing is printed.
    """

    code: str
    count: int | None = None
    days: str = ""
    name: str = ""
