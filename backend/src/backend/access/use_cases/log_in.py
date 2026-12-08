import secrets
from datetime import datetime

from backend.access.domain.admin_session import AdminSession
from backend.access.domain.password import is_password_correct
from backend.access.domain.wrong_passwords import WrongPasswords
from backend.access.ports.admin_repository import AdminRepository
from backend.hashing import hash_secret


class LoginLimitReachedError(Exception):
    """Too many wrong passwords within the window."""


class NoAdminPasswordError(Exception):
    """No admin password has been set yet."""


class WrongPasswordError(Exception):
    """The password does not match the stored hash."""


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
