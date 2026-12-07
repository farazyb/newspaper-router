import getpass
import sys
from collections.abc import Callable

from backend.admin import hash_password
from backend.admin_repository import AdminRepository, open_admin_repository


def read_password(label: str) -> str:
    """Read a password with hidden input from a terminal, or one line from piped input."""
    if sys.stdin.isatty():
        return getpass.getpass(label)
    return sys.stdin.readline().rstrip("\n")


def main(
    prompt: Callable[[str], str] = read_password,
    admin_repository: AdminRepository | None = None,
) -> None:
    """Ask for a new admin password twice and store its hash; exit with an error on a mismatch."""
    password = prompt("New admin password: ")
    if prompt("Repeat the password: ") != password:
        raise SystemExit("The passwords differ. Nothing was changed.")
    (admin_repository or open_admin_repository()).replace_password_hash(hash_password(password))
