from backend.days.domain.route_list import RouteList

MAX_LISTED_DAYS = 14


class Day(RouteList):
    driver_code: str
