from backend.drivers.domain.driver import Driver
from backend.drivers.domain.unknown_driver_error import UnknownDriverError
from backend.drivers.ports.driver_repository import DriverRepository


def rename_driver(driver_code: str, name: str, driver_repository: DriverRepository) -> Driver:
    """Give the driver a new name; their driver code stays."""
    driver = driver_repository.rename_driver(driver_code, name)
    if driver is None:
        raise UnknownDriverError
    return driver
