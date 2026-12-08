from collections.abc import Callable

import pytest
from backend.access.adapters.cli import main
from backend.access.ports.admin_repository import AdminRepository
from fastapi.testclient import TestClient


def test_mismatched_passwords_exit_with_an_error_and_change_nothing(
    client: TestClient,
    admin_repository: AdminRepository,
    set_admin_password: Callable[[str], None],
) -> None:
    set_admin_password("old")
    answers = iter(["new", "typo"])

    with pytest.raises(SystemExit):
        main(prompt=lambda label: next(answers), admin_repository=admin_repository)

    assert client.post("/api/admin/login", json={"password": "old"}).status_code == 204
    assert client.post("/api/admin/login", json={"password": "new"}).status_code == 401


def test_running_admin_password_again_replaces_the_password_and_ends_open_sessions(
    logged_in_client: TestClient, set_admin_password: Callable[[str], None]
) -> None:
    set_admin_password("new")

    assert logged_in_client.get("/api/me").status_code == 401
    assert logged_in_client.post("/api/admin/login", json={"password": "secret"}).status_code == 401
    assert logged_in_client.post("/api/admin/login", json={"password": "new"}).status_code == 204
