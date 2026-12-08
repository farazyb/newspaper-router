from datetime import datetime

from pydantic import BaseModel


class Usage(BaseModel):
    """What a driver used: when they were last active, days processed, tokens and cost."""

    last_active: datetime | None
    days: int = 0
    tokens: int = 0
    cost: float = 0
