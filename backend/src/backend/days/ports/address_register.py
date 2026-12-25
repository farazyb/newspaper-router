from typing import Protocol

from backend.days.domain.register_address import RegisterAddress
from backend.days.domain.register_district import RegisterDistrict


class AddressRegister(Protocol):
    """Looks up districts and addresses in the Dutch address register (BAG).

    Both methods raise AddressRegisterUnavailableError when the register does not answer.
    """

    def find_districts(self, district_name: str) -> list[RegisterDistrict]:
        """Return the districts that best match `district_name`, best first."""
        ...

    def find_address(self, municipality: str, street: str, number: str) -> RegisterAddress | None:
        """Return the address in `municipality` that best matches the printed street and number.

        Return None when the register finds no address there.
        """
        ...
