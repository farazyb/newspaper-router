from backend.days.domain.register_address import RegisterAddress
from backend.days.domain.register_district import RegisterDistrict


class PdokAddressRegister:
    """Address register on the PDOK Locatieserver search API at `base_url`."""

    def __init__(self, base_url: str) -> None:
        self.base_url = base_url

    def find_districts(self, district_name: str) -> list[RegisterDistrict]:
        raise NotImplementedError

    def find_address(self, municipality: str, street: str, number: str) -> RegisterAddress | None:
        raise NotImplementedError
