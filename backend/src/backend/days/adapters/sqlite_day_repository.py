import json
import sqlite3
from datetime import date
from itertools import groupby
from operator import itemgetter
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

    def list_days(self, driver_id: int | None, limit: int) -> list[Day]:
        with transaction(self.database_path) as connection:
            rows = connection.execute(
                "WITH listed AS (SELECT days.id, drivers.code AS driver_code, district_code,"
                " district_name, delivery_date"
                " FROM days JOIN drivers ON drivers.id = days.driver_id"
                " WHERE ? IS NULL OR days.driver_id = ?"
                " ORDER BY delivery_date DESC, district_code, drivers.code LIMIT ?)"
                " SELECT listed.*, street, number, titles FROM listed"
                " JOIN stops ON stops.day_id = listed.id"
                " ORDER BY delivery_date DESC, district_code, driver_code, position",
                (driver_id, driver_id, limit),
            ).fetchall()
        return [read_day(list(day_rows)) for _, day_rows in groupby(rows, itemgetter("id"))]


def read_day(rows: list[sqlite3.Row]) -> Day:
    first = rows[0]
    return Day(
        driver_code=first["driver_code"],
        district_code=first["district_code"],
        district_name=first["district_name"],
        delivery_date=date.fromisoformat(first["delivery_date"]),
        stops=[
            Stop(street=row["street"], number=row["number"], titles=json.loads(row["titles"]))
            for row in rows
        ],
    )
