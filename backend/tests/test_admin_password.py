from collections.abc import Callable
from pathlib import Path

import pytest
from backend.admin_password import main
from fastapi.testclient import TestClient


def test_mismatched_passwords_exit_with_an_error_and_change_nothing(
    client: TestClient, database_path: Path, set_admin_password: Callable[[str], None]
) -> None:
    set_admin_password("old")
    answers = iter(["new", "typo"])

    with pytest.raises(SystemExit):
        main(prompt=lambda label: next(answers), database_path=database_path)

    assert client.post("/api/admin/login", json={"password": "old"}).status_code == 204
    assert client.post("/api/admin/login", json={"password": "new"}).status_code == 401
