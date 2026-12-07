from collections.abc import Callable
from pathlib import Path

from backend.admin import hash_password
from backend.database import migrate, transaction


def main(prompt: Callable[[str], str], database_path: Path) -> None:
    """Ask for a new admin password and store its hash."""
    password = prompt("New admin password: ")
    migrate(database_path)
    with transaction(database_path) as connection:
        connection.execute(
            "INSERT OR REPLACE INTO admin (id, password_hash) VALUES (1, ?)",
            (hash_password(password),),
        )
