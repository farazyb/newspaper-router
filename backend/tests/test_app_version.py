from pathlib import Path

import pytest
from backend.app_version import min_app_version_from_env
from backend.main import create_app
from fastapi.testclient import TestClient


def health_status(database_path: Path, min_app_version: int, headers: dict[str, str]) -> int:
    client = TestClient(create_app(database_path=database_path, min_app_version=min_app_version))
    return client.get("/api/health", headers=headers).status_code


def test_an_app_below_the_minimum_version_is_told_it_is_too_old(database_path: Path) -> None:
    client = TestClient(create_app(database_path=database_path, min_app_version=5))

    response = client.get("/api/health", headers={"X-App-Version": "4"})

    assert response.status_code == 426
    assert response.json() == {
        "status": 426,
        "code": "app_too_old",
        "detail": "This app version is below the minimum the server accepts.",
    }


def test_an_app_at_the_minimum_version_is_served(database_path: Path) -> None:
    assert health_status(database_path, 5, {"X-App-Version": "5"}) == 200


def test_a_call_without_an_app_version_is_not_checked(database_path: Path) -> None:
    assert health_status(database_path, 5, {}) == 200


def test_no_app_version_is_checked_when_the_minimum_is_zero(database_path: Path) -> None:
    assert health_status(database_path, 0, {"X-App-Version": "abc"}) == 200


@pytest.mark.parametrize("app_version", ["", "abc", "4.5"])
def test_an_app_version_that_is_not_a_whole_number_is_too_old(
    database_path: Path, app_version: str
) -> None:
    assert health_status(database_path, 5, {"X-App-Version": app_version}) == 426


def test_the_api_description_names_the_app_version_header_and_the_too_old_answer(
    database_path: Path,
) -> None:
    operation = create_app(database_path=database_path).openapi()["paths"]["/api/health"]["get"]

    parameters = [(parameter["name"], parameter["in"]) for parameter in operation["parameters"]]
    assert ("x-app-version", "header") in parameters
    assert "426" in operation["responses"]


def test_the_minimum_app_version_is_zero_when_not_set(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.delenv("MIN_APP_VERSION", raising=False)

    assert min_app_version_from_env() == 0


def test_the_minimum_app_version_is_zero_when_empty(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.setenv("MIN_APP_VERSION", "")

    assert min_app_version_from_env() == 0


def test_a_minimum_app_version_that_is_not_a_whole_number_stops_the_server(
    monkeypatch: pytest.MonkeyPatch,
) -> None:
    monkeypatch.setenv("MIN_APP_VERSION", "abc")

    with pytest.raises(ValueError, match="MIN_APP_VERSION must be a whole number"):
        min_app_version_from_env()
