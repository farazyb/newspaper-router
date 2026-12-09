import os
import sqlite3
from collections.abc import Generator
from contextlib import closing, contextmanager
from pathlib import Path

from alembic import command
from alembic.config import Config

MIGRATIONS_PATH = Path(__file__).parent / "migrations"
DEFAULT_DATABASE_PATH = Path(__file__).resolve().parents[3] / "newspaper-router.db"


def database_path_from_env() -> Path:
    """Return the database file from `DATABASE_PATH`, or the one at the repository root."""
    return Path(os.environ.get("DATABASE_PATH", DEFAULT_DATABASE_PATH))


def migrate(database_path: Path, revision: str = "head") -> None:
    """Create the SQLite file if missing and bring it to `revision`, by default the latest."""
    config = Config()
    config.set_main_option("script_location", str(MIGRATIONS_PATH))
    config.set_main_option("sqlalchemy.url", f"sqlite:///{database_path}")
    command.upgrade(config, revision)


@contextmanager
def transaction(database_path: Path) -> Generator[sqlite3.Connection]:
    """Open a connection with named rows, commit on success, roll back on error, then close."""
    with closing(sqlite3.connect(database_path)) as connection, connection:
        connection.row_factory = sqlite3.Row
        yield connection
