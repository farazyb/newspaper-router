from datetime import datetime

from pydantic import BaseModel


class Device(BaseModel):
    session_hash: str
    driver_id: int
    created: datetime
    last_seen: datetime
    user_agent: str
