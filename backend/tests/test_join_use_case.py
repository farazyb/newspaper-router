from datetime import UTC, datetime, timedelta

import pytest
from backend.access.domain.join_invite import JoinInvite
from backend.access.use_cases.join import (
    InvalidLinkError,
    LinkAlreadyUsedError,
    LinkExpiredError,
    join,
)
from backend.hashing import hash_secret
from conftest import MemoryDeviceRepository, MemoryInviteRepository

NOW = datetime(2026, 12, 7, 9, 0, tzinfo=UTC)
EXPIRES = NOW + timedelta(days=7)


def invites_with(code: str, *, is_driver_revoked: bool = False) -> MemoryInviteRepository:
    invite = JoinInvite(
        driver_id=1,
        driver_code="D001",
        expires=EXPIRES,
        is_used=False,
        is_driver_revoked=is_driver_revoked,
    )
    return MemoryInviteRepository({hash_secret(code): invite})


def test_join_adds_a_device_for_the_driver_with_its_created_time_and_user_agent() -> None:
    devices = MemoryDeviceRepository()

    session_id = join("code", "Pixel 7", invites_with("code"), devices, NOW)

    device = devices.read_device(hash_secret(session_id))
    assert device is not None
    assert (device.driver_code, device.created, device.user_agent) == ("D001", NOW, "Pixel 7")


def test_join_refuses_an_invite_that_was_used_before() -> None:
    invites = invites_with("code")
    join("code", "Pixel 7", invites, MemoryDeviceRepository(), NOW)

    with pytest.raises(LinkAlreadyUsedError):
        join("code", "Pixel 7", invites, MemoryDeviceRepository(), NOW)


def test_join_refuses_an_invite_at_its_expiry_time() -> None:
    with pytest.raises(LinkExpiredError):
        join("code", "Pixel 7", invites_with("code"), MemoryDeviceRepository(), EXPIRES)


def test_join_refuses_an_unknown_code() -> None:
    with pytest.raises(InvalidLinkError):
        join("other", "Pixel 7", invites_with("code"), MemoryDeviceRepository(), NOW)


def test_join_refuses_an_invite_of_a_revoked_driver() -> None:
    invites = invites_with("code", is_driver_revoked=True)

    with pytest.raises(InvalidLinkError):
        join("code", "Pixel 7", invites, MemoryDeviceRepository(), NOW)
