from typing import Protocol

from backend.access.domain.device import Device
from backend.access.domain.join_invite import JoinInvite


class InviteRepository(Protocol):
    """Finds invites by the hash of their code and uses them up."""

    def read_invite(self, code_hash: str) -> JoinInvite | None:
        """Return the invite with this code hash, or None when there is none."""
        ...

    def use_invite(self, code_hash: str, device: Device) -> bool:
        """Mark the invite used and add the device in one step.

        Return False, changing nothing, when the invite was already used.
        """
        ...
