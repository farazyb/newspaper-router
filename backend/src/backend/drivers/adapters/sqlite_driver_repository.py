from pathlib import Path

from backend.database import transaction
from backend.drivers.domain.driver import Driver
from backend.drivers.domain.invite import Invite


class SqliteDriverRepository:
    """Driver repository in a SQLite file migrated by Alembic."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def create_driver(self, name: str, invite: Invite) -> Driver:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "INSERT INTO drivers (code, name)"
                " SELECT printf('D%03d', COALESCE(MAX(id), 0) + 1), ? FROM drivers"
                " RETURNING id, code, name",
                (name,),
            ).fetchone()
            connection.execute(
                "INSERT INTO invites (code_hash, driver_id, expires) VALUES (?, ?, ?)",
                (invite.code_hash, row["id"], invite.expires.isoformat()),
            )
        return Driver(code=row["code"], name=row["name"])

    def replace_invite(self, driver_code: str, invite: Invite) -> Driver | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "SELECT id, code, name FROM drivers WHERE code = ?", (driver_code,)
            ).fetchone()
            if row is None:
                return None
            connection.execute("DELETE FROM invites WHERE driver_id = ? AND used = 0", (row["id"],))
            connection.execute(
                "INSERT INTO invites (code_hash, driver_id, expires) VALUES (?, ?, ?)",
                (invite.code_hash, row["id"], invite.expires.isoformat()),
            )
        return Driver(code=row["code"], name=row["name"])

    def list_drivers(self) -> list[Driver]:
        with transaction(self.database_path) as connection:
            rows = connection.execute("SELECT code, name FROM drivers ORDER BY id").fetchall()
        return [Driver.model_validate(dict(row)) for row in rows]
