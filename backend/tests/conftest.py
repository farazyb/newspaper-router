from collections.abc import Callable, Iterator
from datetime import UTC, datetime, timedelta
from pathlib import Path

import pytest
from backend.access.adapters.cli import main
from backend.access.adapters.http import get_admin_repository
from backend.access.adapters.sqlite_admin_repository import SqliteAdminRepository
from backend.access.domain.admin_session import AdminSession
from backend.access.ports.admin_repository import AdminRepository
from backend.database import migrate
from backend.drivers.adapters.http import get_driver_repository
from backend.drivers.adapters.sqlite_driver_repository import SqliteDriverRepository
from backend.drivers.domain.driver import Driver
from backend.drivers.domain.invite import Invite
from backend.drivers.ports.driver_repository import DriverRepository
from backend.main import create_app
from fastapi.testclient import TestClient


class FakeClock:
    def __init__(self) -> None:
        self.now = datetime(2026, 12, 7, 9, 0, tzinfo=UTC)

    def __call__(self) -> datetime:
        return self.now

    def advance(self, delta: timedelta) -> None:
        self.now += delta


class MemoryAdminRepository:
    """Admin repository kept in memory."""

    def __init__(self) -> None:
        self.password_hash: str | None = None
        self.sessions: dict[str, AdminSession] = {}

    def read_password_hash(self) -> str | None:
        return self.password_hash

    def replace_password_hash(self, password_hash: str) -> None:
        self.password_hash = password_hash
        self.sessions.clear()

    def read_session(self, session_hash: str) -> AdminSession | None:
        return self.sessions.get(session_hash)

    def save_session(self, session: AdminSession) -> None:
        self.sessions[session.session_hash] = session

    def delete_session(self, session_hash: str) -> None:
        self.sessions.pop(session_hash, None)


@pytest.fixture
def database_path(tmp_path: Path) -> Path:
    return tmp_path / "app.db"


@pytest.fixture
def clock() -> FakeClock:
    return FakeClock()


class MemoryDriverRepository:
    """Driver repository kept in memory."""

    def __init__(self) -> None:
        self.drivers: list[Driver] = []

    def create_driver(self, name: str, invite: Invite) -> Driver:
        driver = Driver(code=f"D{len(self.drivers) + 1:03d}", name=name)
        self.drivers.append(driver)
        return driver

    def list_drivers(self) -> list[Driver]:
        return list(self.drivers)


@pytest.fixture(params=["sqlite", "memory"])
def storage(request: pytest.FixtureRequest, database_path: Path) -> str:
    if request.param == "sqlite":
        migrate(database_path)
    return request.param


@pytest.fixture
def admin_repository(storage: str, database_path: Path) -> AdminRepository:
    if storage == "memory":
        return MemoryAdminRepository()
    return SqliteAdminRepository(database_path)


@pytest.fixture
def driver_repository(storage: str, database_path: Path) -> DriverRepository:
    if storage == "memory":
        return MemoryDriverRepository()
    return SqliteDriverRepository(database_path)


@pytest.fixture
def client(
    database_path: Path,
    clock: FakeClock,
    admin_repository: AdminRepository,
    driver_repository: DriverRepository,
) -> Iterator[TestClient]:
    app = create_app(database_path=database_path, clock=clock)
    app.dependency_overrides[get_admin_repository] = lambda: admin_repository
    app.dependency_overrides[get_driver_repository] = lambda: driver_repository
    with TestClient(app, base_url="https://testserver") as client:
        yield client


@pytest.fixture
def set_admin_password(admin_repository: AdminRepository) -> Callable[[str], None]:
    def set_password(password: str) -> None:
        main(prompt=lambda label: password, admin_repository=admin_repository)

    return set_password


@pytest.fixture
def logged_in_client(client: TestClient, set_admin_password: Callable[[str], None]) -> TestClient:
    set_admin_password("secret")
    client.post("/api/admin/login", json={"password": "secret"})
    return client
