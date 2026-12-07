from pathlib import Path

import pytest

from tools.check_comments import main


def test_python_hash_comment_fails_naming_file_and_line(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "module.py"
    source.write_text("x = 1\n# explain x\n")

    assert main([str(source)]) == 1
    assert f"{source}:2" in capsys.readouterr().out
