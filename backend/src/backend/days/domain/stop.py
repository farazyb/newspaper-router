from pydantic import BaseModel

from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.domain.title import Title


class Stop(BaseModel):
    street: str
    number: str
    titles: list[Title]
    notes: list[str] = []
    new_subscriber: bool = False
    delivery_point: DeliveryPoint | None = None
