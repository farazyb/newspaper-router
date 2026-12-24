from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.domain.house_number import HouseNumber, read_addition


class RegisterAddress(DeliveryPoint):
    """An address as the address register gives it, with the street's short name."""

    short_street: str

    def matches(self, street: str, house_number: HouseNumber) -> bool:
        """Tell whether the printed street and house number are exactly this address.

        The street may be printed as its full or its short name, in any case.
        """
        streets = {self.street.casefold(), self.short_street.casefold()}
        return (
            street.casefold() in streets
            and house_number.number == self.number
            and house_number.addition == read_addition(self.letter + self.addition)
        )

    def to_delivery_point(self) -> DeliveryPoint:
        return DeliveryPoint(**self.model_dump(exclude={"short_street"}))
