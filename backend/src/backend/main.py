from collections.abc import Callable

from agent.health import check_health
from fastapi import FastAPI


def create_app(check_agent: Callable[[], str] = check_health) -> FastAPI:
    return FastAPI()
