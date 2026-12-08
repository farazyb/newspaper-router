from backend.drivers.ports.driver_repository import DriverRepository
from backend.drivers.use_cases.make_new_link import UnknownDriverError


def delete_driver(driver_code: str, driver_repository: DriverRepository) -> None:
    """Delete the driver: their devices lose access at once and their unused invite dies.

    The driver code is never given to another driver.
    """
    if not driver_repository.delete_driver(driver_code):
        raise UnknownDriverError
