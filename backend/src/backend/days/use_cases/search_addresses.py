from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.ports.address_register import AddressRegister
from backend.days.ports.day_repository import DayRepository
from backend.days.use_cases.find_own_day import find_own_day
from backend.days.use_cases.share_route_list import find_municipality

MAX_SUGGESTIONS = 5


def search_addresses(
    driver_id: int,
    day_id: int,
    text: str,
    day_repository: DayRepository,
    address_register: AddressRegister,
) -> list[DeliveryPoint]:
    """Return the register's closest addresses for `text` in the municipality of the day.

    Raise StopNotFoundError, DistrictNotFoundError or AddressRegisterUnavailableError.
    """
    day = find_own_day(driver_id, day_id, day_repository)
    municipality = find_municipality(day, day_repository, address_register)
    found = address_register.search_addresses(municipality, text, MAX_SUGGESTIONS)
    return [address.to_delivery_point() for address in found]
