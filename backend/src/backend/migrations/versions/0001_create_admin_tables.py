from alembic import op

revision = "0001"
down_revision = None


def upgrade() -> None:
    op.execute(
        "CREATE TABLE admin (id INTEGER PRIMARY KEY CHECK (id = 1), password_hash TEXT NOT NULL)"
    )
    op.execute(
        "CREATE TABLE admin_sessions ("
        "session_hash TEXT PRIMARY KEY, "
        "created TEXT NOT NULL, "
        "last_seen TEXT NOT NULL)"
    )
