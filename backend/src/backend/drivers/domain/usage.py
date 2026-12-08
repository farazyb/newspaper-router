from datetime import datetime

from pydantic import BaseModel


class Usage(BaseModel):
    """What a driver used; days, tokens and cost stay 0 until delivery days exist."""

    last_active: datetime | None
    days: int = 0
    tokens: int = 0
    cost: float = 0
