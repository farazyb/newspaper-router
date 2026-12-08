import getpass
import sys
from collections.abc import Callable

from backend.access.adapters.sqlite_admin_repository import SqliteAdminRepository
from backend.access.ports.admin_repository import AdminRepository
from backend.access.use_cases.set_admin_password import set_admin_password
from backend.database import database_path_from_env, migrate


def read_password(label: str) -> str:
    """Read a password with hidden input from a terminal, or one line from piped input."""
    if sys.stdin.isatty():
        return getpass.getpass(label)
    return sys.stdin.readline().rstrip("\n")


def open_admin_repository() -> SqliteAdminRepository:
    """Open the admin repository in the database file named by the environment."""
    database_path = database_path_from_env()
    migrate(database_path)
    return SqliteAdminRepository(database_path)


def main(
    prompt: Callable[[str], str] = read_password,
    admin_repository: AdminRepository | None = None,
) -> None:
    """Ask for a new admin password twice and store its hash; exit with an error on a mismatch."""
    password = prompt("New admin password: ")
    if prompt("Repeat the password: ") != password:
        raise SystemExit("The passwords differ. Nothing was changed.")
    set_admin_password(password, admin_repository or open_admin_repository())
