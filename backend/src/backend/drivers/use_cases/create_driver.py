import secrets
from datetime import datetime

from pydantic import BaseModel

from backend.drivers.domain.driver import Driver
from backend.drivers.domain.invite import INVITE_LIFETIME, Invite
from backend.drivers.ports.driver_repository import DriverRepository
from backend.hashing import hash_secret


class InvitedDriver(BaseModel):
    driver: Driver
    invite_code: str


def create_driver(name: str, driver_repository: DriverRepository, now: datetime) -> InvitedDriver:
    """Add a driver with a new invite; only the invite code's hash is stored."""
    invite_code = secrets.token_urlsafe(16)
    driver = driver_repository.create_driver(
        name, Invite(code_hash=hash_secret(invite_code), expires=now + INVITE_LIFETIME)
    )
    return InvitedDriver(driver=driver, invite_code=invite_code)
