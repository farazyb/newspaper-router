from datetime import datetime

from pydantic import BaseModel


class JoinInvite(BaseModel):
    driver_id: int
    expires: datetime
    is_used: bool
    is_driver_revoked: bool
