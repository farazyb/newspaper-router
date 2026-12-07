import hashlib
import os

from fastapi import APIRouter, HTTPException
from pydantic import BaseModel

from backend.database import DatabasePath, transaction

router = APIRouter(prefix="/api/admin")


class Login(BaseModel):
    password: str


def hash_password(password: str) -> str:
    salt = os.urandom(16)
    key = hashlib.scrypt(password.encode(), salt=salt, n=2**14, r=8, p=1)
    return f"{salt.hex()}:{key.hex()}"


@router.post("/login", status_code=204)
def log_in(login: Login, database_path: DatabasePath) -> None:
    with transaction(database_path) as connection:
        row = connection.execute("SELECT password_hash FROM admin").fetchone()
    if row is None:
        raise HTTPException(
            status_code=409,
            detail="No admin password is set. Run admin-password in the pod terminal.",
        )
