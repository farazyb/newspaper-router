import getpass
import sys
from collections.abc import Callable
from pathlib import Path

from backend.admin import hash_password
from backend.database import database_path_from_env, migrate, transaction


def read_password(label: str) -> str:
    """Read a password with hidden input from a terminal, or one line from piped input."""
    if sys.stdin.isatty():
        return getpass.getpass(label)
    return sys.stdin.readline().rstrip("\n")


def main(prompt: Callable[[str], str] = read_password, database_path: Path | None = None) -> None:
    """Ask for a new admin password twice and store its hash; exit with an error on a mismatch."""
    password = prompt("New admin password: ")
    if prompt("Repeat the password: ") != password:
        raise SystemExit("The passwords differ. Nothing was changed.")
    path = database_path or database_path_from_env()
    migrate(path)
    with transaction(path) as connection:
        connection.execute(
            "INSERT OR REPLACE INTO admin (id, password_hash) VALUES (1, ?)",
            (hash_password(password),),
        )
        connection.execute("DELETE FROM admin_sessions")
