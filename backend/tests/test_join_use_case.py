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
from conftest import MemoryDriver, MemoryInvite, MemoryInviteRepository, MemoryTables

NOW = datetime(2026, 12, 7, 9, 0, tzinfo=UTC)
EXPIRES = NOW + timedelta(days=7)


def tables_with_invite(code: str, *, is_driver_revoked: bool = False) -> MemoryTables:
    tables = MemoryTables()
    tables.drivers.append(MemoryDriver(code="D001", name="Anna", is_revoked=is_driver_revoked))
    tables.invites[hash_secret(code)] = MemoryInvite(driver_id=1, expires=EXPIRES)
    return tables


def test_join_adds_a_device_for_the_driver_with_its_created_time_and_user_agent() -> None:
    tables = tables_with_invite("code")

    session_id = join("code", "Pixel 7", MemoryInviteRepository(tables), NOW)

    device = tables.devices[hash_secret(session_id)].device
    assert (device.driver_id, device.created, device.user_agent) == (1, NOW, "Pixel 7")


def test_join_refuses_an_invite_that_was_used_before() -> None:
    invites = MemoryInviteRepository(tables_with_invite("code"))
    join("code", "Pixel 7", invites, NOW)

    with pytest.raises(LinkAlreadyUsedError):
        join("code", "Pixel 7", invites, NOW)


class InviteReadBeforeAnotherPhoneUsedIt(MemoryInviteRepository):
    """Reads every invite as unused, as when another phone uses it between read and use."""

    def read_invite(self, code_hash: str) -> JoinInvite | None:
        invite = super().read_invite(code_hash)
        return None if invite is None else invite.model_copy(update={"is_used": False})


def test_join_refuses_an_invite_another_phone_used_at_the_same_time() -> None:
    tables = tables_with_invite("code")
    join("code", "Pixel 7", MemoryInviteRepository(tables), NOW)

    with pytest.raises(LinkAlreadyUsedError):
        join("code", "Pixel 8", InviteReadBeforeAnotherPhoneUsedIt(tables), NOW)
    assert len(tables.devices) == 1


def test_join_accepts_an_invite_at_exactly_seven_days_old() -> None:
    tables = tables_with_invite("code")

    join("code", "Pixel 7", MemoryInviteRepository(tables), EXPIRES)

    assert len(tables.devices) == 1


def test_join_refuses_an_invite_older_than_seven_days() -> None:
    with pytest.raises(LinkExpiredError):
        join(
            "code",
            "Pixel 7",
            MemoryInviteRepository(tables_with_invite("code")),
            EXPIRES + timedelta(seconds=1),
        )


def test_join_refuses_an_unknown_code() -> None:
    with pytest.raises(InvalidLinkError):
        join("other", "Pixel 7", MemoryInviteRepository(tables_with_invite("code")), NOW)


def test_join_refuses_an_invite_of_a_revoked_driver() -> None:
    invites = MemoryInviteRepository(tables_with_invite("code", is_driver_revoked=True))

    with pytest.raises(InvalidLinkError):
        join("code", "Pixel 7", invites, NOW)
