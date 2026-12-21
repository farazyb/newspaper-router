from typing import Annotated

from fastapi import APIRouter, Depends, Request
from starlette.concurrency import run_in_threadpool

from backend.access.adapters.http import CurrentUserDependency
from backend.access.domain.current_user import DriverUser
from backend.api_error import ApiError
from backend.days.domain.day import Day
from backend.days.domain.not_a_route_list_error import NotARouteListError
from backend.days.ports.day_repository import DayRepository
from backend.days.use_cases.share_route_list import share_route_list

router = APIRouter(prefix="/api/days")


def get_day_repository(request: Request) -> DayRepository:
    return request.app.state.day_repository


DayRepositoryDependency = Annotated[DayRepository, Depends(get_day_repository)]


@router.post("")
async def share_day(
    request: Request, user: CurrentUserDependency, day_repository: DayRepositoryDependency
) -> Day:
    """Read the route list PDF in the body and save its day for the driver; the PDF is not kept."""
    if not isinstance(user, DriverUser):
        raise ApiError(403, "driver_only", "Only a driver may share a route list.")
    pdf = await request.body()
    try:
        return await run_in_threadpool(share_route_list, user.driver_id, pdf, day_repository)
    except NotARouteListError:
        raise ApiError(422, "not_a_route_list", "The file is not a route list PDF.") from None


@router.get("")
def list_days(user: CurrentUserDependency, day_repository: DayRepositoryDependency) -> list[Day]:
    """Return the driver's own days, or every driver's days for the admin, newest date first."""
    driver_id = user.driver_id if isinstance(user, DriverUser) else None
    return day_repository.list_days(driver_id)
