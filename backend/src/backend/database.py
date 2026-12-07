import os
import sqlite3
from collections.abc import Generator
from contextlib import closing, contextmanager
from pathlib import Path
from typing import Annotated

from alembic import command
from alembic.config import Config
from fastapi import Depends, Request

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
    """Open a connection, commit on success, roll back on error, close at the end."""
    with closing(sqlite3.connect(database_path)) as connection, connection:
        yield connection


def get_database_path(request: Request) -> Path:
    return request.app.state.database_path


DatabasePath = Annotated[Path, Depends(get_database_path)]
