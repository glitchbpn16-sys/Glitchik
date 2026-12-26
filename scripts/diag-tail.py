#!/usr/bin/env python3
"""Emit tails of log files as GitHub Actions error annotations.

Usage: python3 scripts/diag-tail.py <log1> [log2 ...]
Each existing non-empty file becomes one ::error annotation titled
after the file stem, containing its last meaningful lines
(carriage returns converted to newlines, blanks dropped).
"""
import sys
from pathlib import Path


def emit(title, text, limit=3500):
    text = text.strip()
    if not text:
        return
    text = text[:limit].replace("%", "%25").replace("\r", "").replace("\n", "%0A")
    print(f"::error title={title}::{text}", flush=True)


def main():
    for arg in sys.argv[1:]:
        p = Path(arg)
        if not p.exists():
            continue
        text = p.read_text(errors="replace").replace("\r", "\n")
        lines = [l for l in text.splitlines() if l.strip()]
        if lines:
            emit(p.stem, "\n".join(lines[-25:]))


if __name__ == "__main__":
    main()
