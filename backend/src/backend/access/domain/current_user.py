from typing import Literal

from pydantic import BaseModel


class CurrentUser(BaseModel):
    role: Literal["admin"]
