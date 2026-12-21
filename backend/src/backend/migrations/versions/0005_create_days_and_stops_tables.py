from alembic import op

revision = "0005"
down_revision = "0004"


def upgrade() -> None:
    op.execute(
        "CREATE TABLE days ("
        "id INTEGER PRIMARY KEY, "
        "driver_id INTEGER NOT NULL REFERENCES drivers (id), "
        "district_code TEXT NOT NULL, "
        "district_name TEXT NOT NULL, "
        "delivery_date TEXT NOT NULL, "
        "UNIQUE (driver_id, district_code, delivery_date))"
    )
    op.execute(
        "CREATE TABLE stops ("
        "day_id INTEGER NOT NULL REFERENCES days (id) ON DELETE CASCADE, "
        "position INTEGER NOT NULL, "
        "street TEXT NOT NULL, "
        "number TEXT NOT NULL, "
        "titles TEXT NOT NULL, "
        "PRIMARY KEY (day_id, position))"
    )
