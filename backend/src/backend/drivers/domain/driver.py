from pydantic import BaseModel


class Driver(BaseModel):
    code: str
    name: str
