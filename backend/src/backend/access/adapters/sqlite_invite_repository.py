from pathlib import Path

from backend.access.domain.join_invite import JoinInvite


class SqliteInviteRepository:
    """Invite repository on the `invites` and `drivers` tables of a SQLite file."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def read_invite(self, code_hash: str) -> JoinInvite | None:
        raise NotImplementedError

    def mark_used(self, code_hash: str) -> None:
        raise NotImplementedError
