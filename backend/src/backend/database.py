import os
import sqlite3
from collections.abc import Generator
from contextlib import closing, contextmanager
from pathlib import Path

from alembic import command
from alembic.config import Config

MIGRATIONS_PATH = Path(__file__).parent / "migrations"


def database_path_from_env() -> Path:
    return Path(os.environ.get("DATABASE_PATH", "newspaper-router.db"))


def migrate(database_path: Path) -> None:
    """Create the SQLite file if missing and bring it to the latest migration."""
    config = Config()
    config.set_main_option("script_location", str(MIGRATIONS_PATH))
    config.set_main_option("sqlalchemy.url", f"sqlite:///{database_path}")
    command.upgrade(config, "head")


@contextmanager
def transaction(database_path: Path) -> Generator[sqlite3.Connection]:
    """Open a connection with named rows, commit on success, roll back on error, then close."""
    with closing(sqlite3.connect(database_path)) as connection, connection:
        connection.row_factory = sqlite3.Row
        yield connection
