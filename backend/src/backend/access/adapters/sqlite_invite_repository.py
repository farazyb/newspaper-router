from pathlib import Path

from backend.access.domain.device import Device
from backend.access.domain.join_invite import JoinInvite
from backend.database import transaction


class SqliteInviteRepository:
    """Invite repository on the `invites`, `drivers` and `devices` tables of a SQLite file."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def read_invite(self, code_hash: str) -> JoinInvite | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "SELECT invites.driver_id, invites.expires, invites.used AS is_used,"
                " drivers.revoked AS is_driver_revoked"
                " FROM invites JOIN drivers ON drivers.id = invites.driver_id"
                " WHERE invites.code_hash = ?",
                (code_hash,),
            ).fetchone()
        return None if row is None else JoinInvite.model_validate(dict(row))

    def use_invite(self, code_hash: str, device: Device) -> bool:
        with transaction(self.database_path) as connection:
            used = connection.execute(
                "UPDATE invites SET used = 1 WHERE code_hash = ? AND used = 0", (code_hash,)
            ).rowcount
            if used == 0:
                return False
            connection.execute(
                "INSERT INTO devices (session_hash, driver_id, created, last_seen, user_agent)"
                " VALUES (:session_hash, :driver_id, :created, :last_seen, :user_agent)",
                device.model_dump(mode="json"),
            )
        return True
