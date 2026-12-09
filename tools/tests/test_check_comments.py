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


def test_python_docstring_passes(tmp_path: Path) -> None:
    source = tmp_path / "module.py"
    source.write_text('def answer() -> int:\n    """Return the answer."""\n    return 42\n')

    assert main([str(source)]) == 0


def test_config_files_are_not_checked(tmp_path: Path) -> None:
    source = tmp_path / "settings.yaml"
    source.write_text("name: demo\n# explain name\n")

    assert main([str(source)]) == 0


def test_typescript_line_comment_fails_naming_file_and_line(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "module.ts"
    source.write_text("const x = 1;\n// explain x\n")

    assert main([str(source)]) == 1
    assert f"{source}:2" in capsys.readouterr().out


def test_typescript_block_comment_fails_naming_its_first_line(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "module.ts"
    source.write_text("const x = 1;\n/* explain\n   x */\n")

    assert main([str(source)]) == 1
    assert f"{source}:2" in capsys.readouterr().out


def test_typescript_jsdoc_passes(tmp_path: Path) -> None:
    source = tmp_path / "module.ts"
    source.write_text("/** Return the answer. */\nexport const answer = 42;\n")

    assert main([str(source)]) == 0


def test_typescript_slashes_inside_a_string_pass(tmp_path: Path) -> None:
    source = tmp_path / "module.ts"
    source.write_text("const baseUrl = 'http://localhost:8100';\n")

    assert main([str(source)]) == 0


def test_typescript_slashes_inside_a_regex_literal_pass(tmp_path: Path) -> None:
    source = tmp_path / "module.ts"
    source.write_text("const browsers = [[/Safari\\//, 'Safari']];\n")

    assert main([str(source)]) == 0


def test_typescript_slashes_inside_a_regex_literal_after_an_arrow_pass(tmp_path: Path) -> None:
    source = tmp_path / "module.ts"
    source.write_text("const isSafari = (agent: string) => /Safari\\//.test(agent);\n")

    assert main([str(source)]) == 0


def test_typescript_slashes_inside_a_returned_regex_literal_pass(tmp_path: Path) -> None:
    source = tmp_path / "module.ts"
    source.write_text("function safari() {\n  return /Safari\\//;\n}\n")

    assert main([str(source)]) == 0


def test_typescript_line_comment_after_a_division_after_a_brace_fails(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "module.ts"
    source.write_text("const n = class {} / 2; // explain n\n")

    assert main([str(source)]) == 1
    assert f"{source}:1" in capsys.readouterr().out


def test_typescript_line_comment_after_a_division_fails(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "module.ts"
    source.write_text("const half = total / 2; // explain half\n")

    assert main([str(source)]) == 1
    assert f"{source}:1" in capsys.readouterr().out


def test_html_comment_fails_naming_file_and_line(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "page.html"
    source.write_text("<main></main>\n<!-- explain main -->\n")

    assert main([str(source)]) == 1
    assert f"{source}:2" in capsys.readouterr().out


def test_css_block_comment_fails_naming_file_and_line(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "styles.css"
    source.write_text("body {}\n/* explain body */\n")

    assert main([str(source)]) == 1
    assert f"{source}:2" in capsys.readouterr().out


def test_kotlin_line_comment_fails_naming_file_and_line(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "Module.kt"
    source.write_text("val x = 1\n// explain x\n")

    assert main([str(source)]) == 1
    assert f"{source}:2" in capsys.readouterr().out


def test_kotlin_slashes_inside_a_string_pass(tmp_path: Path) -> None:
    source = tmp_path / "build.gradle.kts"
    source.write_text('buildConfigField("String", "API_BASE_URL", "\\"http://localhost:8000\\"")\n')

    assert main([str(source)]) == 0


def test_kotlin_slashes_inside_a_raw_string_pass(tmp_path: Path) -> None:
    source = tmp_path / "Module.kt"
    source.write_text('val body = """{"url":"http://localhost"}"""\n')

    assert main([str(source)]) == 0


def test_kotlin_script_line_comment_fails_naming_file_and_line(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "build.gradle.kts"
    source.write_text('plugins {\n    // explain plugins\n    id("demo")\n}\n')

    assert main([str(source)]) == 1
    assert f"{source}:2" in capsys.readouterr().out


def test_kotlin_block_comment_fails_naming_its_first_line(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    source = tmp_path / "Module.kt"
    source.write_text("val x = 1\n/* explain\n   x */\n")

    assert main([str(source)]) == 1
    assert f"{source}:2" in capsys.readouterr().out


def test_kotlin_kdoc_passes(tmp_path: Path) -> None:
    source = tmp_path / "Module.kt"
    source.write_text("/** Returns the answer. */\nfun answer() = 42\n")

    assert main([str(source)]) == 0
