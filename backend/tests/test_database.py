from pathlib import Path

from backend.main import create_app
from fastapi.testclient import TestClient


def test_app_creates_its_database_file_on_start(database_path: Path) -> None:
    with TestClient(create_app(database_path=database_path)):
        pass

    assert database_path.exists()
