from datetime import datetime
from pathlib import Path

from backend.access.domain.current_user import DriverUser
from backend.access.domain.device_session import DeviceSession
from backend.database import transaction


class SqliteDeviceRepository:
    """Device repository on the `devices` and `drivers` tables of a SQLite file."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def read_device_session(self, session_hash: str) -> DeviceSession | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "SELECT devices.driver_id, drivers.code AS driver_code, devices.last_seen,"
                " drivers.revoked AS is_driver_revoked"
                " FROM devices JOIN drivers ON drivers.id = devices.driver_id"
                " WHERE devices.session_hash = ?",
                (session_hash,),
            ).fetchone()
        if row is None:
            return None
        return DeviceSession(
            driver=DriverUser(driver_id=row["driver_id"], driver_code=row["driver_code"]),
            last_seen=row["last_seen"],
            is_driver_revoked=row["is_driver_revoked"],
        )

    def update_last_seen(self, session_hash: str, last_seen: datetime) -> None:
        with transaction(self.database_path) as connection:
            connection.execute(
                "UPDATE devices SET last_seen = ? WHERE session_hash = ?",
                (last_seen.isoformat(), session_hash),
            )
