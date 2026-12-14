import os
from typing import Annotated

from fastapi import Header

from backend.api_error import ApiError, ApiErrorBody
from backend.http import MinAppVersionDependency

APP_TOO_OLD_RESPONSE: dict[int | str, dict[str, object]] = {
    426: {
        "description": "The driver app is older than `MIN_APP_VERSION`: install the new app.",
        "model": ApiErrorBody,
    }
}


def check_app_version(
    min_app_version: MinAppVersionDependency,
    x_app_version: Annotated[
        str | None, Header(description="`versionCode` of the driver app; the browser sends none.")
    ] = None,
) -> None:
    """Refuse a call from a driver app below the minimum version; calls without a version pass."""
    if min_app_version == 0 or x_app_version is None:
        return
    app_version = whole_number(x_app_version)
    if app_version is None or app_version < min_app_version:
        raise ApiError(
            426, "app_too_old", "This app version is below the minimum the server accepts."
        )


def min_app_version_from_env() -> int:
    """Return `MIN_APP_VERSION` as a whole number; unset, empty or `0` turns the check off."""
    value = os.environ.get("MIN_APP_VERSION") or "0"
    min_app_version = whole_number(value)
    if min_app_version is None:
        raise ValueError(f"MIN_APP_VERSION must be a whole number, got {value!r}")
    return min_app_version


def whole_number(text: str) -> int | None:
    """Return `text` as a whole number, or `None` when it is not one (signs and dots included)."""
    return int(text) if text.isdecimal() else None
