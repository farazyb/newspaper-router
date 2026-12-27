import json
import sqlite3
from datetime import date
from itertools import groupby
from operator import itemgetter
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

    def find_day(self, driver_id: int, day_id: int) -> Day | None:
        with transaction(self.database_path) as connection:
            days = read_days(
                connection, "WHERE days.id = ? AND days.driver_id = ?", (day_id, driver_id)
            )
        return days[0] if days else None

    def find_mapped_delivery_point(
        self, municipality: str, bag_address_id: str
    ) -> DeliveryPoint | None:
        with transaction(self.database_path) as connection:
            row = connection.execute(
                "SELECT delivery_points.* FROM delivery_points"
                " JOIN line_mappings ON line_mappings.delivery_point_id = delivery_points.id"
                " WHERE municipality = ? AND bag_address_id = ?",
                (municipality, bag_address_id),
            ).fetchone()
        return None if row is None else read_delivery_point(row)

    def resolve_line(
        self,
        district_code: str,
        municipality: str,
        street: str,
        house_number: HouseNumber,
        point: DeliveryPoint,
    ) -> DeliveryPoint:
        line = (municipality, street, house_number.number, house_number.addition)
        with transaction(self.database_path) as connection:
            remember_municipality(connection, district_code, municipality)
            map_line(connection, line, keep_point(connection, point))
            mapped_id = find_mapped_id(connection, line)
            stops = connection.execute(
                "SELECT stops.day_id, position, number FROM stops"
                " JOIN days ON days.id = stops.day_id"
                " JOIN district_municipalities USING (district_code)"
                " WHERE municipality = ? AND street = ? AND delivery_point_id IS NULL",
                (municipality, street),
            ).fetchall()
            connection.executemany(
                "UPDATE stops SET delivery_point_id = ? WHERE day_id = ? AND position = ?",
                [
                    (mapped_id, stop["day_id"], stop["position"])
                    for stop in stops
                    if read_house_number(stop["number"]) == house_number
                ],
            )
            row = connection.execute(
                "SELECT * FROM delivery_points WHERE id = ?", (mapped_id,)
            ).fetchone()
        return read_delivery_point(row)

    def save_day(self, driver_id: int, route_list: RouteList, municipality: str) -> Day:
        with transaction(self.database_path) as connection:
            remember_municipality(connection, route_list.district_code, municipality)
            day_id = connection.execute(
                "INSERT INTO days (driver_id, district_code, district_name, delivery_date,"
                " mutations) VALUES (?, ?, ?, ?, ?)"
                " ON CONFLICT (driver_id, district_code, delivery_date)"
                " DO UPDATE SET district_name = excluded.district_name,"
                " mutations = excluded.mutations RETURNING id",
                (
                    driver_id,
                    route_list.district_code,
                    route_list.district_name,
                    route_list.delivery_date.isoformat(),
                    json.dumps(route_list.mutations),
                ),
            ).fetchone()["id"]
            connection.execute("DELETE FROM stops WHERE day_id = ?", (day_id,))
            for position, stop in enumerate(route_list.stops):
                point_id = self.save_line(connection, municipality, stop)
                connection.execute(
                    "INSERT INTO stops (day_id, position, street, number, titles, notes,"
                    " new_subscriber, delivery_point_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    (
                        day_id,
                        position,
                        stop.street,
                        stop.number,
                        json.dumps([title.model_dump() for title in stop.titles]),
                        json.dumps(stop.notes),
                        stop.new_subscriber,
                        point_id,
                    ),
                )
            return read_days(connection, "WHERE days.id = ?", (day_id,))[0]

    def save_line(
        self, connection: sqlite3.Connection, municipality: str, stop: Stop
    ) -> int | None:
        """Keep the stop's delivery point and map its line to it; return the point's id.

        For a stop without one, return the id its line is mapped to, or None.
        """
        house_number = read_house_number(stop.number)
        line = (municipality, stop.street, house_number.number, house_number.addition)
        if stop.delivery_point is None:
            return find_mapped_id(connection, line)
        point_id = keep_point(connection, stop.delivery_point)
        map_line(connection, line, point_id)
        return point_id

    def list_days(self, driver_id: int | None, limit: int) -> list[Day]:
        with transaction(self.database_path) as connection:
            return read_days(
                connection,
                "WHERE ? IS NULL OR days.driver_id = ?"
                " ORDER BY delivery_date DESC, district_code, drivers.code LIMIT ?",
                (driver_id, driver_id, limit),
            )


