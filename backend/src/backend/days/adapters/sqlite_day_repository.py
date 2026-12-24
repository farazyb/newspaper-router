import json
import sqlite3
from datetime import date
from pathlib import Path

from backend.database import transaction
from backend.days.domain.day import Day
from backend.days.domain.delivery_point import DeliveryPoint
from backend.days.domain.house_number import HouseNumber, read_house_number
from backend.days.domain.route_list import RouteList
from backend.days.domain.stop import Stop

DELIVERY_POINT_COLUMNS = (
    "bag_address_id, street, number, letter, addition, postcode, city, latitude, longitude"
)


class SqliteDayRepository:
    """Day repository in a SQLite file migrated by Alembic."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = database_path

    def find_municipality(self, district_code: str) -> str | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "SELECT municipality FROM district_municipalities WHERE district_code = ?",
                (district_code,),
            ).fetchone()
        return None if row is None else row["municipality"]

    def find_delivery_point(
        self, municipality: str, street: str, house_number: HouseNumber
    ) -> DeliveryPoint | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "SELECT delivery_points.* FROM line_mappings"
                " JOIN delivery_points ON delivery_points.id = line_mappings.delivery_point_id"
                " WHERE municipality = ? AND line_mappings.street = ?"
                " AND line_mappings.number = ? AND line_mappings.addition = ?",
                (municipality, street, house_number.number, house_number.addition),
            ).fetchone()
        return None if row is None else read_delivery_point(row)

    def save_day(self, driver_id: int, route_list: RouteList, municipality: str) -> Day:
        with transaction(self.database_path) as connection:
            connection.execute(
                "INSERT INTO district_municipalities (district_code, municipality) VALUES (?, ?)"
                " ON CONFLICT (district_code) DO NOTHING",
                (route_list.district_code, municipality),
            )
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
            for position, stop in enumerate(route_list.stops):
                point_id = self.save_line(connection, municipality, stop)
                connection.execute(
                    "INSERT INTO stops (day_id, position, street, number, titles,"
                    " delivery_point_id) VALUES (?, ?, ?, ?, ?, ?)",
                    (day_id, position, stop.street, stop.number, json.dumps(stop.titles), point_id),
                )
            row = connection.execute(
                "SELECT days.id, drivers.code AS driver_code, district_code, district_name,"
                " delivery_date FROM days JOIN drivers ON drivers.id = days.driver_id"
                " WHERE days.id = ?",
                (day_id,),
            ).fetchone()
            return self.read_day(connection, row)

    def save_line(
        self, connection: sqlite3.Connection, municipality: str, stop: Stop
    ) -> int | None:
        """Keep the stop's delivery point and map its line to it; return the point's id."""
        point = stop.delivery_point
        if point is None:
            return None
        connection.execute(
            f"INSERT INTO delivery_points ({DELIVERY_POINT_COLUMNS})"
            " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (bag_address_id) DO NOTHING",
            tuple(point.model_dump().values()),
        )
        point_id = connection.execute(
            "SELECT id FROM delivery_points WHERE bag_address_id = ?", (point.bag_address_id,)
        ).fetchone()["id"]
        house_number = read_house_number(stop.number)
        connection.execute(
            "INSERT INTO line_mappings (municipality, street, number, addition, delivery_point_id)"
            " VALUES (?, ?, ?, ?, ?) ON CONFLICT DO NOTHING",
            (municipality, stop.street, house_number.number, house_number.addition, point_id),
        )
        return point_id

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
            "SELECT stops.street AS printed_street, stops.number AS printed_number, titles,"
            " delivery_point_id, bag_address_id, delivery_points.street, delivery_points.number,"
            " letter, addition, postcode, city, latitude, longitude FROM stops"
            " LEFT JOIN delivery_points ON delivery_points.id = stops.delivery_point_id"
            " WHERE day_id = ? ORDER BY position",
            (row["id"],),
        ).fetchall()
        return Day(
            driver_code=row["driver_code"],
            district_code=row["district_code"],
            district_name=row["district_name"],
            delivery_date=date.fromisoformat(row["delivery_date"]),
            stops=[read_stop(stop) for stop in stop_rows],
        )


def read_delivery_point(row: sqlite3.Row) -> DeliveryPoint:
    return DeliveryPoint(**{name: row[name] for name in DeliveryPoint.model_fields})


def read_stop(row: sqlite3.Row) -> Stop:
    point = None if row["delivery_point_id"] is None else read_delivery_point(row)
    return Stop(
        street=row["printed_street"],
        number=row["printed_number"],
        titles=json.loads(row["titles"]),
        delivery_point=point,
    )
