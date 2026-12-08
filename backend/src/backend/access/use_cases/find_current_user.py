from datetime import datetime

from backend.access.domain.admin_session import SESSION_LIFETIME
from backend.access.domain.current_user import AdminUser, CurrentUser
from backend.access.domain.device_session import DEVICE_SESSION_LIFETIME
from backend.access.ports.admin_repository import AdminRepository
from backend.access.ports.device_repository import DeviceRepository
from backend.hashing import hash_secret


class NoSessionError(Exception):
    """No valid admin session or device session came with the request."""


def find_current_user(
    admin_session_id: str | None,
    device_session_id: str | None,
    admin_repository: AdminRepository,
    device_repository: DeviceRepository,
    now: datetime,
) -> CurrentUser:
    """Return the caller and mark their session used; else raise NoSessionError.

    A valid admin session wins over a device session in the same browser.
    """
    if admin_session_id is not None:
        admin_session = admin_repository.read_session(hash_secret(admin_session_id))
        if admin_session is not None and now - admin_session.last_seen < SESSION_LIFETIME:
            admin_repository.save_session(admin_session.model_copy(update={"last_seen": now}))
            return AdminUser()
    if device_session_id is not None:
        session_hash = hash_secret(device_session_id)
        device_session = device_repository.read_device_session(session_hash)
        if (
            device_session is not None
            and not device_session.is_driver_revoked
            and now - device_session.last_seen < DEVICE_SESSION_LIFETIME
        ):
            device_repository.update_last_seen(session_hash, now)
            return device_session.driver
    raise NoSessionError
