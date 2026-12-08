from alembic import op

revision = "0003"
down_revision = "0002"


def upgrade() -> None:
    op.execute(
        "CREATE TABLE devices ("
        "session_hash TEXT PRIMARY KEY, "
        "driver_id INTEGER NOT NULL REFERENCES drivers (id), "
        "created TEXT NOT NULL, "
        "last_seen TEXT NOT NULL, "
        "user_agent TEXT NOT NULL)"
    )
