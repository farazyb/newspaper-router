from typing import Annotated

from fastapi import APIRouter, Cookie, Depends, HTTPException, Request, Response
from pydantic import BaseModel

from backend.access.domain.admin_session import SESSION_LIFETIME
from backend.access.domain.current_user import CurrentUser
from backend.access.domain.wrong_passwords import WrongPasswords
from backend.access.ports.admin_repository import AdminRepository
from backend.access.ports.device_repository import DeviceRepository
from backend.access.ports.invite_repository import InviteRepository
from backend.access.use_cases.find_current_user import NoSessionError, find_current_user
from backend.access.use_cases.log_in import (
    LoginLimitReachedError,
    NoAdminPasswordError,
    WrongPasswordError,
    log_in,
)
from backend.access.use_cases.log_out import log_out
from backend.http import ClockDependency

ADMIN_COOKIE = "__Host-admin-session"

router = APIRouter(prefix="/api")


class Login(BaseModel):
    password: str


def get_admin_repository(request: Request) -> AdminRepository:
    return request.app.state.admin_repository


def get_wrong_passwords(request: Request) -> WrongPasswords:
    return request.app.state.wrong_passwords


def get_invite_repository(request: Request) -> InviteRepository:
    return request.app.state.invite_repository


def get_device_repository(request: Request) -> DeviceRepository:
    return request.app.state.device_repository


def get_admin_session_id(
    admin_session: Annotated[str | None, Cookie(alias=ADMIN_COOKIE)] = None,
) -> str:
    if admin_session is None:
        raise HTTPException(status_code=401)
    return admin_session


AdminRepositoryDependency = Annotated[AdminRepository, Depends(get_admin_repository)]
WrongPasswordsDependency = Annotated[WrongPasswords, Depends(get_wrong_passwords)]
AdminSessionId = Annotated[str, Depends(get_admin_session_id)]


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


def current_user(
    response: Response,
    admin_repository: AdminRepositoryDependency,
    clock: ClockDependency,
    session_id: AdminSessionId,
) -> CurrentUser:
    """Return the caller and extend their session, or answer 401 when there is no valid session."""
    try:
        user = find_current_user(session_id, admin_repository, clock())
    except NoSessionError:
        raise HTTPException(status_code=401) from None
    set_session_cookie(response, session_id)
    return user


@router.get("/me")
def read_current_user(user: Annotated[CurrentUser, Depends(current_user)]) -> CurrentUser:
    return user


@router.post("/admin/login", status_code=204)
def log_in_admin(
    login: Login,
    response: Response,
    admin_repository: AdminRepositoryDependency,
    clock: ClockDependency,
    wrong_passwords: WrongPasswordsDependency,
) -> None:
    try:
        session_id = log_in(login.password, admin_repository, wrong_passwords, clock())
    except LoginLimitReachedError:
        raise HTTPException(
            status_code=429,
            detail="Too many wrong passwords. Wait up to 15 minutes and try again.",
        ) from None
    except NoAdminPasswordError:
        raise HTTPException(
            status_code=409,
            detail="No admin password is set. Run admin-password in the pod terminal.",
        ) from None
    except WrongPasswordError:
        raise HTTPException(status_code=401, detail="Wrong password.") from None
    set_session_cookie(response, session_id)


@router.post("/admin/logout", status_code=204, dependencies=[Depends(current_user)])
def log_out_admin(
    admin_repository: AdminRepositoryDependency, session_id: AdminSessionId
) -> Response:
    log_out(session_id, admin_repository)
    response = Response(status_code=204)
    clear_session_cookie(response)
    return response
