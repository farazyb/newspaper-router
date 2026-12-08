from datetime import datetime

from pydantic import BaseModel


class DeviceDetails(BaseModel):
    created: datetime
    last_seen: datetime
    user_agent: str
