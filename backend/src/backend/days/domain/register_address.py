from backend.days.domain.delivery_point import DeliveryPoint


class RegisterAddress(DeliveryPoint):
    """An address as the address register gives it, with the street's short name."""

    short_street: str
