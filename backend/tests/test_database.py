from pathlib import Path

import pytest
from backend.database import database_path_from_env
from backend.main import create_app
from fastapi.testclient import TestClient


def test_app_creates_its_database_file_on_start(database_path: Path) -> None:
    with TestClient(create_app(database_path=database_path)):
        pass

    assert database_path.exists()


def test_default_database_file_is_the_same_from_any_working_directory(
    monkeypatch: pytest.MonkeyPatch, tmp_path: Path
) -> None:
    monkeypatch.delenv("DATABASE_PATH", raising=False)
    from_start_directory = database_path_from_env().resolve()
    monkeypatch.chdir(tmp_path)

    assert database_path_from_env().resolve() == from_start_directory
