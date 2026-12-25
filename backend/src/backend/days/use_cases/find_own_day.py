from backend.days.domain.day import Day
from backend.days.ports.day_repository import DayRepository


class StopNotFoundError(Exception):
    """The driver has no such day, or the day has no such stop."""


def find_own_day(driver_id: int, day_id: int, day_repository: DayRepository) -> Day:
    """Return the driver's day `day_id`, or raise StopNotFoundError."""
    day = day_repository.find_day(driver_id, day_id)
    if day is None:
        raise StopNotFoundError
    return day
