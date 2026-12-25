from alembic import op

revision = "0007"
down_revision = "0006"


def upgrade() -> None:
    op.execute("ALTER TABLE stops ADD COLUMN notes TEXT NOT NULL DEFAULT '[]'")
    op.execute("ALTER TABLE stops ADD COLUMN new_subscriber INTEGER NOT NULL DEFAULT 0")
    op.execute("ALTER TABLE days ADD COLUMN mutations TEXT NOT NULL DEFAULT '[]'")
    op.execute(
        "UPDATE stops SET titles = (SELECT json_group_array("
        "json_object('code', value, 'count', NULL, 'days', '', 'name', ''))"
        " FROM json_each(stops.titles))"
    )
    drop_cities_from_streets()


def drop_cities_from_streets() -> None:
    """Rewrite streets saved as 'STREET, CITY' to the street alone, as route lists are now read.

    Without it an address picked for such a line is not found again. Where the line without
    the city has a pick too, that one is kept.
    """
    without_city = "substr(street, 1, instr(street, ',') - 1)"
    with_city = "instr(street, ',') > 0"
    op.execute(f"UPDATE stops SET street = {without_city} WHERE {with_city}")
    op.execute(f"UPDATE OR IGNORE line_mappings SET street = {without_city} WHERE {with_city}")
    op.execute(f"DELETE FROM line_mappings WHERE {with_city}")
