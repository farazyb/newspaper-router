import asyncio
import os
from collections.abc import AsyncGenerator, Callable
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Literal

from agent.health import check_health
from fastapi import Depends, FastAPI
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel
from starlette.exceptions import HTTPException
from starlette.responses import Response
from starlette.types import Scope

from backend.access.adapters.http import router as access_router
from backend.access.adapters.sqlite_admin_repository import SqliteAdminRepository
from backend.access.adapters.sqlite_device_repository import SqliteDeviceRepository
from backend.access.adapters.sqlite_invite_repository import SqliteInviteRepository
from backend.access.domain.wrong_passwords import WrongPasswords
from backend.api_error import ERROR_RESPONSES, ApiError, add_error_handlers
from backend.app_version import (
    APP_TOO_OLD_RESPONSE,
    check_app_version,
    min_app_version_from_env,
)
from backend.clock import Clock, utc_now
from backend.database import database_path_from_env, migrate
from backend.days.adapters.http import router as days_router
from backend.days.adapters.pdok_address_register import PdokAddressRegister
from backend.days.adapters.sqlite_day_repository import SqliteDayRepository
from backend.drivers.adapters.http import router as drivers_router
from backend.drivers.adapters.sqlite_driver_repository import SqliteDriverRepository

PDOK_URL = "https://api.pdok.nl/bzk/locatieserver/search/v3_1"


class SinglePageApp(StaticFiles):
    """Static files that fall back to `index.html` for unknown paths."""

    async def get_response(self, path: str, scope: Scope) -> Response:
        try:
            return await super().get_response(path, scope)
        except HTTPException as error:
            if error.status_code != 404:
                raise
            return await super().get_response("index.html", scope)


class Health(BaseModel):
    backend: Literal["ok"]
    agent: str


def create_app(
    database_path: Path,
    check_agent: Callable[[], str] = check_health,
    agent_timeout_seconds: float = 2,
    frontend_dist: Path | None = None,
    clock: Clock = utc_now,
    min_app_version: int = 0,
    pdok_url: str = PDOK_URL,
) -> FastAPI:
    """Create the API app; serve the built frontend from `frontend_dist` when given."""

    @asynccontextmanager
    async def migrate_on_start(app: FastAPI) -> AsyncGenerator[None]:
        migrate(database_path)
        yield

    app = FastAPI(
        lifespan=migrate_on_start,
        responses={**ERROR_RESPONSES, **APP_TOO_OLD_RESPONSE},
        dependencies=[Depends(check_app_version)],
    )
    app.state.min_app_version = min_app_version
    app.state.admin_repository = SqliteAdminRepository(database_path)
    app.state.driver_repository = SqliteDriverRepository(database_path)
    app.state.invite_repository = SqliteInviteRepository(database_path)
    app.state.device_repository = SqliteDeviceRepository(database_path)
    app.state.day_repository = SqliteDayRepository(database_path)
    app.state.address_register = PdokAddressRegister(pdok_url)
    app.state.clock = clock
    app.state.wrong_passwords = WrongPasswords()
    add_error_handlers(app)

    @app.get("/api/health")
    async def read_health() -> Health:
        """Report that the backend is up and whether the agent answers within the timeout."""
        try:
            agent = await asyncio.wait_for(asyncio.to_thread(check_agent), agent_timeout_seconds)
        except Exception:
            agent = "down"
        return Health(backend="ok", agent=agent)

    app.include_router(access_router)
    app.include_router(drivers_router)
    app.include_router(days_router)

    @app.api_route(
        "/api/{path:path}",
        methods=["GET", "POST", "PUT", "PATCH", "DELETE"],
        include_in_schema=False,
    )
    def reject_unknown_api_path(path: str) -> None:
        """Answer 404 for an `/api` path no route serves, instead of the frontend page."""
        raise ApiError(404, "not_found", "Not Found")

    if frontend_dist is not None:
        app.mount("/", SinglePageApp(directory=frontend_dist, html=True))

    return app


def frontend_dist_from_env() -> Path | None:
    frontend_dist = os.environ.get("FRONTEND_DIST")
    return Path(frontend_dist) if frontend_dist else None


def pdok_url_from_env() -> str:
    """Return the PDOK Locatieserver search URL from `PDOK_URL`, or the public one."""
    return os.environ.get("PDOK_URL", PDOK_URL)


app = create_app(
    pdok_url=pdok_url_from_env(),
    database_path=database_path_from_env(),
    frontend_dist=frontend_dist_from_env(),
    min_app_version=min_app_version_from_env(),
)
