from typing import Annotated

from fastapi import Depends, Request

from backend.clock import Clock


def get_clock(request: Request) -> Clock:
    return request.app.state.clock


ClockDependency = Annotated[Clock, Depends(get_clock)]
