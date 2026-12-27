import re
from collections.abc import Callable, Iterator
from dataclasses import dataclass
from datetime import UTC, date, datetime, timedelta
from pathlib import Path
from threading import Barrier
from typing import Any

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
from backend.access.domain.current_user import DriverUser
from backend.access.domain.device import Device
from backend.access.domain.device_session import DeviceSession
from backend.access.domain.join_invite import JoinInvite
from backend.access.ports.admin_repository import AdminRepository
from backend.access.ports.device_repository import DeviceRepository
from backend.access.ports.invite_repository import InviteRepository
from backend.database import migrate
from backend.days.adapters.http import get_address_register, get_day_repository
from backend.days.adapters.sqlite_day_repository import SqliteDayRepository
from backend.days.domain.address_register_unavailable_error import AddressRegisterUnavailableError
from backend.days.domain.day import Day
from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.domain.house_number import HouseNumber, read_house_number
from backend.days.domain.register_address import RegisterAddress
from backend.days.domain.register_district import RegisterDistrict
from backend.days.domain.route_list import RouteList
from backend.days.domain.stop import Stop
from backend.days.ports.day_repository import DayRepository
from backend.drivers.adapters.http import get_driver_repository
from backend.drivers.adapters.sqlite_driver_repository import SqliteDriverRepository
from backend.drivers.domain.driver import Driver
from backend.drivers.domain.driver_overview import DriverOverview
from backend.drivers.domain.invite import Invite
from backend.drivers.domain.joined_device import JoinedDevice
from backend.drivers.domain.usage import Usage
from backend.drivers.ports.driver_repository import DriverRepository
from backend.main import create_app
from fastapi import FastAPI
from fastapi.testclient import TestClient
from pdok_addresses import (
    RECORDED_ADDRESS_SEARCHES,
    RECORDED_DISTRICT_SEARCHES,
    RECORDED_SUGGESTION_SEARCHES,
)

INVITE_LINK = re.compile(r"https://testserver/join#(?P<code>[A-Za-z0-9_-]{22,})")
PDF = {"Content-Type": "application/pdf"}


def open_on_phone(app: FastAPI) -> TestClient:
    """Return a client with its own cookies, like a second browser."""
    return TestClient(app, base_url="https://testserver")


def invite_code(invite_link: str) -> str:
    return invite_link.split("#")[1]


def device_ids(admin: TestClient) -> list[int]:
    return [device["id"] for device in admin.get("/api/admin/drivers").json()[0]["devices"]]


def create_invite_code(admin: TestClient, name: str) -> str:
    """Create a driver as the logged-in `admin` and return the code of its invite link."""
    response = admin.post("/api/admin/drivers", json={"name": name})
    return invite_code(response.json()["invite_link"])


def share(phone: TestClient, pdf: bytes) -> tuple[int, dict[str, Any]]:
    response = phone.post("/api/days", content=pdf, headers=PDF)
    return response.status_code, response.json()


def join_phone(app: FastAPI, admin: TestClient, name: str) -> TestClient:
    phone = open_on_phone(app)
    phone.post("/api/join", json={"code": create_invite_code(admin, name)})
    return phone


def join_from_app(phone: TestClient, invite_code: str) -> str:
    """Join `phone` through the driver app route and return the device session the app keeps."""
    return phone.post("/api/app/join", json={"code": invite_code}).json()["device_session"]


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


@dataclass
class MemoryDriver:
    code: str
    name: str
    is_revoked: bool = False


@dataclass
class MemoryDevice:
    id: int
    device: Device


@dataclass
class MemoryInvite:
    driver_id: int
    expires: datetime
    is_used: bool = False


class MemoryTables:
    """Rows the in-memory repositories share, as the SQLite ones share one database file."""

    def __init__(self) -> None:
        self.drivers: list[MemoryDriver] = []
        self.invites: dict[str, MemoryInvite] = {}
        self.devices: dict[str, MemoryDevice] = {}
        self.last_device_id = 0
        self.days: dict[tuple[int, str, date], RouteList] = {}
        self.day_ids: dict[tuple[int, str, date], int] = {}
        self.municipalities: dict[str, str] = {}
        self.delivery_points: dict[str, DeliveryPoint] = {}
        self.line_mappings: dict[tuple[str, str, int, str], str] = {}

    def driver(self, driver_id: int) -> MemoryDriver:
        return self.drivers[driver_id - 1]


