from typing import Literal

from pydantic import BaseModel, Field


class CurrentUser(BaseModel):
    role: Literal["admin", "driver"]
    driver_id: int | None = Field(default=None, exclude=True)
    driver_code: str | None = None
