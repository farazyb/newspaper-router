from contextlib import suppress
from datetime import timedelta
from typing import Annotated

from fastapi import APIRouter, Cookie, Depends, Header, HTTPException, Request, Response
from pydantic import BaseModel

from backend.access.domain.admin_session import SESSION_LIFETIME
from backend.access.domain.current_user import CurrentUser
from backend.access.domain.device import DEVICE_SESSION_LIFETIME
from backend.access.domain.wrong_passwords import WrongPasswords
from backend.access.ports.admin_repository import AdminRepository
from backend.access.ports.device_repository import DeviceRepository
from backend.access.ports.invite_repository import InviteRepository
from backend.access.use_cases.find_admin import NoSessionError, find_admin
from backend.access.use_cases.find_driver import find_driver
from backend.access.use_cases.join import (
    InvalidLinkError,
    LinkAlreadyUsedError,
    LinkExpiredError,
    join,
)
from backend.access.use_cases.log_in import (
    LoginLimitReachedError,
    NoAdminPasswordError,
    WrongPasswordError,
    log_in,
)
from backend.access.use_cases.log_out import log_out
from backend.http import ClockDependency

ADMIN_COOKIE = "__Host-admin-session"
DEVICE_COOKIE = "__Host-session"

router = APIRouter(prefix="/api")


class Login(BaseModel):
    password: str


class JoinCode(BaseModel):
    code: str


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
InviteRepositoryDependency = Annotated[InviteRepository, Depends(get_invite_repository)]
DeviceRepositoryDependency = Annotated[DeviceRepository, Depends(get_device_repository)]
AdminSessionId = Annotated[str, Depends(get_admin_session_id)]
AdminSessionCookie = Annotated[str | None, Cookie(alias=ADMIN_COOKIE)]
DeviceSessionCookie = Annotated[str | None, Cookie(alias=DEVICE_COOKIE)]


def set_session_cookie(response: Response, name: str, session_id: str, lifetime: timedelta) -> None:
    response.set_cookie(
        name,
        session_id,
        max_age=int(lifetime.total_seconds()),
        secure=True,
        httponly=True,
        samesite="strict",
    )


def clear_admin_session_cookie(response: Response) -> None:
    response.delete_cookie(ADMIN_COOKIE, secure=True, httponly=True, samesite="strict")


def current_user(
    response: Response,
    admin_repository: AdminRepositoryDependency,
    device_repository: DeviceRepositoryDependency,
    clock: ClockDependency,
    admin_session_id: AdminSessionCookie = None,
    device_session_id: DeviceSessionCookie = None,
) -> CurrentUser:
    """Return the caller and extend their session, or answer 401 when there is no valid session.

    A valid admin session wins over a device session in the same browser.
    """
    now = clock()
    if admin_session_id is not None:
        with suppress(NoSessionError):
            user = find_admin(admin_session_id, admin_repository, now)
            set_session_cookie(response, ADMIN_COOKIE, admin_session_id, SESSION_LIFETIME)
            return user
    if device_session_id is not None:
        with suppress(NoSessionError):
            user = find_driver(device_session_id, device_repository, now)
            set_session_cookie(response, DEVICE_COOKIE, device_session_id, DEVICE_SESSION_LIFETIME)
            return user
    raise HTTPException(status_code=401)


CurrentUserDependency = Annotated[CurrentUser, Depends(current_user)]


def admin_user(user: CurrentUserDependency) -> CurrentUser:
    """Return the current user when it is the admin, or answer 403."""
    if user.role != "admin":
        raise HTTPException(status_code=403)
    return user


@router.get("/me", response_model_exclude_none=True)
def read_current_user(user: CurrentUserDependency) -> CurrentUser:
    return user


@router.post("/join", status_code=204)
def join_as_driver(
    join_code: JoinCode,
    response: Response,
    invite_repository: InviteRepositoryDependency,
    device_repository: DeviceRepositoryDependency,
    clock: ClockDependency,
    user_agent: Annotated[str, Header()] = "",
) -> None:
    try:
        session_id = join(join_code.code, user_agent, invite_repository, device_repository, clock())
    except InvalidLinkError:
        raise HTTPException(
            status_code=404, detail="Link not valid. Ask your admin for a new link."
        ) from None
    except LinkAlreadyUsedError:
        raise HTTPException(
            status_code=409, detail="Link already used. Ask your admin for a new link."
        ) from None
    except LinkExpiredError:
        raise HTTPException(
            status_code=410, detail="Link expired. Ask your admin for a new link."
        ) from None
    set_session_cookie(response, DEVICE_COOKIE, session_id, DEVICE_SESSION_LIFETIME)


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
    set_session_cookie(response, ADMIN_COOKIE, session_id, SESSION_LIFETIME)


@router.post("/admin/logout", status_code=204, dependencies=[Depends(admin_user)])
def log_out_admin(
    admin_repository: AdminRepositoryDependency, session_id: AdminSessionId
) -> Response:
    log_out(session_id, admin_repository)
    response = Response(status_code=204)
    clear_admin_session_cookie(response)
    return response
