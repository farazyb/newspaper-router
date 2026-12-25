import httpx
from pydantic import BaseModel

from backend.days.domain.address_register_unavailable_error import (
    AddressRegisterUnavailableError,
)
from backend.days.domain.register_address import RegisterAddress
from backend.days.domain.register_district import RegisterDistrict

DISTRICT_ROWS = 10
TIMEOUT_SECONDS = 10


class PdokDistrict(BaseModel):
    weergavenaam: str
    gemeentenaam: str


class PdokAddress(BaseModel):
    nummeraanduiding_id: str
    straatnaam: str
    straatnaam_verkort: str
    huisnummer: int
    huisletter: str = ""
    huisnummertoevoeging: str = ""
    postcode: str = ""
    woonplaatsnaam: str
    centroide_ll: str


class PdokAnswer[Doc: BaseModel](BaseModel):
    docs: list[Doc]


class PdokSearch[Doc: BaseModel](BaseModel):
    response: PdokAnswer[Doc]


def to_register_address(doc: PdokAddress) -> RegisterAddress:
    """Read a PDOK address; its `centroide_ll` is `POINT(longitude latitude)`."""
    longitude, latitude = doc.centroide_ll.removeprefix("POINT(").removesuffix(")").split()
    return RegisterAddress(
        bag_address_id=doc.nummeraanduiding_id,
        street=doc.straatnaam,
        short_street=doc.straatnaam_verkort,
        number=doc.huisnummer,
        letter=doc.huisletter,
        addition=doc.huisnummertoevoeging,
        postcode=doc.postcode,
        city=doc.woonplaatsnaam,
        latitude=float(latitude),
        longitude=float(longitude),
    )


def address_filters(municipality: str) -> list[str]:
    return [f'gemeentenaam:"{municipality}"', "type:adres"]


class PdokAddressRegister:
    """Address register on the PDOK Locatieserver search API at `base_url`."""

    def __init__(self, base_url: str) -> None:
        self.client = httpx.Client(base_url=base_url, timeout=TIMEOUT_SECONDS)

    def find_districts(self, district_name: str) -> list[RegisterDistrict]:
        docs = self.search(PdokDistrict, district_name, ["type:wijk"], DISTRICT_ROWS)
        return [RegisterDistrict(name=d.weergavenaam, municipality=d.gemeentenaam) for d in docs]

    def find_address(self, municipality: str, street: str, number: str) -> RegisterAddress | None:
        docs = self.search(PdokAddress, f"{street} {number}", address_filters(municipality), 1)
        return to_register_address(docs[0]) if docs else None

    def search_addresses(self, municipality: str, text: str, limit: int) -> list[RegisterAddress]:
        docs = self.search(PdokAddress, text, address_filters(municipality), limit)
        return [to_register_address(doc) for doc in docs]

    def find_address_by_id(self, municipality: str, bag_address_id: str) -> RegisterAddress | None:
        filters = [f'nummeraanduiding_id:"{bag_address_id}"', *address_filters(municipality)]
        docs = self.search(PdokAddress, "*:*", filters, 1)
        return to_register_address(docs[0]) if docs else None

    def search[Doc: BaseModel](
        self, doc_type: type[Doc], text: str, filters: list[str], rows: int
    ) -> list[Doc]:
        """Return the top `rows` hits for `text`, reading only the fields of `doc_type`."""
        params = httpx.QueryParams(
            [
                ("q", text),
                *(("fq", query) for query in filters),
                ("rows", str(rows)),
                ("fl", ",".join(doc_type.model_fields)),
            ]
        )
        try:
            response = self.client.get("/free", params=params)
            response.raise_for_status()
        except httpx.HTTPError:
            raise AddressRegisterUnavailableError from None
        return PdokSearch[doc_type].model_validate_json(response.content).response.docs
