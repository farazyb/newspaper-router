from pydantic import BaseModel


class RegisterDistrict(BaseModel):
    """A district as the address register names it, with its municipality."""

    name: str
    municipality: str
