from typing import Protocol

from backend.access.domain.join_invite import JoinInvite


class InviteRepository(Protocol):
    """Finds invites by the hash of their code and uses them up."""

    def read_invite(self, code_hash: str) -> JoinInvite | None:
        """Return the invite with this code hash, or None when there is none."""
        ...

    def mark_used(self, code_hash: str) -> None:
        """Mark the invite with this code hash as used."""
        ...
