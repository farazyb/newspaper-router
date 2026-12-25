from typing import Annotated

from fastapi import APIRouter, Depends, Path, Request
from pydantic import BaseModel, Field, StringConstraints
from starlette.concurrency import run_in_threadpool

from backend.access.adapters.http import CurrentUserDependency
from backend.access.domain.current_user import CurrentUser, DriverUser
from backend.api_error import ApiError
from backend.days.domain.address_register_unavailable_error import (
    AddressRegisterUnavailableError,
)
from backend.days.domain.day import MAX_LISTED_DAYS, Day
from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.domain.not_a_route_list_error import NotARouteListError
from backend.days.ports.address_register import AddressRegister
from backend.days.ports.day_repository import DayRepository
from backend.days.use_cases.find_own_day import StopNotFoundError
from backend.days.use_cases.resolve_stop import (
    AddressNotFoundError,
    LineAlreadyResolvedError,
    resolve_stop,
)
from backend.days.use_cases.search_addresses import search_addresses
from backend.days.use_cases.share_route_list import DistrictNotFoundError, share_route_list

router = APIRouter(prefix="/api/days")

MAX_UPLOAD_BYTES = 5 * 1024 * 1024

DayId = Annotated[int, Path(ge=1, le=2**63 - 1)]
SearchText = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=400)]
"""Text to search addresses for; PDOK refuses more than 400 characters."""


class PickedAddress(BaseModel):
    """The address a driver picked for the stop printed as `street` and `number`."""

    street: str
    number: str = Field(pattern="^[0-9]", max_length=20)
    bag_address_id: str = Field(pattern="^[0-9]{16}$")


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


def require_driver(user: CurrentUser, refusal: str) -> int:
    """Return the driver's id, or refuse the admin with `refusal`."""
    if not isinstance(user, DriverUser):
        raise ApiError(403, "driver_only", refusal)
    return user.driver_id


def district_not_found() -> ApiError:
    return ApiError(
        422, "district_not_found", "The route list's district is not in the address register."
    )


def lookup_unavailable() -> ApiError:
    return ApiError(
        503, "address_lookup_unavailable", "The address register did not answer; try later."
    )


def stop_not_found() -> ApiError:
    return ApiError(404, "stop_not_found", "Your route lists have no such stop.")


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
    driver_id = require_driver(user, "Only a driver may share a route list.")
    pdf = await read_limited_body(request)
    try:
        return await run_in_threadpool(
            share_route_list, driver_id, pdf, day_repository, address_register
        )
    except NotARouteListError:
        raise ApiError(422, "not_a_route_list", "The file is not a route list PDF.") from None
    except DistrictNotFoundError:
        raise district_not_found() from None
    except AddressRegisterUnavailableError:
        raise lookup_unavailable() from None


@router.get("")
def list_days(user: CurrentUserDependency, day_repository: DayRepositoryDependency) -> list[Day]:
    """Return the driver's own 14 newest days, or the 14 newest of every driver for the admin."""
    driver_id = user.driver_id if isinstance(user, DriverUser) else None
    return day_repository.list_days(driver_id, MAX_LISTED_DAYS)


@router.get("/{day_id}/addresses")
def suggest_addresses(
    day_id: DayId,
    q: SearchText,
    user: CurrentUserDependency,
    day_repository: DayRepositoryDependency,
    address_register: AddressRegisterDependency,
) -> list[DeliveryPoint]:
    """Return the up to 5 addresses in the day's municipality that best match `q`."""
    driver_id = require_driver(user, "Only a driver may check an address.")
    try:
        return search_addresses(driver_id, day_id, q, day_repository, address_register)
    except StopNotFoundError:
        raise stop_not_found() from None
    except DistrictNotFoundError:
        raise district_not_found() from None
    except AddressRegisterUnavailableError:
        raise lookup_unavailable() from None


@router.post("/{day_id}/addresses")
def pick_address(
    day_id: DayId,
    picked: PickedAddress,
    user: CurrentUserDependency,
    day_repository: DayRepositoryDependency,
    address_register: AddressRegisterDependency,
) -> Day:
    """Link the stop to the picked address and remember it for the printed line.

    The server reads the address itself from its BAG address id. Return the day.
    """
    driver_id = require_driver(user, "Only a driver may check an address.")
    try:
        return resolve_stop(
            driver_id,
            day_id,
            picked.street,
            picked.number,
            picked.bag_address_id,
            day_repository,
            address_register,
        )
    except StopNotFoundError:
        raise stop_not_found() from None
    except LineAlreadyResolvedError:
        raise ApiError(
            409, "line_already_resolved", "This printed line already has another address."
        ) from None
    except AddressNotFoundError:
        raise ApiError(
            422, "address_not_found", "The address register has no such address here."
        ) from None
    except DistrictNotFoundError:
        raise district_not_found() from None
    except AddressRegisterUnavailableError:
        raise lookup_unavailable() from None
