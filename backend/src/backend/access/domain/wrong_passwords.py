from datetime import datetime, timedelta

MAX_WRONG_PASSWORDS = 5
WRONG_PASSWORD_WINDOW = timedelta(minutes=15)


class WrongPasswords:
    """Times of wrong admin passwords, kept in memory until the process restarts."""

    def __init__(self) -> None:
        self.times: list[datetime] = []

    def within_window(self, now: datetime) -> list[datetime]:
        return [time for time in self.times if now - time < WRONG_PASSWORD_WINDOW]

    def is_limit_reached(self, now: datetime) -> bool:
        return len(self.within_window(now)) >= MAX_WRONG_PASSWORDS

    def add(self, now: datetime) -> None:
        self.times = [*self.within_window(now), now]
