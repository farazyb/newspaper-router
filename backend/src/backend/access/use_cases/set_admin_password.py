from backend.access.domain.password import hash_password
from backend.access.ports.admin_repository import AdminRepository


def set_admin_password(password: str, admin_repository: AdminRepository) -> None:
    """Store a new admin password, which ends every admin session."""
    admin_repository.replace_password_hash(hash_password(password))
