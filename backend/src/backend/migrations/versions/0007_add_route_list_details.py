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