class MemoryDriverRepository:
    """Driver repository kept in memory."""

    def __init__(self, tables: MemoryTables) -> None:
        self.tables = tables

    def create_driver(self, name: str, invite: Invite) -> Driver:
        driver = MemoryDriver(code=f"D{len(self.tables.drivers) + 1:03d}", name=name)
        self.tables.drivers.append(driver)
        self.tables.invites[invite.code_hash] = MemoryInvite(
            driver_id=len(self.tables.drivers), expires=invite.expires
        )
        return Driver(code=driver.code, name=driver.name)

    def replace_invite(self, driver_code: str, invite: Invite) -> Driver | None:
        driver_id = next(
            (
                driver_id
                for driver_id, driver in enumerate(self.tables.drivers, start=1)
                if driver.code == driver_code and not driver.is_revoked
            ),
            None,
        )
        if driver_id is None:
            return None
        self.tables.invites = {
            code_hash: existing
            for code_hash, existing in self.tables.invites.items()
            if existing.driver_id != driver_id or existing.is_used
        }
        self.tables.invites[invite.code_hash] = MemoryInvite(
            driver_id=driver_id, expires=invite.expires
        )
        driver = self.tables.driver(driver_id)
        return Driver(code=driver.code, name=driver.name)

    def rename_driver(self, driver_code: str, name: str) -> Driver | None:
        for driver in self.tables.drivers:
            if driver.code == driver_code and not driver.is_revoked:
                driver.name = name
                return Driver(code=driver.code, name=driver.name)
        return None

    def revoke_device(self, driver_code: str, device_id: int) -> bool:
        for session_hash, joined in self.tables.devices.items():
            driver = self.tables.driver(joined.device.driver_id)
            if joined.id == device_id and driver.code == driver_code and not driver.is_revoked:
                del self.tables.devices[session_hash]
                return True
        return False

    def delete_driver(self, driver_code: str) -> bool:
        for driver_id, driver in enumerate(self.tables.drivers, start=1):
            if driver.code == driver_code and not driver.is_revoked:
                driver.is_revoked = True
                self.tables.devices = {
                    session_hash: joined
                    for session_hash, joined in self.tables.devices.items()
                    if joined.device.driver_id != driver_id
                }
                self.tables.invites = {
                    code_hash: invite
                    for code_hash, invite in self.tables.invites.items()
                    if invite.driver_id != driver_id or invite.is_used
                }
                return True
        return False

    def list_drivers(self) -> list[DriverOverview]:
        return [
            self.to_overview(driver_id, driver)
            for driver_id, driver in enumerate(self.tables.drivers, start=1)
            if not driver.is_revoked
        ]

    def to_overview(self, driver_id: int, driver: MemoryDriver) -> DriverOverview:
        devices = sorted(
            (
                joined
                for joined in self.tables.devices.values()
                if joined.device.driver_id == driver_id
            ),
            key=lambda joined: (joined.device.created, joined.id),
        )
        return DriverOverview(
            code=driver.code,
            name=driver.name,
            devices=[
                JoinedDevice(id=joined.id, **joined.device.model_dump()) for joined in devices
            ],
            usage=Usage(
                last_active=max((joined.device.last_seen for joined in devices), default=None)
            ),
        )


class MemoryInviteRepository:
    """Invite repository kept in memory."""

    def __init__(self, tables: MemoryTables) -> None:
        self.tables = tables

    def read_invite(self, code_hash: str) -> JoinInvite | None:
        invite = self.tables.invites.get(code_hash)
        if invite is None:
            return None
        return JoinInvite(
            driver_id=invite.driver_id,
            expires=invite.expires,
            is_used=invite.is_used,
            is_driver_revoked=self.tables.driver(invite.driver_id).is_revoked,
        )

    def use_invite(self, code_hash: str, device: Device) -> bool:
        invite = self.tables.invites[code_hash]
        if invite.is_used:
            return False
        invite.is_used = True
        self.tables.last_device_id += 1
        self.tables.devices[device.session_hash] = MemoryDevice(
            id=self.tables.last_device_id, device=device
        )
        return True


