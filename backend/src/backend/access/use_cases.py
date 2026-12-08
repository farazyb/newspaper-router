import secrets
from datetime import datetime

from backend.access.models import (
    SESSION_LIFETIME,
    AdminSession,
    CurrentUser,
    WrongPasswords,
    hash_password,
    is_password_correct,
)
from backend.access.ports import AdminRepository
from backend.hashing import hash_secret


class LoginLimitReachedError(Exception):
    """Too many wrong passwords within the window."""


class NoAdminPasswordError(Exception):
    """No admin password has been set yet."""


class WrongPasswordError(Exception):
    """The password does not match the stored hash."""


class NoSessionError(Exception):
    """The session id is unknown or the session has expired."""


def log_in(
    password: str,
    admin_repository: AdminRepository,
    wrong_passwords: WrongPasswords,
    now: datetime,
) -> str:
    """Check the admin password, start an admin session and return its id for the cookie."""
    if wrong_passwords.is_limit_reached(now):
        raise LoginLimitReachedError
    password_hash = admin_repository.read_password_hash()
    if password_hash is None:
        raise NoAdminPasswordError
    if not is_password_correct(password, password_hash):
        wrong_passwords.add(now)
        raise WrongPasswordError
    session_id = secrets.token_urlsafe(32)
    admin_repository.save_session(
        AdminSession(session_hash=hash_secret(session_id), created=now, last_seen=now)
    )
    return session_id


def find_current_user(
    session_id: str, admin_repository: AdminRepository, now: datetime
) -> CurrentUser:
    """Return the caller of a valid session and mark it as used; raise NoSessionError otherwise."""
    session = admin_repository.read_session(hash_secret(session_id))
    if session is None or now - session.last_seen >= SESSION_LIFETIME:
        raise NoSessionError
    admin_repository.save_session(session.model_copy(update={"last_seen": now}))
    return CurrentUser(role="admin")


def log_out(session_id: str, admin_repository: AdminRepository) -> None:
    """End the admin session with this id."""
    admin_repository.delete_session(hash_secret(session_id))


def set_admin_password(password: str, admin_repository: AdminRepository) -> None:
    """Store a new admin password, which ends every admin session."""
    admin_repository.replace_password_hash(hash_password(password))
