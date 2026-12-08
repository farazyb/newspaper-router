from typing import Protocol

from backend.drivers.domain.driver import Driver
from backend.drivers.domain.invite import Invite


class DriverRepository(Protocol):
    """Keeps the drivers and their invites."""

    def create_driver(self, name: str, invite: Invite) -> Driver:
        """Add a driver with the next driver code and its first invite; return the driver."""
        ...

    def list_drivers(self) -> list[Driver]:
        """Return every driver in driver code order."""
        ...
