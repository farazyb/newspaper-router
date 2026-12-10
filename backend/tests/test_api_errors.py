from backend.access.adapters.http import get_invite_repository
from fastapi import FastAPI
from fastapi.testclient import TestClient


class BrokenInviteRepository:
    """Invite repository whose storage fails on every read."""

    def read_invite(self, code_hash: str) -> None:
        raise RuntimeError("database file /workspace/app.db is locked")


def test_an_error_answers_with_status_code_and_detail_as_problem_json(
    client: TestClient,
) -> None:
    response = client.post("/api/join", json={"code": "not-a-real-code"})

    assert response.headers["content-type"] == "application/problem+json"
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

    assert response.headers["content-type"] == "application/problem+json"
    assert response.json() == {
        "status": 500,
        "code": "internal_error",
        "detail": "Internal server error.",
    }


def test_every_api_route_has_a_description_and_documents_the_error_shape(app: FastAPI) -> None:
    operations = [
        (path, method, operation)
        for path, methods in app.openapi()["paths"].items()
        for method, operation in methods.items()
    ]

    undocumented = [
        f"{method.upper()} {path}"
        for path, method, operation in operations
        if not operation.get("description")
        or operation["responses"].get("default", {}).get("content", {}).get(
            "application/problem+json", {}
        ).get("schema")
        != {"$ref": "#/components/schemas/ApiErrorBody"}
    ]
    assert undocumented == []
