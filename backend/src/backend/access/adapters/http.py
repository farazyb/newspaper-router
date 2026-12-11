from datetime import datetime, timedelta
from typing import Annotated

from fastapi import APIRouter, Cookie, Depends, Header, Request, Response
from fastapi.requests import HTTPConnection
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from fastapi.security.utils import get_authorization_scheme_param
from pydantic import BaseModel

from backend.access.domain.admin_session import SESSION_LIFETIME
from backend.access.domain.current_user import AdminUser, CurrentUser
from backend.access.domain.device_session import DEVICE_SESSION_LIFETIME
from backend.access.domain.wrong_passwords import WrongPasswords
from backend.access.ports.admin_repository import AdminRepository
from backend.access.ports.device_repository import DeviceRepository
from backend.access.ports.invite_repository import InviteRepository
from backend.access.use_cases.find_current_user import NoSessionError, find_current_user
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
from backend.api_error import ApiError
from backend.http import ClockDependency

ADMIN_COOKIE = "__Host-admin-session"
DEVICE_COOKIE = "__Host-session"

router = APIRouter(prefix="/api")


class Login(BaseModel):
    password: str


class JoinCode(BaseModel):
    code: str


class AppDeviceSession(BaseModel):
    """Device session the driver app keeps and sends as `Authorization: Bearer` on every call."""

    device_session: str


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
        raise make_not_signed_in_error()
    return admin_session


def make_not_signed_in_error() -> ApiError:
    return ApiError(401, "not_signed_in", "No valid session. Sign in or join first.")


AdminRepositoryDependency = Annotated[AdminRepository, Depends(get_admin_repository)]
WrongPasswordsDependency = Annotated[WrongPasswords, Depends(get_wrong_passwords)]
InviteRepositoryDependency = Annotated[InviteRepository, Depends(get_invite_repository)]
DeviceRepositoryDependency = Annotated[DeviceRepository, Depends(get_device_repository)]
AdminSessionId = Annotated[str, Depends(get_admin_session_id)]


class DeviceSessionBearer(HTTPBearer):
    """`Authorization: Bearer <device session>` of the driver app; an empty token still counts."""

    async def __call__(self, request: HTTPConnection) -> HTTPAuthorizationCredentials | None:
        scheme, credentials = get_authorization_scheme_param(request.headers.get("Authorization"))
        if scheme.lower() != "bearer":
            return None
        return HTTPAuthorizationCredentials(scheme=scheme, credentials=credentials)


BearerDependency = Annotated[
    HTTPAuthorizationCredentials | None,
    Depends(
        DeviceSessionBearer(
            auto_error=False,
            description="Device session of the driver app, from `POST /api/app/join`.",
        )
    ),
]

SESSION_COOKIES = {
    "admin": (ADMIN_COOKIE, SESSION_LIFETIME),
    "driver": (DEVICE_COOKIE, DEVICE_SESSION_LIFETIME),
}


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
    request: Request,
    response: Response,
    admin_repository: AdminRepositoryDependency,
    device_repository: DeviceRepositoryDependency,
    clock: ClockDependency,
    bearer: BearerDependency,
) -> CurrentUser:
    """Return the caller, or answer 401 without a valid session.

    A bearer device session wins over cookies, even when it is not valid.
    A cookie session gets its cookie renewed.
    """
    if bearer is None:
        admin_session_id = request.cookies.get(ADMIN_COOKIE)
        device_session_id = request.cookies.get(DEVICE_COOKIE)
    else:
        admin_session_id, device_session_id = None, bearer.credentials
    try:
        user = find_current_user(
            admin_session_id, device_session_id, admin_repository, device_repository, clock()
        )
    except NoSessionError:
        raise make_not_signed_in_error() from None
    if bearer is None:
        cookie_name, lifetime = SESSION_COOKIES[user.role]
        set_session_cookie(response, cookie_name, request.cookies[cookie_name], lifetime)
    return user


CurrentUserDependency = Annotated[CurrentUser, Depends(current_user)]


def admin_user(user: CurrentUserDependency) -> CurrentUser:
    """Return the current user when it is the admin, or answer 403."""
    if not isinstance(user, AdminUser):
        raise ApiError(403, "admin_only", "Only the admin may do this.")
    return user


@router.get("/me")
def read_current_user(user: CurrentUserDependency) -> CurrentUser:
    """Return who is calling: the admin, or a driver with their driver code."""
    return user


@router.post("/join", status_code=204)
def join_as_driver(
    join_code: JoinCode,
    response: Response,
    invite_repository: InviteRepositoryDependency,
    clock: ClockDependency,
    user_agent: Annotated[str, Header()],
) -> None:
    """Swap a one-time invite code for a device session cookie on this browser."""
    session_id = join_or_refuse(join_code.code, user_agent, invite_repository, clock())
    set_session_cookie(response, DEVICE_COOKIE, session_id, DEVICE_SESSION_LIFETIME)


@router.post("/app/join")
def join_from_app(
    join_code: JoinCode,
    invite_repository: InviteRepositoryDependency,
    clock: ClockDependency,
    user_agent: Annotated[str, Header()],
) -> AppDeviceSession:
    """Swap a one-time invite code for a device session the driver app sends as a bearer token."""
    session_id = join_or_refuse(join_code.code, user_agent, invite_repository, clock())
    return AppDeviceSession(device_session=session_id)


def join_or_refuse(
    invite_code: str, user_agent: str, invite_repository: InviteRepository, now: datetime
) -> str:
    """Join with the invite code and return the device session id, or raise its ApiError."""
    try:
        return join(invite_code, user_agent, invite_repository, now)
    except InvalidLinkError:
        raise ApiError(
            404, "link_invalid", "Link not valid. Ask your admin for a new link."
        ) from None
    except LinkAlreadyUsedError:
        raise ApiError(
            409, "link_used", "Link already used. Ask your admin for a new link."
        ) from None
    except LinkExpiredError:
        raise ApiError(
            410, "link_expired", "Link expired. Ask your admin for a new link."
        ) from None


@router.post("/admin/login", status_code=204)
def log_in_admin(
    login: Login,
    response: Response,
    admin_repository: AdminRepositoryDependency,
    clock: ClockDependency,
    wrong_passwords: WrongPasswordsDependency,
) -> None:
    """Check the admin password and set an admin session cookie."""
    try:
        session_id = log_in(login.password, admin_repository, wrong_passwords, clock())
    except LoginLimitReachedError:
        raise ApiError(
            429,
            "too_many_attempts",
            "Too many wrong passwords. Wait up to 15 minutes and try again.",
        ) from None
    except NoAdminPasswordError:
        raise ApiError(
            409,
            "no_admin_password",
            "No admin password is set. Run admin-password in the pod terminal.",
        ) from None
    except WrongPasswordError:
        raise ApiError(401, "wrong_password", "Wrong password.") from None
    set_session_cookie(response, ADMIN_COOKIE, session_id, SESSION_LIFETIME)


@router.post("/admin/logout", status_code=204, dependencies=[Depends(admin_user)])
def log_out_admin(
    admin_repository: AdminRepositoryDependency, session_id: AdminSessionId
) -> Response:
    """End this admin session and clear its cookie."""
    log_out(session_id, admin_repository)
    response = Response(status_code=204)
    clear_admin_session_cookie(response)
    return response
