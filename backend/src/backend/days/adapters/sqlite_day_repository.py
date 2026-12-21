from pathlib import Path

from backend.days.domain.day import Day
from backend.days.domain.route_list import RouteList


class SqliteDayRepository:
    """Day repository in a SQLite file migrated by Alembic."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def save_day(self, driver_id: int, route_list: RouteList) -> Day:
        raise NotImplementedError

    def list_days(self, driver_id: int | None) -> list[Day]:
        raise NotImplementedError
