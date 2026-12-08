from pathlib import Path

from backend.access.domain.admin_session import AdminSession
from backend.database import transaction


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
