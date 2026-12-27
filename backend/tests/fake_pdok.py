"""Fake PDOK Locatieserver for the Android device test and the end-to-end tests: answers searches with saved PDOK answers.

Run with `uv run python backend/tests/fake_pdok.py <port>` and point the backend's `PDOK_URL` at it.
"""

import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

FIXTURES = Path(__file__).parent / "fixtures" / "pdok"

SAVED_ANSWERS = {
    "Almere Poort": "districts-almere-poort",
    "LISELOTT LINSENHOFFSTR 3": "address-liselott-linsenhoffstr-3",
    "LISELOTT LINSENHOFFSTR 10": "address-liselott-linsenhoffstr-10",
    "AUDRE LORDESTR 1": "suggestions-audre-lordestr-1",
    'nummeraanduiding_id:"0034200000111452"': "address-id-0034200000111452",
}


class FakePdok(BaseHTTPRequestHandler):
    """Answers `GET /free?q=...` with the saved answer for `q` or for an `fq` filter, or no hits."""

    def do_GET(self) -> None:
        query = parse_qs(urlparse(self.path).query)
        asked = [*query.get("q", []), *query.get("fq", [])]
        answer = next((SAVED_ANSWERS[one] for one in asked if one in SAVED_ANSWERS), "address-none")
        body = (FIXTURES / f"{answer}.json").read_bytes()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


if __name__ == "__main__":
    ThreadingHTTPServer(("127.0.0.1", int(sys.argv[1])), FakePdok).serve_forever()
