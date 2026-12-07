from typing import Annotated, Literal

from fastapi import APIRouter, Cookie, Depends, HTTPException
from pydantic import BaseModel

from backend.admin import ADMIN_COOKIE, has_session
from backend.database import DatabasePath, transaction

router = APIRouter(prefix="/api")


class CurrentUser(BaseModel):
    role: Literal["admin"]


def current_user(
    database_path: DatabasePath,
    admin_session: Annotated[str | None, Cookie(alias=ADMIN_COOKIE)] = None,
) -> CurrentUser:
    """Return the caller, or answer 401 when there is no valid session."""
    if admin_session is not None:
        with transaction(database_path) as connection:
            if has_session(connection, admin_session):
                return CurrentUser(role="admin")
    raise HTTPException(status_code=401)


@router.get("/me")
def read_current_user(user: Annotated[CurrentUser, Depends(current_user)]) -> CurrentUser:
    return user
