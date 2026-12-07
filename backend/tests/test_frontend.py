from pathlib import Path

import pytest
from backend.main import create_app
from fastapi.testclient import TestClient

INDEX_HTML = "<html><body>Status</body></html>"


@pytest.fixture
def client(tmp_path: Path) -> TestClient:
    (tmp_path / "index.html").write_text(INDEX_HTML)
    return TestClient(create_app(frontend_dist=tmp_path))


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
    assert response.json() == {"detail": "Not Found"}
