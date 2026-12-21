from backend.days.domain.route_list import RouteList


def parse_route_list(pdf: bytes) -> RouteList:
    """Read a route list PDF in the basic layout.

    Raise NotARouteListError when the file is not a PDF or its first page lacks the header.
    """
    raise NotImplementedError
