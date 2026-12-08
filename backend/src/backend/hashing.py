import hashlib


def hash_secret(secret: str) -> str:
    """Return the SHA-256 hex digest of a secret, the form secrets are stored in."""
    return hashlib.sha256(secret.encode()).hexdigest()
