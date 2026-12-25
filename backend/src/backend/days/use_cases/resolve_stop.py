from backend.days.domain.day import Day
from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.domain.house_number import HouseNumber, read_house_number
from backend.days.ports.address_register import AddressRegister
from backend.days.ports.day_repository import DayRepository
from backend.days.use_cases.find_own_day import StopNotFoundError, find_own_day
from backend.days.use_cases.share_route_list import find_municipality


class AddressNotFoundError(Exception):
    """The register has no address with this id in the municipality of the day."""


class LineAlreadyResolvedError(Exception):
    """The printed line already has another address, which its stops keep."""


def resolve_stop(
    driver_id: int,
    day_id: int,
    street: str,
    number: str,
    bag_address_id: str,
    day_repository: DayRepository,
    address_register: AddressRegister,
) -> Day:
    """Link the printed line of one of the driver's stops to the picked address.

    The line is remembered for every driver and for the days already saved. Return the day.
    Raise StopNotFoundError, AddressNotFoundError, DistrictNotFoundError or
    AddressRegisterUnavailableError, saving nothing. Raise LineAlreadyResolvedError when the line
    has another address by now; the saved stops that had none have taken that one.
    """
    day = find_own_day(driver_id, day_id, day_repository)
    house_number = read_house_number(number)
    if not has_stop(day, street, house_number):
        raise StopNotFoundError
    municipality = find_municipality(day, day_repository, address_register)
    point = find_picked_point(municipality, bag_address_id, day_repository, address_register)
    mapped = day_repository.resolve_line(
        day.district_code, municipality, street, house_number, point
    )
    if mapped.bag_address_id != bag_address_id:
        raise LineAlreadyResolvedError
    return find_own_day(driver_id, day_id, day_repository)


def has_stop(day: Day, street: str, house_number: HouseNumber) -> bool:
    return any(
        stop.street == street and read_house_number(stop.number) == house_number
        for stop in day.stops
    )


def find_picked_point(
    municipality: str,
    bag_address_id: str,
    day_repository: DayRepository,
    address_register: AddressRegister,
) -> DeliveryPoint:
    """Return the delivery point already known in the municipality, else ask the register."""
    known = day_repository.find_mapped_delivery_point(municipality, bag_address_id)
    if known is not None:
        return known
    address = address_register.find_address_by_id(municipality, bag_address_id)
    if address is None:
        raise AddressNotFoundError
    return address.to_delivery_point()