class MemoryDayRepository:
    """Day repository kept in memory."""

    def __init__(self, tables: MemoryTables) -> None:
        self.tables = tables

    def find_municipality(self, district_code: str) -> str | None:
        return self.tables.municipalities.get(district_code)

    def find_delivery_point(
        self, municipality: str, street: str, house_number: HouseNumber
    ) -> DeliveryPoint | None:
        bag_address_id = self.tables.line_mappings.get(
            (municipality, street, house_number.number, house_number.addition)
        )
        return None if bag_address_id is None else self.tables.delivery_points[bag_address_id]

    def save_day(self, driver_id: int, route_list: RouteList, municipality: str) -> Day:
        self.tables.municipalities.setdefault(route_list.district_code, municipality)
        stops = [self.save_line(municipality, stop) for stop in route_list.stops]
        saved = route_list.model_copy(update={"stops": stops}, deep=True)
        key = (driver_id, route_list.district_code, route_list.delivery_date)
        self.tables.days[key] = saved
        self.tables.day_ids.setdefault(key, len(self.tables.day_ids) + 1)
        return self.to_day(key)

    def save_line(self, municipality: str, stop: Stop) -> Stop:
        point = stop.delivery_point
        if point is None:
            house_number = read_house_number(stop.number)
            mapped = self.find_delivery_point(municipality, stop.street, house_number)
            return stop.model_copy(update={"delivery_point": mapped})
        kept = self.tables.delivery_points.setdefault(point.bag_address_id, point)
        house_number = read_house_number(stop.number)
        line = (municipality, stop.street, house_number.number, house_number.addition)
        self.tables.line_mappings.setdefault(line, point.bag_address_id)
        return stop.model_copy(update={"delivery_point": kept})

    def list_days(self, driver_id: int | None, limit: int) -> list[Day]:
        days = [
            self.to_day(key) for key in self.tables.days if driver_id is None or key[0] == driver_id
        ]
        return sorted(
            days,
            key=lambda day: (-day.delivery_date.toordinal(), day.district_code, day.driver_code),
        )[:limit]

    def to_day(self, key: tuple[int, str, date]) -> Day:
        driver = self.tables.driver(key[0])
        fields = self.tables.days[key].model_dump()
        return Day(**fields, id=self.tables.day_ids[key], driver_code=driver.code)

    def find_day(self, driver_id: int, day_id: int) -> Day | None:
        for key, known_id in self.tables.day_ids.items():
            if known_id == day_id and key[0] == driver_id:
                return self.to_day(key)
        return None

    def find_mapped_delivery_point(
        self, municipality: str, bag_address_id: str
    ) -> DeliveryPoint | None:
        for line, mapped_id in self.tables.line_mappings.items():
            if line[0] == municipality and mapped_id == bag_address_id:
                return self.tables.delivery_points[mapped_id]
        return None

    def resolve_line(
        self,
        district_code: str,
        municipality: str,
        street: str,
        house_number: HouseNumber,
        point: DeliveryPoint,
    ) -> DeliveryPoint:
        self.tables.municipalities.setdefault(district_code, municipality)
        self.tables.delivery_points.setdefault(point.bag_address_id, point)
        line = (municipality, street, house_number.number, house_number.addition)
        mapped_id = self.tables.line_mappings.setdefault(line, point.bag_address_id)
        mapped = self.tables.delivery_points[mapped_id]
        for key, route_list in self.tables.days.items():
            if self.tables.municipalities.get(route_list.district_code) != municipality:
                continue
            stops = [
                stop.model_copy(update={"delivery_point": mapped})
                if stop.delivery_point is None
                and stop.street == street
                and read_house_number(stop.number) == house_number
                else stop
                for stop in route_list.stops
            ]
            self.tables.days[key] = route_list.model_copy(update={"stops": stops})
        return mapped


class MemoryDeviceRepository:
    """Device repository kept in memory."""

    def __init__(self, tables: MemoryTables) -> None:
        self.tables = tables

    def read_device_session(self, session_hash: str) -> DeviceSession | None:
        joined = self.tables.devices.get(session_hash)
        if joined is None:
            return None
        device = joined.device
        driver = self.tables.driver(device.driver_id)
        return DeviceSession(
            driver=DriverUser(driver_id=device.driver_id, driver_code=driver.code),
            last_seen=device.last_seen,
            is_driver_revoked=driver.is_revoked,
        )

    def update_last_seen(self, session_hash: str, last_seen: datetime) -> None:
        joined = self.tables.devices[session_hash]
        joined.device = joined.device.model_copy(update={"last_seen": last_seen})


