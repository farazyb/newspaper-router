from typing import NamedTuple

from backend.access.adapters.http import get_invite_repository
from fastapi import FastAPI
from fastapi.testclient import TestClient


class BrokenInviteRepository:
    """Invite repository whose storage fails on every read."""

    def read_invite(self, code_hash: str) -> None:
        raise RuntimeError("database file /workspace/app.db is locked")


def test_an_error_answers_with_its_status_error_code_and_detail(
    client: TestClient,
) -> None:
    response = client.post("/api/join", json={"code": "not-a-real-code"})

    assert response.json() == {
        "status": 404,
        "code": "link_invalid",
        "detail": "Link not valid. Ask your admin for a new link.",
    }


def test_an_invalid_request_body_answers_invalid_request_naming_the_field(
    client: TestClient,
) -> None:
    response = client.post("/api/join", json={})

    assert response.status_code == 422
    assert response.json() == {
        "status": 422,
        "code": "invalid_request",
        "detail": "The request is not valid.",
        "errors": [{"field": "body.code", "message": "Field required"}],
    }


def test_an_unexpected_error_answers_internal_error_without_its_internals(app: FastAPI) -> None:
    app.dependency_overrides[get_invite_repository] = BrokenInviteRepository
    client = TestClient(app, base_url="https://testserver", raise_server_exceptions=False)

    response = client.post("/api/join", json={"code": "any"})

    assert response.json() == {
        "status": 500,
        "code": "internal_error",
        "detail": "Internal server error.",
    }


class Operation(NamedTuple):
    name: str
    description: str | None
    error_schema: object


def read_operations(app: FastAPI) -> list[Operation]:
    return [
        Operation(
            name=f"{method.upper()} {path}",
            description=operation.get("description"),
            error_schema=operation["responses"]
            .get("default", {})
            .get("content", {})
            .get("application/json", {})
            .get("schema"),
        )
        for path, methods in app.openapi()["paths"].items()
        for method, operation in methods.items()
    ]


def test_every_api_route_has_a_description(app: FastAPI) -> None:
    undescribed = [
        operation.name for operation in read_operations(app) if not operation.description
    ]

    assert undescribed == []


def test_every_api_route_documents_the_error_shape(app: FastAPI) -> None:
    error_schema = {"$ref": "#/components/schemas/ApiErrorBody"}

    undocumented = [
        operation.name
        for operation in read_operations(app)
        if operation.error_schema != error_schema
    ]

    assert undocumented == []
