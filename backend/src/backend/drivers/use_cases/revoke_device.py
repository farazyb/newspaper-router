from backend.drivers.ports.driver_repository import DriverRepository


class UnknownDeviceError(Exception):
    """The driver has no device with this id."""


def revoke_device(driver_code: str, device_id: int, driver_repository: DriverRepository) -> None:
    """Shut out one device of the driver at once; their other devices keep working."""
    if not driver_repository.revoke_device(driver_code, device_id):
        raise UnknownDeviceError
