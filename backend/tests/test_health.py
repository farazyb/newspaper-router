from backend.main import create_app
from fastapi.testclient import TestClient


def check_agent_ok() -> str:
    return "ok"


def test_health_reports_backend_and_agent_ok() -> None:
    client = TestClient(create_app(check_agent=check_agent_ok))

    response = client.get("/api/health")

    assert response.status_code == 200
    assert response.json() == {"backend": "ok", "agent": "ok"}


def check_agent_raises() -> str:
    raise RuntimeError


def test_health_reports_agent_down_when_agent_check_raises() -> None:
    client = TestClient(create_app(check_agent=check_agent_raises))

    response = client.get("/api/health")

    assert response.status_code == 200
    assert response.json() == {"backend": "ok", "agent": "down"}
