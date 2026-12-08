from backend.access.ports.admin_repository import AdminRepository
from backend.hashing import hash_secret


def log_out(session_id: str, admin_repository: AdminRepository) -> None:
    """End the admin session with this id."""
    admin_repository.delete_session(hash_secret(session_id))
