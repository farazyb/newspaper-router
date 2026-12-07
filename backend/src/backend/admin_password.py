from collections.abc import Callable
from pathlib import Path

from backend.admin import hash_password
from backend.database import migrate, transaction


def main(prompt: Callable[[str], str], database_path: Path) -> None:
    """Ask for a new admin password twice and store its hash; exit with an error on a mismatch."""
    password = prompt("New admin password: ")
    if prompt("Repeat the password: ") != password:
        raise SystemExit("The passwords differ. Nothing was changed.")
    migrate(database_path)
    with transaction(database_path) as connection:
        connection.execute(
            "INSERT OR REPLACE INTO admin (id, password_hash) VALUES (1, ?)",
            (hash_password(password),),
        )
        connection.execute("DELETE FROM admin_sessions")
