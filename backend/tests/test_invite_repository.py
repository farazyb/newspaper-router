from datetime import UTC, datetime, timedelta

from backend.access.domain.device import Device
from backend.access.ports.device_repository import DeviceRepository
from backend.access.ports.invite_repository import InviteRepository
from backend.drivers.domain.invite import Invite
from backend.drivers.ports.driver_repository import DriverRepository

NOW = datetime(2026, 12, 7, 9, 0, tzinfo=UTC)


def device(session_hash: str) -> Device:
    return Device(
        session_hash=session_hash, driver_id=1, created=NOW, last_seen=NOW, user_agent="Pixel 7"
    )


def test_an_invite_used_a_second_time_adds_no_device(
    driver_repository: DriverRepository,
    invite_repository: InviteRepository,
    device_repository: DeviceRepository,
) -> None:
    driver_repository.create_driver(
        "Anna", Invite(code_hash="invite", expires=NOW + timedelta(days=7))
    )
    invite_repository.use_invite("invite", device("first phone"))

    is_used = invite_repository.use_invite("invite", device("second phone"))

    assert is_used is False
    assert device_repository.read_device_session("second phone") is None
