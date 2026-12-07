from collections.abc import Callable, Iterator
from datetime import UTC, datetime, timedelta
from pathlib import Path

import pytest
from backend.admin_password import main
from backend.main import create_app
from fastapi.testclient import TestClient


class FakeClock:
    def __init__(self) -> None:
        self.now = datetime(2026, 12, 7, 9, 0, tzinfo=UTC)

    def __call__(self) -> datetime:
        return self.now

    def advance(self, delta: timedelta) -> None:
        self.now += delta


@pytest.fixture
def database_path(tmp_path: Path) -> Path:
    return tmp_path / "app.db"


@pytest.fixture
def clock() -> FakeClock:
    return FakeClock()


@pytest.fixture
def client(database_path: Path, clock: FakeClock) -> Iterator[TestClient]:
    app = create_app(database_path=database_path, clock=clock)
    with TestClient(app, base_url="https://testserver") as client:
        yield client


@pytest.fixture
def set_admin_password(database_path: Path) -> Callable[[str], None]:
    def set_password(password: str) -> None:
        main(prompt=lambda label: password, database_path=database_path)

    return set_password


@pytest.fixture
def logged_in_client(client: TestClient, set_admin_password: Callable[[str], None]) -> TestClient:
    set_admin_password("secret")
    client.post("/api/admin/login", json={"password": "secret"})
    return client
