import os
from pathlib import Path


def database_path_from_env() -> Path:
    return Path(os.environ.get("DATABASE_PATH", "newspaper-router.db"))
