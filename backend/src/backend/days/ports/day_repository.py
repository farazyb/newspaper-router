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

    def find_day(self, driver_id: int, day_id: int) -> Day | None:
        """Return the driver's day with this id, or None."""
        ...

    def find_mapped_delivery_point(
        self, municipality: str, bag_address_id: str
    ) -> DeliveryPoint | None:
        """Return the delivery point with this BAG address id that a line in `municipality`
        maps to, or None."""
        ...

    def resolve_line(
        self,
        district_code: str,
        municipality: str,
        street: str,
        house_number: HouseNumber,
        point: DeliveryPoint,
    ) -> DeliveryPoint:
        """Keep the delivery point and map the printed line to it unless it is mapped already.

        Remember the district's municipality, which a day saved before it was kept lacks. Return
        the delivery point the line is mapped to, and give that address to every saved stop with
        that line in `municipality` and no address, on every driver's days. A stop that has an
        address keeps it.
        """
        ...

    def save_day(self, driver_id: int, route_list: RouteList, municipality: str) -> Day:
        """Add the driver's day, or replace the stops of the one for this district and date.

        Remember the district's municipality, keep each stop's delivery point (reusing the one
        with the same BAG address id) and map each resolved line to it. A stop that arrives
        unresolved takes the address its line is mapped to by then. Return the saved day.
        """
        ...

    def list_days(self, driver_id: int | None, limit: int) -> list[Day]:
        """Return the driver's first `limit` days, or every driver's when `driver_id` is None.

        Newest delivery date first, then district code, then driver code.
        """
        ...
