#!/usr/bin/env python3
"""Validate a Bitstream commit message against CONTRIBUTING.md.

    <type>(<scope>): <subject>

    - type is one of feat, fix, refactor, chore, test, docs, build, ci, perf, style
    - scope, when present, is one of the known areas
    - subject is lowercase and imperative, at most 72 characters, no trailing period
    - body lines wrap at 100 characters
    - no em dash (U+2014) anywhere

Usage:
    scripts/check-commit-msg.py .git/COMMIT_EDITMSG     (as a commit-msg hook)
    scripts/check-commit-msg.py --message "fix(player): ..."

Exit status is 1 when the message breaks a rule, so the commit is rejected. A few
style nits (a long body line, a missing body on a feat) only print a warning.
"""

import argparse
import re
import sys

TYPES = ("feat", "fix", "refactor", "chore", "test", "docs", "build", "ci", "perf", "style")

SCOPES = (
    "app", "player", "home", "detail", "library", "search", "sources", "settings",
    "subtitles", "engine", "i18n", "theme", "build", "ci", "docs", "changelog",
    "security", "release",
)

SUBJECT_RE = re.compile(r"^(?P<type>[a-z]+)(?:\((?P<scope>[a-z0-9-]+)\))?!?: (?P<subject>.+)$")
EM_DASH = "\u2014"
MAX_SUBJECT = 72
MAX_BODY = 100
BODY_TYPES = {"feat", "fix", "refactor", "perf"}
SCISSORS = "------------------------ >8 ------------------------"


def read_message(args: argparse.Namespace) -> str:
    if args.message is not None:
        return args.message
    if args.path:
        with open(args.path, encoding="utf-8", errors="replace") as handle:
            return handle.read()
    raise SystemExit("no commit message given; pass a file or --message")


def strip_noise(raw: str) -> list[str]:
    """Drop comment lines and the diff git can append after the scissors line."""
    lines: list[str] = []
    for line in raw.splitlines():
        if line.startswith(SCISSORS):
            break
        if line.startswith("#"):
            continue
        lines.append(line.rstrip())
    while lines and not lines[0].strip():
        lines.pop(0)
    while lines and not lines[-1].strip():
        lines.pop()
    return lines


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("path", nargs="?", help="commit message file (hook mode)")
    parser.add_argument("--message", help="the message itself")
    args = parser.parse_args()

    raw = read_message(args)
    lines = strip_noise(raw)
    if not lines:
        print("commit message is empty", file=sys.stderr)
        return 1

    subject = lines[0]
    if subject.startswith("Merge "):
        return 0

    errors: list[str] = []
    warnings: list[str] = []

    if EM_DASH in raw:
        errors.append("em dash (U+2014) is not allowed; use a hyphen or a colon")

    match = SUBJECT_RE.match(subject)
    if match is None:
        errors.append("subject must look like: type(scope): summary")
        commit_type = None
    else:
        commit_type = match.group("type")
        scope = match.group("scope")
        text = match.group("subject")
        if commit_type not in TYPES:
            errors.append(f"unknown type '{commit_type}'; use one of: {', '.join(TYPES)}")
        if scope is not None and scope not in SCOPES:
            errors.append(f"unknown scope '{scope}'; see CONTRIBUTING.md for the list")
        if len(subject) > MAX_SUBJECT:
            errors.append(f"subject line is {len(subject)} characters; the limit is {MAX_SUBJECT}")
        if text[:1].isupper():
            errors.append("subject must be lowercase and imperative, not Capitalized")
        if text.endswith("."):
            errors.append("subject must not end with a period")

    body = lines[1:]
    if not body and commit_type in BODY_TYPES:
        warnings.append("no body: state what changed and why for a feat/fix/refactor")
    for number, line in enumerate(body, start=2):
        if len(line) > MAX_BODY:
            warnings.append(f"line {number} is {len(line)} characters; wrap the body at {MAX_BODY}")

    for warning in warnings:
        print(f"warning: {warning}", file=sys.stderr)
    if errors:
        for error in errors:
            print(f"error: {error}", file=sys.stderr)
        print("", file=sys.stderr)
        print("See CONTRIBUTING.md, section 'Commits'.", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
