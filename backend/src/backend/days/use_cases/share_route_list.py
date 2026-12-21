from backend.days.domain.day import Day
from backend.days.ports.day_repository import DayRepository
from backend.days.use_cases.parse_route_list import parse_route_list


def share_route_list(driver_id: int, pdf: bytes, day_repository: DayRepository) -> Day:
    """Read the PDF in memory and save its day for the driver; the PDF itself is never kept.

    Raise NotARouteListError, saving nothing, when the file is not a route list.
    """
    return day_repository.save_day(driver_id, parse_route_list(pdf))
