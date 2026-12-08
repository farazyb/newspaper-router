from datetime import datetime

from backend.access.domain.current_user import CurrentUser
from backend.access.domain.device import DEVICE_SESSION_LIFETIME
from backend.access.ports.device_repository import DeviceRepository
from backend.access.use_cases.find_admin import NoSessionError
from backend.hashing import hash_secret


def find_driver(session_id: str, device_repository: DeviceRepository, now: datetime) -> CurrentUser:
    """Return the driver of a valid device session and mark it used; else raise NoSessionError."""
    session_hash = hash_secret(session_id)
    device = device_repository.read_device(session_hash)
    if device is None or now - device.last_seen >= DEVICE_SESSION_LIFETIME:
        raise NoSessionError
    device_repository.update_last_seen(session_hash, now)
    return CurrentUser(role="driver", driver_id=device.driver_id, driver_code=device.driver_code)
