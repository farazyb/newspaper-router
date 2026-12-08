import hashlib
import hmac
import os
from datetime import datetime, timedelta
from typing import Literal

from pydantic import BaseModel

SESSION_LIFETIME = timedelta(days=30)
MAX_WRONG_PASSWORDS = 5
WRONG_PASSWORD_WINDOW = timedelta(minutes=15)


class AdminSession(BaseModel):
    session_hash: str
    created: datetime
    last_seen: datetime


class CurrentUser(BaseModel):
    role: Literal["admin"]


class WrongPasswords:
    """Times of wrong admin passwords, kept in memory until the process restarts."""

    def __init__(self) -> None:
        self.times: list[datetime] = []

    def within_window(self, now: datetime) -> list[datetime]:
        return [time for time in self.times if now - time < WRONG_PASSWORD_WINDOW]

    def is_limit_reached(self, now: datetime) -> bool:
        return len(self.within_window(now)) >= MAX_WRONG_PASSWORDS

    def add(self, now: datetime) -> None:
        self.times = [*self.within_window(now), now]


def derive_key(password: str, salt: bytes) -> bytes:
    return hashlib.scrypt(password.encode(), salt=salt, n=2**14, r=8, p=1)


def hash_password(password: str) -> str:
    salt = os.urandom(16)
    return f"{salt.hex()}:{derive_key(password, salt).hex()}"


def is_password_correct(password: str, password_hash: str) -> bool:
    salt, key = password_hash.split(":")
    return hmac.compare_digest(derive_key(password, bytes.fromhex(salt)), bytes.fromhex(key))
