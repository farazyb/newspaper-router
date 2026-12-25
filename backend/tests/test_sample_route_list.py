"""The private sample sheet, when cloned into `specs/samples`, reads as its totals table counts."""

from collections import Counter
from pathlib import Path
from typing import Any

import pytest
from conftest import join_phone, share
from fastapi import FastAPI
from fastapi.testclient import TestClient

SAMPLE = Path(__file__).parents[2] / "specs" / "samples" / "Almere Poort wijk 900.pdf"


@pytest.fixture
def storage() -> str:
    """Keep what the sheet holds in memory, so none of it is written to disk."""
    return "memory"


def summarize(day: dict[str, Any]) -> dict[str, object]:
    """Reduce a day to counts, so that a failure prints no name or address."""
    titles = [title for stop in day["stops"] for title in stop["titles"]]
    subscribers = Counter(title["code"] for title in titles if title["count"] is None)
    shops: Counter[str] = Counter()
    for title in titles:
        if title["count"] is not None:
            shops[title["code"]] += title["count"]
    return {
        "stops": len(day["stops"]),
        "newspaper lines": len(titles),
        "stops with a note": sum(1 for stop in day["stops"] if stop["notes"]),
        "new subscribers": sum(1 for stop in day["stops"] if stop["new_subscriber"]),
        "other mutations": len(day["mutations"]),
        "subscriber and shop copies": {code: (subscribers[code], shops[code]) for code in shops},
    }


@pytest.mark.skipif(not SAMPLE.exists(), reason="the private sample sheet is not cloned")
def test_the_sample_sheet_reads_as_many_stops_lines_and_copies_as_it_prints(
    app: FastAPI, logged_in_client: TestClient
) -> None:
    phone = join_phone(app, logged_in_client, "Anna")

    status, day = share(phone, SAMPLE.read_bytes())

    assert status == 200
    assert summarize(day) == {
        "stops": 157,
        "newspaper lines": 180,
        "stops with a note": 2,
        "new subscribers": 1,
        "other mutations": 0,
        "subscriber and shop copies": {
            "TEL": (46, 4),
            "NRC": (30, 1),
            "AD": (12, 3),
            "HFD": (17, 2),
            "TR": (9, 2),
            "VK": (41, 4),
            "HP": (18, 3),
        },
    }
