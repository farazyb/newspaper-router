from typing import Annotated

from fastapi import APIRouter, Depends, HTTPException, Request
from pydantic import BaseModel, StringConstraints

from backend.access.adapters.http import admin_user
from backend.drivers.domain.driver import Driver
from backend.drivers.domain.driver_overview import DriverOverview
from backend.drivers.domain.unknown_driver_error import UnknownDriverError
from backend.drivers.ports.driver_repository import DriverRepository
from backend.drivers.use_cases.create_driver import InvitedDriver, create_driver
from backend.drivers.use_cases.delete_driver import delete_driver
from backend.drivers.use_cases.make_new_link import make_new_link
from backend.drivers.use_cases.rename_driver import rename_driver
from backend.drivers.use_cases.revoke_device import UnknownDeviceError, revoke_device
from backend.http import ClockDependency

router = APIRouter(prefix="/api/admin/drivers", dependencies=[Depends(admin_user)])


class DriverName(BaseModel):
    name: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1)]


class DriverInviteLink(Driver):
    invite_link: str


def get_driver_repository(request: Request) -> DriverRepository:
    return request.app.state.driver_repository


DriverRepositoryDependency = Annotated[DriverRepository, Depends(get_driver_repository)]


def unknown_driver_code() -> HTTPException:
    return HTTPException(status_code=404, detail="No driver has this driver code.")


def to_invite_link(invited: InvitedDriver, request: Request) -> DriverInviteLink:
    invite_link = f"{request.base_url}join#{invited.invite_code}"
    return DriverInviteLink(**invited.driver.model_dump(), invite_link=invite_link)


@router.post("", status_code=201)
def create_driver_with_invite(
    new_driver: DriverName,
    request: Request,
    driver_repository: DriverRepositoryDependency,
    clock: ClockDependency,
) -> DriverInviteLink:
    return to_invite_link(create_driver(new_driver.name, driver_repository, clock()), request)


@router.post("/{driver_code}/invite-link", status_code=201)
def make_new_invite_link(
    driver_code: str,
    request: Request,
    driver_repository: DriverRepositoryDependency,
    clock: ClockDependency,
) -> DriverInviteLink:
    try:
        invited = make_new_link(driver_code, driver_repository, clock())
    except UnknownDriverError:
        raise unknown_driver_code() from None
    return to_invite_link(invited, request)


@router.patch("/{driver_code}")
def rename_driver_keeping_code(
    driver_code: str, driver_name: DriverName, driver_repository: DriverRepositoryDependency
) -> Driver:
    try:
        return rename_driver(driver_code, driver_name.name, driver_repository)
    except UnknownDriverError:
        raise unknown_driver_code() from None


@router.delete("/{driver_code}", status_code=204)
def delete_driver_and_shut_out_devices(
    driver_code: str, driver_repository: DriverRepositoryDependency
) -> None:
    try:
        delete_driver(driver_code, driver_repository)
    except UnknownDriverError:
        raise unknown_driver_code() from None


@router.delete("/{driver_code}/devices/{device_id}", status_code=204)
def revoke_one_device(
    driver_code: str, device_id: int, driver_repository: DriverRepositoryDependency
) -> None:
    try:
        revoke_device(driver_code, device_id, driver_repository)
    except UnknownDeviceError:
        raise HTTPException(
            status_code=404, detail="This driver has no device with this id."
        ) from None


@router.get("")
def list_drivers(driver_repository: DriverRepositoryDependency) -> list[DriverOverview]:
    return driver_repository.list_drivers()
