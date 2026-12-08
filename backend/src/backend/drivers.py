import secrets
from datetime import timedelta
from typing import Annotated

from fastapi import APIRouter, Depends, Request
from pydantic import BaseModel, StringConstraints

from backend.access import current_user, hash_secret
from backend.clock import Clock
from backend.driver_repository import Driver, DriverRepositoryDependency, Invite

INVITE_LIFETIME = timedelta(days=7)

router = APIRouter(prefix="/api/admin/drivers", dependencies=[Depends(current_user)])


class NewDriver(BaseModel):
    name: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1)]


class CreatedDriver(Driver):
    invite_link: str


@router.post("", status_code=201)
def create_driver(
    new_driver: NewDriver,
    request: Request,
    driver_repository: DriverRepositoryDependency,
    clock: Clock,
) -> CreatedDriver:
    invite_code = secrets.token_urlsafe(16)
    driver = driver_repository.create_driver(
        new_driver.name,
        Invite(code_hash=hash_secret(invite_code), expires=clock() + INVITE_LIFETIME),
    )
    invite_link = f"{request.base_url}join#{invite_code}"
    return CreatedDriver(**driver.model_dump(), invite_link=invite_link)


@router.get("")
def list_drivers(driver_repository: DriverRepositoryDependency) -> list[Driver]:
    return driver_repository.list_drivers()
