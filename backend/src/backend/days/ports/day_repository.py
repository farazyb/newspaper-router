from typing import Protocol

from backend.days.domain.day import Day
from backend.days.domain.route_list import RouteList


class DayRepository(Protocol):
    """Keeps one day per driver, district and delivery date, with its stops."""

    def save_day(self, driver_id: int, route_list: RouteList) -> Day:
        """Add the driver's day, or replace the stops of the one for this district and date.

        Return the saved day.
        """
        ...

    def list_days(self, driver_id: int | None, limit: int) -> list[Day]:
        """Return the driver's first `limit` days, or every driver's when `driver_id` is None.

        Newest delivery date first, then district code, then driver code.
        """
        ...
