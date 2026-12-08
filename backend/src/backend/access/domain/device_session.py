from datetime import datetime, timedelta

from pydantic import BaseModel

from backend.access.domain.current_user import DriverUser

DEVICE_SESSION_LIFETIME = timedelta(days=400)


class DeviceSession(BaseModel):
    """A device session as a request finds it: its driver, when it was last used, and revocation."""

    driver: DriverUser
    last_seen: datetime
    is_driver_revoked: bool
