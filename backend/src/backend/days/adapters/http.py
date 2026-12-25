from typing import Annotated

from fastapi import APIRouter, Depends, Request
from starlette.concurrency import run_in_threadpool

from backend.access.adapters.http import CurrentUserDependency
from backend.access.domain.current_user import DriverUser
from backend.api_error import ApiError
from backend.days.domain.address_register_unavailable_error import (
    AddressRegisterUnavailableError,
)
from backend.days.domain.day import MAX_LISTED_DAYS, Day
from backend.days.domain.not_a_route_list_error import NotARouteListError
from backend.days.ports.address_register import AddressRegister
from backend.days.ports.day_repository import DayRepository
from backend.days.use_cases.share_route_list import DistrictNotFoundError, share_route_list

router = APIRouter(prefix="/api/days")

MAX_UPLOAD_BYTES = 5 * 1024 * 1024


def get_day_repository(request: Request) -> DayRepository:
    return request.app.state.day_repository


DayRepositoryDependency = Annotated[DayRepository, Depends(get_day_repository)]


def get_address_register(request: Request) -> AddressRegister:
    return request.app.state.address_register


AddressRegisterDependency = Annotated[AddressRegister, Depends(get_address_register)]


async def read_limited_body(request: Request) -> bytes:
    """Stream the body, refusing it with 413 as soon as it passes the limit."""
    declared = request.headers.get("content-length")
    if declared is not None and declared.isdigit() and int(declared) > MAX_UPLOAD_BYTES:
        raise too_large()
    body = bytearray()
    async for chunk in request.stream():
        body.extend(chunk)
        if len(body) > MAX_UPLOAD_BYTES:
            raise too_large()
    return bytes(body)


def too_large() -> ApiError:
    return ApiError(413, "upload_too_large", "The file is too large to be a route list.")


@router.post("")
async def share_day(
    request: Request,
    user: CurrentUserDependency,
    day_repository: DayRepositoryDependency,
    address_register: AddressRegisterDependency,
) -> Day:
    """Read the route list PDF in the body, link its stops to delivery points and save its day.

    The PDF is not kept. A stop without an exact BAG match has no delivery point.
    """
    if not isinstance(user, DriverUser):
        raise ApiError(403, "driver_only", "Only a driver may share a route list.")
    pdf = await read_limited_body(request)
    try:
        return await run_in_threadpool(
            share_route_list, user.driver_id, pdf, day_repository, address_register
        )
    except NotARouteListError:
        raise ApiError(422, "not_a_route_list", "The file is not a route list PDF.") from None
    except DistrictNotFoundError:
        raise ApiError(
            422, "district_not_found", "The route list's district is not in the address register."
        ) from None
    except AddressRegisterUnavailableError:
        raise ApiError(
            503, "address_lookup_unavailable", "The address register did not answer; try later."
        ) from None


@router.get("")
def list_days(user: CurrentUserDependency, day_repository: DayRepositoryDependency) -> list[Day]:
    """Return the driver's own 14 newest days, or the 14 newest of every driver for the admin."""
    driver_id = user.driver_id if isinstance(user, DriverUser) else None
    return day_repository.list_days(driver_id, MAX_LISTED_DAYS)
