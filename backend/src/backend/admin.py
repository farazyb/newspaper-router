import hashlib
import hmac
import os

from fastapi import APIRouter, HTTPException
from pydantic import BaseModel

from backend.database import DatabasePath, transaction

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
def log_in(login: Login, database_path: DatabasePath) -> None:
    with transaction(database_path) as connection:
        row = connection.execute("SELECT password_hash FROM admin").fetchone()
    if row is None:
        raise HTTPException(
            status_code=409,
            detail="No admin password is set. Run admin-password in the pod terminal.",
        )
    if not is_password_correct(login.password, row[0]):
        raise HTTPException(status_code=401, detail="Wrong password.")
