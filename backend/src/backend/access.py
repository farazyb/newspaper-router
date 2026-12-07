from typing import Annotated, Literal

from fastapi import APIRouter, Depends, HTTPException, Response
from pydantic import BaseModel

from backend.admin import AdminSessionId, set_session_cookie, use_session
from backend.clock import Clock
from backend.database import DatabasePath, transaction

router = APIRouter(prefix="/api")


class CurrentUser(BaseModel):
    role: Literal["admin"]


def current_user(
    response: Response, database_path: DatabasePath, clock: Clock, session_id: AdminSessionId
) -> CurrentUser:
    """Return the caller, or answer 401 when there is no valid session."""
    with transaction(database_path) as connection:
        if use_session(connection, session_id, clock()):
            set_session_cookie(response, session_id)
            return CurrentUser(role="admin")
    raise HTTPException(status_code=401)


@router.get("/me")
def read_current_user(user: Annotated[CurrentUser, Depends(current_user)]) -> CurrentUser:
    return user
