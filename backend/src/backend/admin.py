import hashlib
import hmac
import os

from fastapi import APIRouter, Depends, HTTPException, Response
from pydantic import BaseModel

from backend.access import (
    AdminSessionId,
    clear_session_cookie,
    current_user,
    hash_session_id,
    set_session_cookie,
    start_admin_session,
)
from backend.admin_repository import AdminRepositoryDependency
from backend.clock import Clock
from backend.wrong_passwords import WrongPasswordsDependency

router = APIRouter(prefix="/api/admin")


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


@router.post("/login", status_code=204)
def log_in(
    login: Login,
    response: Response,
    admin_repository: AdminRepositoryDependency,
    clock: Clock,
    wrong_passwords: WrongPasswordsDependency,
) -> None:
    now = clock()
    if wrong_passwords.is_limit_reached(now):
        raise HTTPException(
            status_code=429,
            detail="Too many wrong passwords. Wait up to 15 minutes and try again.",
        )
    password_hash = admin_repository.read_password_hash()
    if password_hash is None:
        raise HTTPException(
            status_code=409,
            detail="No admin password is set. Run admin-password in the pod terminal.",
        )
    if not is_password_correct(login.password, password_hash):
        wrong_passwords.add(now)
        raise HTTPException(status_code=401, detail="Wrong password.")
    set_session_cookie(response, start_admin_session(admin_repository, now))


@router.post("/logout", status_code=204, dependencies=[Depends(current_user)])
def log_out(admin_repository: AdminRepositoryDependency, session_id: AdminSessionId) -> Response:
    admin_repository.delete_session(hash_session_id(session_id))
    response = Response(status_code=204)
    clear_session_cookie(response)
    return response
