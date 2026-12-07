from collections.abc import Callable
from pathlib import Path


def main(prompt: Callable[[str], str], database_path: Path) -> None:
    """Ask for a new admin password twice and store it."""
