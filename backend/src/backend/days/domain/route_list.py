from datetime import date

from pydantic import BaseModel

from backend.days.domain.stop import Stop


class RouteList(BaseModel):
    district_code: str
    district_name: str
    delivery_date: date
    stops: list[Stop]
    mutations: list[str] = []
