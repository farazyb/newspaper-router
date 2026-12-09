import io
import re
import sys
import tokenize
from collections.abc import Callable, Iterator
from functools import partial
from pathlib import Path

TYPESCRIPT_STRING = r"""'(?:\\.|[^'\\\n])*'|"(?:\\.|[^"\\\n])*"|`(?:\\.|[^`\\])*`"""
TYPESCRIPT_JSDOC = r"/\*\*.*?\*/"
TYPESCRIPT_BEFORE_REGEX_LITERAL = r"(?:(?<=[(,=:\[!&|?{;>])|(?<=\breturn))\s*"
TYPESCRIPT_REGEX_CHARACTER_CLASS = r"\[(?:\\.|[^\]\\\n])*\]"
TYPESCRIPT_REGEX_LITERAL = (
    rf"{TYPESCRIPT_BEFORE_REGEX_LITERAL}/(?![/*])"
    rf"(?:\\.|{TYPESCRIPT_REGEX_CHARACTER_CLASS}|[^/\\\n\[])+/"
)
TYPESCRIPT_COMMENT = re.compile(
    rf"{TYPESCRIPT_STRING}|{TYPESCRIPT_JSDOC}|{TYPESCRIPT_REGEX_LITERAL}"
    r"|(?P<comment>//[^\n]*|/\*.*?\*/)",
    re.DOTALL,
)
KOTLIN_RAW_STRING = r'""".*?"""'
KOTLIN_COMMENT = re.compile(
    rf"{KOTLIN_RAW_STRING}|{TYPESCRIPT_STRING}|{TYPESCRIPT_JSDOC}"
    r"|(?P<comment>//[^\n]*|/\*.*?\*/)",
    re.DOTALL,
)
HTML_COMMENT = re.compile(r"(?P<comment><!--.*?-->)", re.DOTALL)
CSS_COMMENT = re.compile(r"(?P<comment>/\*.*?\*/)", re.DOTALL)


def find_python_comment_lines(text: str) -> Iterator[int]:
    for token in tokenize.generate_tokens(io.StringIO(text).readline):
        if token.type == tokenize.COMMENT:
            yield token.start[0]


def find_pattern_comment_lines(pattern: re.Pattern[str], text: str) -> Iterator[int]:
    for match in pattern.finditer(text):
        if match.group("comment"):
            yield text.count("\n", 0, match.start()) + 1


COMMENT_FINDERS: dict[str, Callable[[str], Iterator[int]]] = {
    ".py": find_python_comment_lines,
    ".ts": partial(find_pattern_comment_lines, TYPESCRIPT_COMMENT),
    ".kt": partial(find_pattern_comment_lines, KOTLIN_COMMENT),
    ".kts": partial(find_pattern_comment_lines, KOTLIN_COMMENT),
    ".html": partial(find_pattern_comment_lines, HTML_COMMENT),
    ".css": partial(find_pattern_comment_lines, CSS_COMMENT),
}


def main(argv: list[str] | None = None) -> int:
    """Check the given files for comments and return the process exit code."""
    paths = sys.argv[1:] if argv is None else argv
    exit_code = 0
    for path in paths:
        find_comment_lines = COMMENT_FINDERS.get(Path(path).suffix)
        if find_comment_lines is None:
            continue
        for line in find_comment_lines(Path(path).read_text()):
            print(f"{path}:{line}: comment not allowed")
            exit_code = 1
    return exit_code
