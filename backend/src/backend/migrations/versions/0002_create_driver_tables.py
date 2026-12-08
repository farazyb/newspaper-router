from alembic import op

revision = "0002"
down_revision = "0001"


def upgrade() -> None:
    op.execute(
        "CREATE TABLE drivers ("
        "id INTEGER PRIMARY KEY, "
        "code TEXT NOT NULL UNIQUE, "
        "name TEXT NOT NULL, "
        "revoked INTEGER NOT NULL DEFAULT 0)"
    )
    op.execute(
        "CREATE TABLE invites ("
        "code_hash TEXT PRIMARY KEY, "
        "driver_id INTEGER NOT NULL REFERENCES drivers (id), "
        "expires TEXT NOT NULL, "
        "used INTEGER NOT NULL DEFAULT 0)"
    )
