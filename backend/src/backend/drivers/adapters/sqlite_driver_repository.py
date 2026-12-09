from pathlib import Path

from backend.database import transaction
from backend.drivers.domain.driver import Driver
from backend.drivers.domain.driver_overview import DriverOverview
from backend.drivers.domain.invite import Invite
from backend.drivers.domain.joined_device import JoinedDevice
from backend.drivers.domain.usage import Usage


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
                "SELECT id, code, name FROM drivers WHERE code = ? AND revoked = 0",
                (driver_code,),
            ).fetchone()
            if row is None:
                return None
            connection.execute("DELETE FROM invites WHERE driver_id = ? AND used = 0", (row["id"],))
            connection.execute(
                "INSERT INTO invites (code_hash, driver_id, expires) VALUES (?, ?, ?)",
                (invite.code_hash, row["id"], invite.expires.isoformat()),
            )
        return Driver(code=row["code"], name=row["name"])

    def rename_driver(self, driver_code: str, name: str) -> Driver | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "UPDATE drivers SET name = ? WHERE code = ? AND revoked = 0 RETURNING code, name",
                (name, driver_code),
            ).fetchone()
        return None if row is None else Driver(code=row["code"], name=row["name"])

    def revoke_device(self, driver_code: str, device_id: int) -> bool:
        with transaction(self.database_path) as connection:
            revoked = connection.execute(
                "DELETE FROM devices WHERE id = ? AND driver_id ="
                " (SELECT id FROM drivers WHERE code = ? AND revoked = 0)",
                (device_id, driver_code),
            ).rowcount
        return revoked == 1

    def delete_driver(self, driver_code: str) -> bool:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "UPDATE drivers SET revoked = 1 WHERE code = ? AND revoked = 0 RETURNING id",
                (driver_code,),
            ).fetchone()
            if row is None:
                return False
            connection.execute("DELETE FROM devices WHERE driver_id = ?", (row["id"],))
            connection.execute("DELETE FROM invites WHERE driver_id = ? AND used = 0", (row["id"],))
        return True

    def list_drivers(self) -> list[DriverOverview]:
        with transaction(self.database_path) as connection:
            drivers = connection.execute(
                "SELECT drivers.id, drivers.code, drivers.name,"
                " MAX(devices.last_seen) AS last_active"
                " FROM drivers LEFT JOIN devices ON devices.driver_id = drivers.id"
                " WHERE drivers.revoked = 0"
                " GROUP BY drivers.id ORDER BY drivers.id"
            ).fetchall()
            devices = connection.execute(
                "SELECT id, driver_id, created, last_seen, user_agent FROM devices"
                " ORDER BY created, id"
            ).fetchall()
        return [
            DriverOverview(
                code=driver["code"],
                name=driver["name"],
                devices=[
                    JoinedDevice.model_validate(dict(device))
                    for device in devices
                    if device["driver_id"] == driver["id"]
                ],
                usage=Usage(last_active=driver["last_active"]),
            )
            for driver in drivers
        ]
