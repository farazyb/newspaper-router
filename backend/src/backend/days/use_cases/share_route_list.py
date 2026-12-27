from concurrent.futures import ThreadPoolExecutor

from backend.days.domain.day import Day
from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.domain.house_number import read_house_number
from backend.days.domain.mutation import Mutation
from backend.days.domain.route_list import RouteList
from backend.days.ports.address_register import AddressRegister
from backend.days.ports.day_repository import DayRepository
from backend.days.use_cases.parse_route_list import parse_route_list

LOOKUPS_AT_A_TIME = 8

Line = tuple[str, str]


class DistrictNotFoundError(Exception):
    """The address register knows no district by the route list's district name."""


def share_route_list(
    driver_id: int,
    pdf: bytes,
    day_repository: DayRepository,
    address_register: AddressRegister,
) -> Day:
    """Read the PDF in memory, link each stop to its delivery point and save the day.

    The PDF itself is never kept. A stop whose line has no exact BAG match is saved unresolved.
    A stop an AF mutation names is flagged as a new subscriber; the day lists the other
    mutation lines.
    Raise NotARouteListError, DistrictNotFoundError or AddressRegisterUnavailableError,
    saving nothing, when the file is not a route list, its district is unknown or the
    register does not answer.
    """
    route_list, mutations = parse_route_list(pdf)
    municipality = find_municipality(route_list, day_repository, address_register)
    lines = list(dict.fromkeys((stop.street, stop.number) for stop in route_list.stops))
    points = resolve_lines(municipality, lines, day_repository, address_register)
    stops = [
        stop.model_copy(update={"delivery_point": points[stop.street, stop.number]})
        for stop in route_list.stops
    ]
    linked = route_list.model_copy(update={"stops": stops})
    return day_repository.save_day(driver_id, flag_new_subscribers(linked, mutations), municipality)


def flag_new_subscribers(route_list: RouteList, mutations: list[Mutation]) -> RouteList:
    """Flag the stops an AF mutation names and list the mutation lines that flagged none."""
    stops = [
        stop.model_copy(
            update={
                "new_subscriber": any(
                    mutation.announces_new_subscriber_at(stop) for mutation in mutations
                )
            }
        )
        for stop in route_list.stops
    ]
    listed = [
        mutation.text
        for mutation in mutations
        if not any(mutation.announces_new_subscriber_at(stop) for stop in route_list.stops)
    ]
    return route_list.model_copy(update={"stops": stops, "mutations": listed})


def find_municipality(
    route_list: RouteList, day_repository: DayRepository, address_register: AddressRegister
) -> str:
    """Return the district's remembered municipality, else that of the register's first
    district whose name holds every word of the district name."""
    known = day_repository.find_municipality(route_list.district_code)
    if known is not None:
        return known
    words = route_list.district_name.casefold().split()
    for district in address_register.find_districts(route_list.district_name):
        if all(word in district.name.casefold() for word in words):
            return district.municipality
    raise DistrictNotFoundError


def resolve_lines(
    municipality: str,
    lines: list[Line],
    day_repository: DayRepository,
    address_register: AddressRegister,
) -> dict[Line, DeliveryPoint | None]:
    """Resolve known lines from their line mapping, the rest in the register a few at a time."""
    points = {
        line: day_repository.find_delivery_point(municipality, line[0], read_house_number(line[1]))
        for line in lines
    }
    unknown = [line for line, point in points.items() if point is None]

    def look_up_line(line: Line) -> DeliveryPoint | None:
        return look_up(municipality, line, address_register)

    with ThreadPoolExecutor(LOOKUPS_AT_A_TIME) as pool:
        found = pool.map(look_up_line, unknown)
        points.update(zip(unknown, found, strict=True))
    return points


def look_up(
    municipality: str, line: Line, address_register: AddressRegister
) -> DeliveryPoint | None:
    street, number = line
    address = address_register.find_address(municipality, street, number)
    if address is None or not address.matches(street, read_house_number(number)):
        return None
    return address.to_delivery_point()
