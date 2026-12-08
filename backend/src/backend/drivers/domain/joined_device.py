from datetime import datetime

from pydantic import BaseModel


class JoinedDevice(BaseModel):
    created: datetime
    last_seen: datetime
    user_agent: str