Line = tuple[str, str, int, str]
"""Municipality, street as printed, house number and addition."""


def remember_municipality(
    connection: sqlite3.Connection, district_code: str, municipality: str
) -> None:
    """Keep the district's municipality unless one is remembered already."""
    connection.execute(
        "INSERT INTO district_municipalities (district_code, municipality) VALUES (?, ?)"
        " ON CONFLICT (district_code) DO NOTHING",
        (district_code, municipality),
    )


def keep_point(connection: sqlite3.Connection, point: DeliveryPoint) -> int:
    """Add the delivery point unless its BAG address is kept already; return the kept id."""
    connection.execute(
        f"INSERT INTO delivery_points ({DELIVERY_POINT_COLUMNS})"
        " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (bag_address_id) DO NOTHING",
        tuple(point.model_dump().values()),
    )
    return connection.execute(
        "SELECT id FROM delivery_points WHERE bag_address_id = ?", (point.bag_address_id,)
    ).fetchone()["id"]


def map_line(connection: sqlite3.Connection, line: Line, point_id: int) -> None:
    """Map the line to the delivery point unless it is mapped already."""
    connection.execute(
        "INSERT INTO line_mappings (municipality, street, number, addition, delivery_point_id)"
        " VALUES (?, ?, ?, ?, ?) ON CONFLICT DO NOTHING",
        (*line, point_id),
    )


def find_mapped_id(connection: sqlite3.Connection, line: Line) -> int | None:
    row = connection.execute(
        "SELECT delivery_point_id FROM line_mappings"
        " WHERE municipality = ? AND street = ? AND number = ? AND addition = ?",
        line,
    ).fetchone()
    return None if row is None else row["delivery_point_id"]


def read_days(
    connection: sqlite3.Connection, selection: str, parameters: tuple[int | None, ...]
) -> list[Day]:
    """Read the days `selection` picks, with their stops and delivery points, in one query.

    `selection` is the SQL after the days and drivers join: a `WHERE` clause and what follows.
    """
    rows = connection.execute(
        "WITH listed AS (SELECT days.id, drivers.code AS driver_code, district_code,"
        " district_name, delivery_date, mutations"
        f" FROM days JOIN drivers ON drivers.id = days.driver_id {selection})"
        " SELECT listed.*, stops.street AS printed_street, stops.number AS printed_number,"
        " titles, notes, new_subscriber, delivery_point_id, bag_address_id, delivery_points.street,"
        " delivery_points.number, letter, addition, postcode, city, latitude, longitude"
        " FROM listed JOIN stops ON stops.day_id = listed.id"
        " LEFT JOIN delivery_points ON delivery_points.id = stops.delivery_point_id"
        " ORDER BY delivery_date DESC, district_code, driver_code, position",
        parameters,
    ).fetchall()
    return [read_day(list(day_rows)) for _, day_rows in groupby(rows, itemgetter("id"))]


def read_day(rows: list[sqlite3.Row]) -> Day:
    first = rows[0]
    return Day(
        id=first["id"],
        driver_code=first["driver_code"],
        district_code=first["district_code"],
        district_name=first["district_name"],
        delivery_date=date.fromisoformat(first["delivery_date"]),
        stops=[read_stop(row) for row in rows],
        mutations=json.loads(first["mutations"]),
    )


def read_delivery_point(row: sqlite3.Row) -> DeliveryPoint:
    return DeliveryPoint(**{name: row[name] for name in DeliveryPoint.model_fields})


def read_stop(row: sqlite3.Row) -> Stop:
    point = None if row["delivery_point_id"] is None else read_delivery_point(row)
    return Stop(
        street=row["printed_street"],
        number=row["printed_number"],
        titles=json.loads(row["titles"]),
        notes=json.loads(row["notes"]),
        new_subscriber=row["new_subscriber"],
        delivery_point=point,
    )
