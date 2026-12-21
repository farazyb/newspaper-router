import json
import sqlite3
from datetime import date
from pathlib import Path

from backend.database import transaction
from backend.days.domain.day import Day
from backend.days.domain.route_list import RouteList
from backend.days.domain.stop import Stop


class SqliteDayRepository:
    """Day repository in a SQLite file migrated by Alembic."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def save_day(self, driver_id: int, route_list: RouteList) -> Day:
        with transaction(self.database_path) as connection:
            day_id = connection.execute(
                "INSERT INTO days (driver_id, district_code, district_name, delivery_date)"
                " VALUES (?, ?, ?, ?)"
                " ON CONFLICT (driver_id, district_code, delivery_date)"
                " DO UPDATE SET district_name = excluded.district_name RETURNING id",
                (
                    driver_id,
                    route_list.district_code,
                    route_list.district_name,
                    route_list.delivery_date.isoformat(),
                ),
            ).fetchone()["id"]
            connection.execute("DELETE FROM stops WHERE day_id = ?", (day_id,))
            connection.executemany(
                "INSERT INTO stops (day_id, position, street, number, titles)"
                " VALUES (?, ?, ?, ?, ?)",
                [
                    (day_id, position, stop.street, stop.number, json.dumps(stop.titles))
                    for position, stop in enumerate(route_list.stops)
                ],
            )
            driver_code = connection.execute(
                "SELECT code FROM drivers WHERE id = ?", (driver_id,)
            ).fetchone()["code"]
        return Day(**route_list.model_dump(), driver_code=driver_code)

    def list_days(self, driver_id: int | None) -> list[Day]:
        with transaction(self.database_path) as connection:
            rows = connection.execute(
                "SELECT days.id, drivers.code AS driver_code, district_code, district_name,"
                " delivery_date FROM days JOIN drivers ON drivers.id = days.driver_id"
                " WHERE ? IS NULL OR days.driver_id = ?"
                " ORDER BY delivery_date DESC, district_code, drivers.code",
                (driver_id, driver_id),
            ).fetchall()
            return [self.read_day(connection, row) for row in rows]

    def read_day(self, connection: sqlite3.Connection, row: sqlite3.Row) -> Day:
        stop_rows = connection.execute(
            "SELECT street, number, titles FROM stops WHERE day_id = ? ORDER BY position",
            (row["id"],),
        ).fetchall()
        return Day(
            driver_code=row["driver_code"],
            district_code=row["district_code"],
            district_name=row["district_name"],
            delivery_date=date.fromisoformat(row["delivery_date"]),
            stops=[
                Stop(
                    street=stop["street"], number=stop["number"], titles=json.loads(stop["titles"])
                )
                for stop in stop_rows
            ],
        )
