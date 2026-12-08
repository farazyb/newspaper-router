from collections.abc import Callable, Iterator
from datetime import UTC, datetime, timedelta
from pathlib import Path

import pytest
from backend.access.adapters.cli import main
from backend.access.adapters.http import (
    get_admin_repository,
    get_device_repository,
    get_invite_repository,
)
from backend.access.adapters.sqlite_admin_repository import SqliteAdminRepository
from backend.access.adapters.sqlite_device_repository import SqliteDeviceRepository
from backend.access.adapters.sqlite_invite_repository import SqliteInviteRepository
from backend.access.domain.admin_session import AdminSession
from backend.access.domain.device import Device
from backend.access.domain.join_invite import JoinInvite
from backend.access.ports.admin_repository import AdminRepository
from backend.access.ports.device_repository import DeviceRepository
from backend.access.ports.invite_repository import InviteRepository
from backend.database import migrate
from backend.drivers.adapters.http import get_driver_repository
from backend.drivers.adapters.sqlite_driver_repository import SqliteDriverRepository
from backend.drivers.domain.driver import Driver
from backend.drivers.domain.invite import Invite
from backend.drivers.ports.driver_repository import DriverRepository
from backend.main import create_app
from fastapi import FastAPI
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


class MemoryDriverRepository:
    """Driver repository kept in memory; its invites are shared with `MemoryInviteRepository`."""

    def __init__(self) -> None:
        self.drivers: list[Driver] = []
        self.invites: dict[str, JoinInvite] = {}

    def create_driver(self, name: str, invite: Invite) -> Driver:
        driver = Driver(code=f"D{len(self.drivers) + 1:03d}", name=name)
        self.drivers.append(driver)
        self.invites[invite.code_hash] = JoinInvite(
            driver_id=len(self.drivers),
            driver_code=driver.code,
            expires=invite.expires,
            is_used=False,
            is_driver_revoked=False,
        )
        return driver

    def list_drivers(self) -> list[Driver]:
        return list(self.drivers)


class MemoryInviteRepository:
    """Invite repository kept in memory."""

    def __init__(self, invites: dict[str, JoinInvite]) -> None:
        self.invites = invites

    def read_invite(self, code_hash: str) -> JoinInvite | None:
        return self.invites.get(code_hash)

    def mark_used(self, code_hash: str) -> None:
        self.invites[code_hash] = self.invites[code_hash].model_copy(update={"is_used": True})


class MemoryDeviceRepository:
    """Device repository kept in memory."""

    def __init__(self) -> None:
        self.devices: dict[str, Device] = {}

    def add_device(self, device: Device) -> None:
        self.devices[device.session_hash] = device

    def read_device(self, session_hash: str) -> Device | None:
        return self.devices.get(session_hash)

    def update_last_seen(self, session_hash: str, last_seen: datetime) -> None:
        device = self.devices[session_hash]
        self.devices[session_hash] = device.model_copy(update={"last_seen": last_seen})


@pytest.fixture
def database_path(tmp_path: Path) -> Path:
    return tmp_path / "app.db"


@pytest.fixture
def clock() -> FakeClock:
    return FakeClock()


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
def memory_driver_repository() -> MemoryDriverRepository:
    return MemoryDriverRepository()


@pytest.fixture
def driver_repository(
    storage: str, database_path: Path, memory_driver_repository: MemoryDriverRepository
) -> DriverRepository:
    if storage == "memory":
        return memory_driver_repository
    return SqliteDriverRepository(database_path)


@pytest.fixture
def invite_repository(
    storage: str, database_path: Path, memory_driver_repository: MemoryDriverRepository
) -> InviteRepository:
    if storage == "memory":
        return MemoryInviteRepository(memory_driver_repository.invites)
    return SqliteInviteRepository(database_path)


@pytest.fixture
def device_repository(storage: str, database_path: Path) -> DeviceRepository:
    if storage == "memory":
        return MemoryDeviceRepository()
    return SqliteDeviceRepository(database_path)


@pytest.fixture
def app(
    database_path: Path,
    clock: FakeClock,
    admin_repository: AdminRepository,
    driver_repository: DriverRepository,
    invite_repository: InviteRepository,
    device_repository: DeviceRepository,
) -> FastAPI:
    app = create_app(database_path=database_path, clock=clock)
    app.dependency_overrides[get_admin_repository] = lambda: admin_repository
    app.dependency_overrides[get_driver_repository] = lambda: driver_repository
    app.dependency_overrides[get_invite_repository] = lambda: invite_repository
    app.dependency_overrides[get_device_repository] = lambda: device_repository
    return app


@pytest.fixture
def client(app: FastAPI) -> Iterator[TestClient]:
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