class MemoryAddressRegister:
    """Address register that answers from searches recorded from PDOK, and counts them."""

    def __init__(self) -> None:
        self.addresses: dict[tuple[str, str], RegisterAddress] = dict(RECORDED_ADDRESS_SEARCHES)
        self.districts: dict[str, list[RegisterDistrict]] = dict(RECORDED_DISTRICT_SEARCHES)
        self.suggestions: dict[tuple[str, str], list[RegisterAddress]] = dict(
            RECORDED_SUGGESTION_SEARCHES
        )
        self.is_down = False
        self.address_searches = 0
        self.district_searches = 0
        self.id_lookups_meet: Barrier | None = None

    def find_districts(self, district_name: str) -> list[RegisterDistrict]:
        self.fail_when_down()
        self.district_searches += 1
        return self.districts.get(district_name, [])

    def find_address(self, municipality: str, street: str, number: str) -> RegisterAddress | None:
        self.fail_when_down()
        self.address_searches += 1
        return self.addresses.get((municipality, f"{street} {number}"))

    def search_addresses(self, municipality: str, text: str, limit: int) -> list[RegisterAddress]:
        self.fail_when_down()
        return self.suggestions.get((municipality, text), [])[:limit]

    def find_address_by_id(self, municipality: str, bag_address_id: str) -> RegisterAddress | None:
        self.fail_when_down()
        if self.id_lookups_meet is not None:
            self.id_lookups_meet.wait()
        known = [*self.addresses.items()]
        known += [(key, one) for key, found in self.suggestions.items() for one in found]
        for (found_in, _), address in known:
            if found_in == municipality and address.bag_address_id == bag_address_id:
                return address
        return None

    def fail_when_down(self) -> None:
        if self.is_down:
            raise AddressRegisterUnavailableError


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
def memory_tables() -> MemoryTables:
    return MemoryTables()


@pytest.fixture
def admin_repository(storage: str, database_path: Path) -> AdminRepository:
    if storage == "memory":
        return MemoryAdminRepository()
    return SqliteAdminRepository(database_path)


@pytest.fixture
def driver_repository(
    storage: str, database_path: Path, memory_tables: MemoryTables
) -> DriverRepository:
    if storage == "memory":
        return MemoryDriverRepository(memory_tables)
    return SqliteDriverRepository(database_path)


@pytest.fixture
def invite_repository(
    storage: str, database_path: Path, memory_tables: MemoryTables
) -> InviteRepository:
    if storage == "memory":
        return MemoryInviteRepository(memory_tables)
    return SqliteInviteRepository(database_path)


@pytest.fixture
def device_repository(
    storage: str, database_path: Path, memory_tables: MemoryTables
) -> DeviceRepository:
    if storage == "memory":
        return MemoryDeviceRepository(memory_tables)
    return SqliteDeviceRepository(database_path)


@pytest.fixture
def day_repository(storage: str, database_path: Path, memory_tables: MemoryTables) -> DayRepository:
    if storage == "memory":
        return MemoryDayRepository(memory_tables)
    return SqliteDayRepository(database_path)


@pytest.fixture
def address_register() -> MemoryAddressRegister:
    return MemoryAddressRegister()


@pytest.fixture
def app(
    database_path: Path,
    clock: FakeClock,
    admin_repository: AdminRepository,
    driver_repository: DriverRepository,
    invite_repository: InviteRepository,
    device_repository: DeviceRepository,
    day_repository: DayRepository,
    address_register: MemoryAddressRegister,
) -> FastAPI:
    app = create_app(database_path=database_path, clock=clock)
    app.dependency_overrides[get_admin_repository] = lambda: admin_repository
    app.dependency_overrides[get_driver_repository] = lambda: driver_repository
    app.dependency_overrides[get_invite_repository] = lambda: invite_repository
    app.dependency_overrides[get_device_repository] = lambda: device_repository
    app.dependency_overrides[get_day_repository] = lambda: day_repository
    app.dependency_overrides[get_address_register] = lambda: address_register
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
