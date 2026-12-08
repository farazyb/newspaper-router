from datetime import UTC, datetime

import pytest
from backend.access.domain.device import Device
from backend.access.use_cases.find_current_user import NoSessionError, find_current_user
from backend.hashing import hash_secret
from conftest import (
    MemoryAdminRepository,
    MemoryDevice,
    MemoryDeviceRepository,
    MemoryDriver,
    MemoryTables,
)

NOW = datetime(2026, 12, 7, 9, 0, tzinfo=UTC)


def test_a_device_session_of_a_revoked_driver_is_no_session() -> None:
    tables = MemoryTables()
    tables.drivers.append(MemoryDriver(code="D001", name="Anna", is_revoked=True))
    tables.devices[hash_secret("session")] = MemoryDevice(
        id=1,
        device=Device(
            session_hash=hash_secret("session"),
            driver_id=1,
            created=NOW,
            last_seen=NOW,
            user_agent="Pixel 7",
        ),
    )

    with pytest.raises(NoSessionError):
        find_current_user(
            None, "session", MemoryAdminRepository(), MemoryDeviceRepository(tables), NOW
        )
