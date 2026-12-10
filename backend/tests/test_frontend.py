from pathlib import Path

import pytest
from backend.main import create_app
from fastapi.testclient import TestClient

INDEX_HTML = "<html><body>Status</body></html>"


@pytest.fixture
def client(tmp_path: Path, database_path: Path) -> TestClient:
    frontend_dist = tmp_path / "dist"
    frontend_dist.mkdir()
    (frontend_dist / "index.html").write_text(INDEX_HTML)
    return TestClient(create_app(database_path=database_path, frontend_dist=frontend_dist))


def test_root_returns_frontend_index(client: TestClient) -> None:
    response = client.get("/")

    assert response.status_code == 200
    assert response.text == INDEX_HTML


def test_unknown_page_returns_frontend_index(client: TestClient) -> None:
    response = client.get("/days/today")

    assert response.status_code == 200
    assert response.text == INDEX_HTML


def test_unknown_api_path_returns_json_not_found(client: TestClient) -> None:
    response = client.get("/api/unknown")

    assert response.status_code == 404
    assert response.headers["content-type"] == "application/problem+json"
    assert response.json() == {"status": 404, "code": "not_found", "detail": "Not Found"}
