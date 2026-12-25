from alembic import op

revision = "0006"
down_revision = "0005"


def upgrade() -> None:
    op.execute(
        "CREATE TABLE delivery_points ("
        "id INTEGER PRIMARY KEY, "
        "bag_address_id TEXT NOT NULL UNIQUE, "
        "street TEXT NOT NULL, "
        "number INTEGER NOT NULL, "
        "letter TEXT NOT NULL, "
        "addition TEXT NOT NULL, "
        "postcode TEXT NOT NULL, "
        "city TEXT NOT NULL, "
        "latitude REAL NOT NULL, "
        "longitude REAL NOT NULL)"
    )
    op.execute(
        "CREATE TABLE line_mappings ("
        "municipality TEXT NOT NULL, "
        "street TEXT NOT NULL, "
        "number INTEGER NOT NULL, "
        "addition TEXT NOT NULL, "
        "delivery_point_id INTEGER NOT NULL REFERENCES delivery_points (id), "
        "PRIMARY KEY (municipality, street, number, addition))"
    )
    op.execute(
        "CREATE TABLE district_municipalities ("
        "district_code TEXT PRIMARY KEY, "
        "municipality TEXT NOT NULL)"
    )
    op.execute(
        "ALTER TABLE stops ADD COLUMN delivery_point_id INTEGER REFERENCES delivery_points (id)"
    )
