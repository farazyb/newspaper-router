def read_zero(text: str) -> str:
    return text.replace("O", "0")


def read_number_word(text: str) -> str:
    """Read the letter O as a zero in a word that starts with a digit; leave letters alone."""
    return read_zero(text) if text[:1].isdigit() else text
