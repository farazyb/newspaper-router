import hashlib
import hmac
import os
import secrets
import sqlite3
from datetime import datetime, timedelta
from typing import Annotated

from fastapi import APIRouter, Cookie, Depends, HTTPException, Response
from pydantic import BaseModel

from backend.clock import Clock
from backend.database import DatabasePath, transaction

ADMIN_COOKIE = "__Host-admin-session"
SESSION_LIFETIME = timedelta(days=30)

router = APIRouter(prefix="/api/admin")


def get_admin_session_id(
    admin_session: Annotated[str | None, Cookie(alias=ADMIN_COOKIE)] = None,
) -> str:
    if admin_session is None:
        raise HTTPException(status_code=401)
    return admin_session


AdminSessionId = Annotated[str, Depends(get_admin_session_id)]


class Login(BaseModel):
    password: str


def derive_key(password: str, salt: bytes) -> bytes:
    return hashlib.scrypt(password.encode(), salt=salt, n=2**14, r=8, p=1)


def hash_password(password: str) -> str:
    salt = os.urandom(16)
    return f"{salt.hex()}:{derive_key(password, salt).hex()}"


def is_password_correct(password: str, password_hash: str) -> bool:
    salt, key = password_hash.split(":")
    return hmac.compare_digest(derive_key(password, bytes.fromhex(salt)), bytes.fromhex(key))


def set_session_cookie(response: Response, session_id: str) -> None:
    response.set_cookie(
        ADMIN_COOKIE,
        session_id,
        max_age=int(SESSION_LIFETIME.total_seconds()),
        secure=True,
        httponly=True,
        samesite="strict",
    )


def format_time(moment: datetime) -> str:
    return moment.isoformat(timespec="seconds")


def hash_session_id(session_id: str) -> str:
    return hashlib.sha256(session_id.encode()).hexdigest()


def start_session(connection: sqlite3.Connection, now: datetime) -> str:
    session_id = secrets.token_urlsafe(32)
    connection.execute(
        "INSERT INTO admin_sessions (session_hash, created, last_seen) VALUES (?, ?, ?)",
        (hash_session_id(session_id), format_time(now), format_time(now)),
    )
    return session_id


def use_session(connection: sqlite3.Connection, session_id: str, now: datetime) -> bool:
    """Return whether the session is still valid; a valid session is extended from now."""
    cursor = connection.execute(
        "UPDATE admin_sessions SET last_seen = ? WHERE session_hash = ? AND last_seen > ?",
        (format_time(now), hash_session_id(session_id), format_time(now - SESSION_LIFETIME)),
    )
    return cursor.rowcount == 1


@router.post("/login", status_code=204)
def log_in(login: Login, response: Response, database_path: DatabasePath, clock: Clock) -> None:
    with transaction(database_path) as connection:
        row = connection.execute("SELECT password_hash FROM admin").fetchone()
        if row is None:
            raise HTTPException(
                status_code=409,
                detail="No admin password is set. Run admin-password in the pod terminal.",
            )
        if not is_password_correct(login.password, row[0]):
            raise HTTPException(status_code=401, detail="Wrong password.")
        session_id = start_session(connection, clock())
    set_session_cookie(response, session_id)


@router.post("/logout", status_code=204)
def log_out(response: Response, database_path: DatabasePath, session_id: AdminSessionId) -> None:
    with transaction(database_path) as connection:
        connection.execute(
            "DELETE FROM admin_sessions WHERE session_hash = ?", (hash_session_id(session_id),)
        )
    response.delete_cookie(ADMIN_COOKIE, secure=True, httponly=True, samesite="strict")
