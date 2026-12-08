from typing import Literal

from pydantic import BaseModel, Field


class AdminUser(BaseModel):
    role: Literal["admin"] = "admin"


class DriverUser(BaseModel):
    role: Literal["driver"] = "driver"
    driver_id: int = Field(exclude=True)
    driver_code: str


CurrentUser = AdminUser | DriverUser
