from typing import Protocol

from backend.drivers.domain.driver import Driver
from backend.drivers.domain.driver_overview import DriverOverview
from backend.drivers.domain.invite import Invite


class DriverRepository(Protocol):
    """Keeps the drivers and their invites."""

    def create_driver(self, name: str, invite: Invite) -> Driver:
        """Add a driver with the next driver code and its first invite; return the driver."""
        ...

    def replace_invite(self, driver_code: str, invite: Invite) -> Driver | None:
        """Cancel the driver's unused invites and add this one.

        Return the driver, or None, changing nothing, when no driver has this code.
        """
        ...

    def rename_driver(self, driver_code: str, name: str) -> Driver | None:
        """Give the driver a new name; return the driver, or None when no driver has this code."""
        ...

    def revoke_device(self, driver_code: str, device_id: int) -> bool:
        """Remove the driver's device, so its session no longer works.

        Return False, changing nothing, when the driver has no device with this id.
        """
        ...

    def delete_driver(self, driver_code: str) -> bool:
        """Mark the driver deleted and remove their devices and unused invites.

        Return False, changing nothing, when no driver has this code.
        """
        ...

    def list_drivers(self) -> list[DriverOverview]:
        """Return drivers not deleted, in driver code order, with their devices and usage."""
        ...
