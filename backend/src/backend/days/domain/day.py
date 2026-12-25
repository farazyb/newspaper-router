from backend.days.domain.route_list import RouteList

MAX_LISTED_DAYS = 14


class Day(RouteList):
    """A saved route list of one driver. Its `id` stays when the list is shared again."""

    id: int
    driver_code: str
