import os
from collections.abc import Callable
from pathlib import Path
from typing import Literal

from agent.health import check_health
from fastapi import FastAPI
from fastapi.staticfiles import StaticFiles
from pydantic import BaseModel


class Health(BaseModel):
    backend: Literal["ok"]
    agent: str


def create_app(
    check_agent: Callable[[], str] = check_health, frontend_dist: Path | None = None
) -> FastAPI:
    """Create the API app; serve the built frontend from `frontend_dist` when given."""
    app = FastAPI()

    @app.get("/api/health")
    def read_health() -> Health:
        return Health(backend="ok", agent=check_agent())

    if frontend_dist is not None:
        app.mount("/", StaticFiles(directory=frontend_dist, html=True))

    return app


def frontend_dist_from_env() -> Path | None:
    frontend_dist = os.environ.get("FRONTEND_DIST")
    return Path(frontend_dist) if frontend_dist else None


app = create_app(frontend_dist=frontend_dist_from_env())
