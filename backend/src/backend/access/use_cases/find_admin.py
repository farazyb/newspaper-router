from datetime import datetime

from backend.access.domain.admin_session import SESSION_LIFETIME
from backend.access.domain.current_user import CurrentUser
from backend.access.ports.admin_repository import AdminRepository
from backend.hashing import hash_secret


class NoSessionError(Exception):
    """The session id is unknown or the session has expired."""


def find_admin(session_id: str, admin_repository: AdminRepository, now: datetime) -> CurrentUser:
    """Return the admin of a valid admin session and mark it used; else raise NoSessionError."""
    session = admin_repository.read_session(hash_secret(session_id))
    if session is None or now - session.last_seen >= SESSION_LIFETIME:
        raise NoSessionError
    admin_repository.save_session(session.model_copy(update={"last_seen": now}))
    return CurrentUser(role="admin")
