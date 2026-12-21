from typing import Annotated

from fastapi import APIRouter, Depends, Request

from backend.access.adapters.http import CurrentUserDependency
from backend.days.domain.day import Day
from backend.days.ports.day_repository import DayRepository

router = APIRouter(prefix="/api/days")


def get_day_repository(request: Request) -> DayRepository:
    return request.app.state.day_repository


DayRepositoryDependency = Annotated[DayRepository, Depends(get_day_repository)]


@router.post("")
async def share_day(
    request: Request, user: CurrentUserDependency, day_repository: DayRepositoryDependency
) -> Day:
    """Read the route list PDF in the body and save its day for the driver; the PDF is not kept."""
    raise NotImplementedError


@router.get("")
def list_days(user: CurrentUserDependency, day_repository: DayRepositoryDependency) -> list[Day]:
    """Return the driver's own days, or every driver's days for the admin, newest date first."""
    raise NotImplementedError
