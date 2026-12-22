from pydantic import BaseModel


class Stop(BaseModel):
    street: str
    number: str
    titles: list[str]
