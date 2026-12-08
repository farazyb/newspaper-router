import secrets
from datetime import datetime

from backend.drivers.models import INVITE_LIFETIME, Invite, InvitedDriver
from backend.drivers.ports import DriverRepository
from backend.hashing import hash_secret


def create_driver(name: str, driver_repository: DriverRepository, now: datetime) -> InvitedDriver:
    """Add a driver with a new invite; only the invite code's hash is stored."""
    invite_code = secrets.token_urlsafe(16)
    driver = driver_repository.create_driver(
        name, Invite(code_hash=hash_secret(invite_code), expires=now + INVITE_LIFETIME)
    )
    return InvitedDriver(driver=driver, invite_code=invite_code)
