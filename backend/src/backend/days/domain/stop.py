from pydantic import BaseModel

from backend.days.domain.delivery_point import DeliveryPoint


class Stop(BaseModel):
    street: str
    number: str
    titles: list[str]
    delivery_point: DeliveryPoint | None = None
