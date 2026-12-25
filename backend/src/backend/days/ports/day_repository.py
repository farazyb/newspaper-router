from typing import Protocol

from backend.days.domain.day import Day
from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.domain.house_number import HouseNumber
from backend.days.domain.route_list import RouteList


class DayRepository(Protocol):
    """Keeps days with their stops, the delivery points they link to and how lines resolve."""

    def find_municipality(self, district_code: str) -> str | None:
        """Return the municipality remembered for the district, or None."""
        ...

    def find_delivery_point(
        self, municipality: str, street: str, house_number: HouseNumber
    ) -> DeliveryPoint | None:
        """Return the delivery point of the line mapping for this printed line, or None."""
        ...

    def save_day(self, driver_id: int, route_list: RouteList, municipality: str) -> Day:
        """Add the driver's day, or replace the stops of the one for this district and date.

        Remember the district's municipality, keep each stop's delivery point (reusing the one
        with the same BAG address id) and map each resolved line to it. Return the saved day.
        """
        ...

    def list_days(self, driver_id: int | None, limit: int) -> list[Day]:
        """Return the driver's first `limit` days, or every driver's when `driver_id` is None.

        Newest delivery date first, then district code, then driver code.
        """
        ...
