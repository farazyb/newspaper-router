from datetime import datetime, timedelta

from pydantic import BaseModel

DEVICE_SESSION_LIFETIME = timedelta(days=400)


class Device(BaseModel):
    session_hash: str
    driver_id: int
    driver_code: str
    created: datetime
    last_seen: datetime
    user_agent: str
