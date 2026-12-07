import io
import sys
import tokenize
from collections.abc import Iterator
from pathlib import Path


def find_python_comment_lines(text: str) -> Iterator[int]:
    for token in tokenize.generate_tokens(io.StringIO(text).readline):
        if token.type == tokenize.COMMENT:
            yield token.start[0]


def main(argv: list[str] | None = None) -> int:
    """Check the given files for comments and return the process exit code."""
    paths = sys.argv[1:] if argv is None else argv
    exit_code = 0
    for path in paths:
        for line in find_python_comment_lines(Path(path).read_text()):
            print(f"{path}:{line}: comment not allowed")
            exit_code = 1
    return exit_code
