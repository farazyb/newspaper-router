from datetime import datetime
from pathlib import Path

from backend.access.domain.device import Device


class SqliteDeviceRepository:
    """Device repository on the `devices` and `drivers` tables of a SQLite file."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def add_device(self, device: Device) -> None:
        raise NotImplementedError

    def read_device(self, session_hash: str) -> Device | None:
        raise NotImplementedError

    def update_last_seen(self, session_hash: str, last_seen: datetime) -> None:
        raise NotImplementedError
