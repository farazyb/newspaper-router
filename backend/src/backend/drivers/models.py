from datetime import datetime, timedelta

from pydantic import BaseModel

INVITE_LIFETIME = timedelta(days=7)


class Driver(BaseModel):
    code: str
    name: str


class Invite(BaseModel):
    code_hash: str
    expires: datetime


class InvitedDriver(BaseModel):
    driver: Driver
    invite_code: str
