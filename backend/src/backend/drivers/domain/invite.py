import secrets
from datetime import datetime, timedelta

from pydantic import BaseModel

from backend.hashing import hash_secret

INVITE_LIFETIME = timedelta(days=7)


class Invite(BaseModel):
    code_hash: str
    expires: datetime


def issue_invite(now: datetime) -> tuple[str, Invite]:
    """Return a fresh invite code and its invite, which keeps only the code's hash."""
    invite_code = secrets.token_urlsafe(16)
    return invite_code, Invite(code_hash=hash_secret(invite_code), expires=now + INVITE_LIFETIME)
