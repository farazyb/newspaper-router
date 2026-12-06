from collections.abc import Callable
from pathlib import Path
from typing import Literal

from agent.health import check_health
from fastapi import FastAPI
from pydantic import BaseModel


class Health(BaseModel):
    backend: Literal["ok"]
    agent: str


def create_app(
    check_agent: Callable[[], str] = check_health, frontend_dist: Path | None = None
) -> FastAPI:
    """Create the API app; `check_agent` reports whether the agent runs."""
    app = FastAPI()

    @app.get("/api/health")
    def read_health() -> Health:
        return Health(backend="ok", agent=check_agent())

    return app
