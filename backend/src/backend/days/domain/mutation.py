from pydantic import BaseModel

from backend.days.domain.house_number import read_house_number
from backend.days.domain.stop import Stop

NEW_SUBSCRIBER = "AF"


class Mutation(BaseModel):
    """One line of the route list's mutation table: its code, its address and the whole line."""

    code: str
    address: str
    text: str

    def announces_new_subscriber_at(self, stop: Stop) -> bool:
        """Tell whether this is an AF line at the stop's address.

        The street may be the printed one or, when the stop has a delivery point, its BAG street.
        """
        if self.code != NEW_SUBSCRIBER:
            return False
        address = self.address.split(",")[0]
        streets = [stop.street]
        if stop.delivery_point is not None:
            streets.append(stop.delivery_point.street)
        house_number = read_house_number(stop.number)
        for street in streets:
            start = f"{street} ".casefold()
            number = address[len(start) :]
            if (
                address.casefold().startswith(start)
                and number[:1].isdigit()
                and read_house_number(number) == house_number
            ):
                return True
        return False
