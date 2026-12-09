from alembic import op

revision = "0004"
down_revision = "0003"


def upgrade() -> None:
    op.execute(
        "CREATE TABLE devices_with_id ("
        "id INTEGER PRIMARY KEY AUTOINCREMENT, "
        "session_hash TEXT NOT NULL UNIQUE, "
        "driver_id INTEGER NOT NULL REFERENCES drivers (id), "
        "created TEXT NOT NULL, "
        "last_seen TEXT NOT NULL, "
        "user_agent TEXT NOT NULL)"
    )
    op.execute(
        "INSERT INTO devices_with_id (session_hash, driver_id, created, last_seen, user_agent)"
        " SELECT session_hash, driver_id, created, last_seen, user_agent FROM devices"
        " ORDER BY created, rowid"
    )
    op.execute("DROP TABLE devices")
    op.execute("ALTER TABLE devices_with_id RENAME TO devices")
