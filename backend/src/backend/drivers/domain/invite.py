from datetime import datetime, timedelta

from pydantic import BaseModel

INVITE_LIFETIME = timedelta(days=7)


class Invite(BaseModel):
    code_hash: str
    expires: datetime
