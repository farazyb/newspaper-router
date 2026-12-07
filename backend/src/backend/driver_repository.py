from datetime import datetime
from pathlib import Path
from typing import Annotated, Protocol

from fastapi import Depends, Request
from pydantic import BaseModel

from backend.database import transaction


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
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "INSERT INTO drivers (code, name)"
                " SELECT printf('D%03d', COALESCE(MAX(id), 0) + 1), ? FROM drivers"
                " RETURNING id, code, name",
                (name,),
            ).fetchone()
            connection.execute(
                "INSERT INTO invites (code_hash, driver_id, expires) VALUES (?, ?, ?)",
                (invite.code_hash, row["id"], invite.expires.isoformat()),
            )
        return Driver(code=row["code"], name=row["name"])

    def list_drivers(self) -> list[Driver]:
        with transaction(self.database_path) as connection:
            rows = connection.execute("SELECT code, name FROM drivers ORDER BY id").fetchall()
        return [Driver.model_validate(dict(row)) for row in rows]


def get_driver_repository(request: Request) -> DriverRepository:
    return request.app.state.driver_repository


DriverRepositoryDependency = Annotated[DriverRepository, Depends(get_driver_repository)]
