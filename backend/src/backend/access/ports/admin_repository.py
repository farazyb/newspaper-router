from typing import Protocol

from backend.access.domain.admin_session import AdminSession


class AdminRepository(Protocol):
    """Keeps the admin password hash and the admin sessions."""

    def read_password_hash(self) -> str | None:
        """Return the stored password hash, or None when no password is set."""
        ...

    def replace_password_hash(self, password_hash: str) -> None:
        """Store a new password hash and end every admin session."""
        ...

    def read_session(self, session_hash: str) -> AdminSession | None:
        """Return the session with this hash, or None when there is none."""
        ...

    def save_session(self, session: AdminSession) -> None:
        """Add the session, or replace the one with the same hash."""
        ...

    def delete_session(self, session_hash: str) -> None:
        """End the session with this hash."""
        ...
