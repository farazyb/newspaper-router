from fastapi import APIRouter, HTTPException
from pydantic import BaseModel

router = APIRouter(prefix="/api/admin")


class Login(BaseModel):
    password: str


@router.post("/login")
def log_in(login: Login) -> None:
    raise HTTPException(
        status_code=409, detail="No admin password is set. Run admin-password in the pod terminal."
    )
