#!/usr/bin/env python3
"""Emit Gradle failure details as GitHub Actions error annotations.

Usage: python3 scripts/ci-failures.py <gradle-log>
Prints a few ::error annotations (multiline via %0A) with the
"What went wrong" section, compile errors, FAILED lines and log tail.
"""
import re
import sys
from pathlib import Path


def emit(title, text, limit=3500):
    text = text.strip()
    if not text:
        return
    text = text[:limit].replace("%", "%25").replace("\r", "").replace("\n", "%0A")
    print(f"::error title={title}::{text}", flush=True)


def main():
    if len(sys.argv) < 2:
        return
    log = Path(sys.argv[1]).read_text(errors="replace").replace("\r", "")
    lines = log.splitlines()

    m = re.search(r"\* What went wrong:(.*?)(?=\n\* |\nBUILD |\Z)", log, re.S)
    if m:
        emit("gradle-failure", m.group(1))

    errs = [l for l in lines if l.startswith("e: ") or re.search(r"\berror:", l)]
    if errs:
        emit("compile-errors", "\n".join(errs[:90]), limit=6000)

    failed = [l for l in lines if "FAILED" in l]
    if failed:
        emit("failed-tasks", "\n".join(failed[:15]))

    emit("gradle-tail", "\n".join(lines[-15:]))


if __name__ == "__main__":
    main()
