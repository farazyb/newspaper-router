from datetime import datetime
from pathlib import Path
from typing import Annotated, Protocol

from fastapi import Depends, Request
from pydantic import BaseModel


class Driver(BaseModel):
    code: str
    name: str


class Invite(BaseModel):
    code_hash: str
    expires: datetime


class DriverRepository(Protocol):
    """Keeps the drivers and their invites."""

    def create_driver(self, name: str, invite: Invite) -> Driver:
        """Add a driver with the next driver code and its first invite; return the driver."""
        ...

    def list_drivers(self) -> list[Driver]:
        """Return every driver in driver code order."""
        ...


class SqliteDriverRepository:
    """Driver repository in a SQLite file migrated by Alembic."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def create_driver(self, name: str, invite: Invite) -> Driver:
        raise NotImplementedError

    def list_drivers(self) -> list[Driver]:
        raise NotImplementedError


def get_driver_repository(request: Request) -> DriverRepository:
    return request.app.state.driver_repository


DriverRepositoryDependency = Annotated[DriverRepository, Depends(get_driver_repository)]
