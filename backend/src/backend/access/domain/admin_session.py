from datetime import datetime, timedelta

from pydantic import BaseModel

SESSION_LIFETIME = timedelta(days=30)


class AdminSession(BaseModel):
    session_hash: str
    created: datetime
    last_seen: datetime
