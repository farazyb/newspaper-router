from datetime import datetime
from pathlib import Path

from backend.access.domain.device import Device
from backend.database import transaction


class SqliteDeviceRepository:
    """Device repository on the `devices` and `drivers` tables of a SQLite file."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def add_device(self, device: Device) -> None:
        with transaction(self.database_path) as connection:
            connection.execute(
                "INSERT INTO devices (session_hash, driver_id, created, last_seen, user_agent)"
                " VALUES (:session_hash, :driver_id, :created, :last_seen, :user_agent)",
                device.model_dump(mode="json", exclude={"driver_code"}),
            )

    def read_device(self, session_hash: str) -> Device | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "SELECT devices.session_hash, devices.driver_id, drivers.code AS driver_code,"
                " devices.created, devices.last_seen, devices.user_agent"
                " FROM devices JOIN drivers ON drivers.id = devices.driver_id"
                " WHERE devices.session_hash = ?",
                (session_hash,),
            ).fetchone()
        return None if row is None else Device.model_validate(dict(row))

    def update_last_seen(self, session_hash: str, last_seen: datetime) -> None:
        with transaction(self.database_path) as connection:
            connection.execute(
                "UPDATE devices SET last_seen = ? WHERE session_hash = ?",
                (last_seen.isoformat(), session_hash),
            )
