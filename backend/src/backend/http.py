from typing import Annotated

from fastapi import Depends, Request

from backend.clock import Clock


def get_clock(request: Request) -> Clock:
    return request.app.state.clock


ClockDependency = Annotated[Clock, Depends(get_clock)]


def get_min_app_version(request: Request) -> int:
    return request.app.state.min_app_version


MinAppVersionDependency = Annotated[int, Depends(get_min_app_version)]
