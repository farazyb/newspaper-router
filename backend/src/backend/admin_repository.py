from datetime import datetime
from pathlib import Path
from typing import Annotated, Protocol

from fastapi import Depends, Request
from pydantic import BaseModel

from backend.database import database_path_from_env, migrate, transaction


class AdminSession(BaseModel):
    session_hash: str
    created: datetime
    last_seen: datetime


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


class SqliteAdminRepository:
    """Admin repository in a SQLite file migrated by Alembic."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def read_password_hash(self) -> str | None:
        with transaction(self.database_path) as connection:
            row = connection.execute("SELECT password_hash FROM admin").fetchone()
        return None if row is None else row["password_hash"]

    def replace_password_hash(self, password_hash: str) -> None:
        with transaction(self.database_path) as connection:
            connection.execute(
                "INSERT OR REPLACE INTO admin (id, password_hash) VALUES (1, ?)",
                (password_hash,),
            )
            connection.execute("DELETE FROM admin_sessions")

    def read_session(self, session_hash: str) -> AdminSession | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "SELECT session_hash, created, last_seen FROM admin_sessions"
                " WHERE session_hash = ?",
                (session_hash,),
            ).fetchone()
        return None if row is None else AdminSession.model_validate(dict(row))

    def save_session(self, session: AdminSession) -> None:
        with transaction(self.database_path) as connection:
            connection.execute(
                "INSERT OR REPLACE INTO admin_sessions (session_hash, created, last_seen)"
                " VALUES (:session_hash, :created, :last_seen)",
                session.model_dump(mode="json"),
            )

    def delete_session(self, session_hash: str) -> None:
        with transaction(self.database_path) as connection:
            connection.execute("DELETE FROM admin_sessions WHERE session_hash = ?", (session_hash,))


def open_admin_repository() -> SqliteAdminRepository:
    """Open the admin repository in the database file named by the environment."""
    database_path = database_path_from_env()
    migrate(database_path)
    return SqliteAdminRepository(database_path)


def get_admin_repository(request: Request) -> AdminRepository:
    return request.app.state.admin_repository


AdminRepositoryDependency = Annotated[AdminRepository, Depends(get_admin_repository)]
