from typing import Annotated

from fastapi import APIRouter, Depends, Request
from pydantic import BaseModel, StringConstraints

from backend.access.adapters.http import current_user
from backend.drivers.domain.driver import Driver
from backend.drivers.ports.driver_repository import DriverRepository
from backend.drivers.use_cases.create_driver import create_driver
from backend.http import ClockDependency

router = APIRouter(prefix="/api/admin/drivers", dependencies=[Depends(current_user)])


class NewDriver(BaseModel):
    name: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1)]


class CreatedDriver(Driver):
    invite_link: str


def get_driver_repository(request: Request) -> DriverRepository:
    return request.app.state.driver_repository


DriverRepositoryDependency = Annotated[DriverRepository, Depends(get_driver_repository)]


@router.post("", status_code=201)
def create_driver_with_invite(
    new_driver: NewDriver,
    request: Request,
    driver_repository: DriverRepositoryDependency,
    clock: ClockDependency,
) -> CreatedDriver:
    invited = create_driver(new_driver.name, driver_repository, clock())
    invite_link = f"{request.base_url}join#{invited.invite_code}"
    return CreatedDriver(**invited.driver.model_dump(), invite_link=invite_link)


@router.get("")
def list_drivers(driver_repository: DriverRepositoryDependency) -> list[Driver]:
    return driver_repository.list_drivers()
