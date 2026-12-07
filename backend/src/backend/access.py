import hashlib
import secrets
from datetime import datetime, timedelta
from typing import Annotated, Literal

from fastapi import APIRouter, Cookie, Depends, HTTPException, Response
from pydantic import BaseModel

from backend.admin_repository import AdminRepository, AdminRepositoryDependency, AdminSession
from backend.clock import Clock

ADMIN_COOKIE = "__Host-admin-session"
SESSION_LIFETIME = timedelta(days=30)

router = APIRouter(prefix="/api")


class CurrentUser(BaseModel):
    role: Literal["admin"]


def get_admin_session_id(
    admin_session: Annotated[str | None, Cookie(alias=ADMIN_COOKIE)] = None,
) -> str:
    if admin_session is None:
        raise HTTPException(status_code=401)
    return admin_session


AdminSessionId = Annotated[str, Depends(get_admin_session_id)]


def hash_session_id(session_id: str) -> str:
    return hashlib.sha256(session_id.encode()).hexdigest()


def set_session_cookie(response: Response, session_id: str) -> None:
    response.set_cookie(
        ADMIN_COOKIE,
        session_id,
        max_age=int(SESSION_LIFETIME.total_seconds()),
        secure=True,
        httponly=True,
        samesite="strict",
    )


def clear_session_cookie(response: Response) -> None:
    response.delete_cookie(ADMIN_COOKIE, secure=True, httponly=True, samesite="strict")


def start_admin_session(admin_repository: AdminRepository, now: datetime) -> str:
    """Store a new admin session and return its id for the cookie."""
    session_id = secrets.token_urlsafe(32)
    admin_repository.save_session(
        AdminSession(session_hash=hash_session_id(session_id), created=now, last_seen=now)
    )
    return session_id


def current_user(
    response: Response,
    admin_repository: AdminRepositoryDependency,
    clock: Clock,
    session_id: AdminSessionId,
) -> CurrentUser:
    """Return the caller and extend their session, or answer 401 when there is no valid session."""
    session = admin_repository.read_session(hash_session_id(session_id))
    now = clock()
    if session is None or now - session.last_seen >= SESSION_LIFETIME:
        raise HTTPException(status_code=401)
    admin_repository.save_session(session.model_copy(update={"last_seen": now}))
    set_session_cookie(response, session_id)
    return CurrentUser(role="admin")


@router.get("/me")
def read_current_user(user: Annotated[CurrentUser, Depends(current_user)]) -> CurrentUser:
    return user
