from pydantic import BaseModel


class DeliveryPoint(BaseModel):
    """One BAG address, identified by its BAG address id, with its BAG coordinate."""

    bag_address_id: str
    street: str
    number: int
    letter: str
    addition: str
    postcode: str
    city: str
    latitude: float
    longitude: float
