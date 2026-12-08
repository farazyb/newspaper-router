from datetime import datetime
from typing import Protocol

from backend.access.domain.device import Device


class DeviceRepository(Protocol):
    """Keeps the devices that joined through an invite link."""

    def add_device(self, device: Device) -> None:
        """Add a new device."""
        ...

    def read_device(self, session_hash: str) -> Device | None:
        """Return the device with this session hash, or None when there is none."""
        ...

    def update_last_seen(self, session_hash: str, last_seen: datetime) -> None:
        """Record when the device with this session hash was last used."""
        ...
