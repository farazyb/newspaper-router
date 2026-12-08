from datetime import datetime
from typing import Protocol

from backend.access.domain.device_session import DeviceSession


class DeviceRepository(Protocol):
    """Finds the devices that joined through an invite link and records their use."""

    def read_device_session(self, session_hash: str) -> DeviceSession | None:
        """Return the device session with this hash, or None when there is none."""
        ...

    def update_last_seen(self, session_hash: str, last_seen: datetime) -> None:
        """Record when the device with this session hash was last used."""
        ...
