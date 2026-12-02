#!/usr/bin/env python3
"""Check public-facing English content and reject common private artifacts."""

from pathlib import Path
import re
import subprocess
import sys

DOCUMENT_PATHS = {
    "README.md",
    "AGENTS.md",
    "CONTRIBUTING.md",
    "SECURITY.md",
    "ruoyi-ui/README.md",
}
DOCUMENT_PREFIXES = ("docs/",)
SEED_PREFIXES = ("sql/",)
TRACKED_ENV_ALLOWLIST = {
    ".env.example",
    "edu-ai-vue3/.env.development",
    "edu-ai-vue3/.env.production",
    "ruoyi-ui/.env.development",
    "ruoyi-ui/.env.production",
    "ruoyi-ui/.env.staging",
}
PRIVATE_NAMES = {
    ".env",
    "local-secrets.yml",
    "local-secrets.yaml",
}
PRIVATE_SUFFIXES = {
    ".docx", ".doc", ".pdf", ".log", ".dump", ".bak", ".sqlite", ".db",
}
HAN = re.compile(r"[\u2e80-\u2fff\u3400-\u4dbf\u4e00-\u9fff\uf900-\ufaff]")
SECRET_PATTERNS = [
    re.compile(r"(?i)\bgh[pousr]_[A-Za-z0-9_]{30,}\b"),
    re.compile(r"(?i)\bgithub_pat_[A-Za-z0-9_]{30,}\b"),
    re.compile(r"(?i)\bsk-[A-Za-z0-9_-]{24,}\b"),
    re.compile(r"(?i)\bAKIA[0-9A-Z]{16}\b"),
    re.compile(r"(?i)-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----"),
]


def is_public_english_content(path):
    return (
        path in DOCUMENT_PATHS
        or path.lower().endswith(".md")
        or path.startswith(DOCUMENT_PREFIXES)
        or path.startswith(SEED_PREFIXES) and path.lower().endswith(".sql")
    )


def private_path(path):
    normalized = path.replace("\\", "/")
    name = Path(normalized).name.lower()
    if normalized.split("/")[0] in {"uploads", "backups", "logs", "doc", "edu-chat"}:
        return True
    if normalized.lower().endswith(".sql") and not normalized.startswith("sql/"):
        return True
    if name in PRIVATE_NAMES or name.endswith(".local"):
        return True
    if name.startswith(".env.") and normalized not in TRACKED_ENV_ALLOWLIST:
        return True
    return Path(name).suffix in PRIVATE_SUFFIXES


def inspect_files(root, paths):
    violations = []
    for relative in paths:
        normalized = str(relative).replace("\\", "/")
        path = root / relative
        if private_path(normalized):
            violations.append(f"{normalized}: private file path is not publishable")
            continue
        try:
            content = path.read_text(encoding="utf-8")
        except (UnicodeError, OSError):
            if is_public_english_content(normalized):
                violations.append(f"{normalized}: public text must be valid UTF-8")
            continue

        if is_public_english_content(normalized) and HAN.search(content):
            violations.append(f"{normalized}: non-English characters found in public content")
        for pattern in SECRET_PATTERNS:
            if pattern.search(content):
                violations.append(f"{normalized}: possible credential material detected")
                break
    return violations


def tracked_paths(root):
    result = subprocess.run(
        ["git", "ls-files", "-z"], cwd=root, check=True, capture_output=True,
    )
    return [path for path in result.stdout.decode("utf-8").split("\0") if path]


def main():
    root = Path(__file__).resolve().parents[2]
    changed_paths = sys.argv[1:]
    paths = changed_paths if changed_paths else tracked_paths(root)
    violations = inspect_files(root, paths)
    if violations:
        for issue in violations:
            print(issue, file=sys.stderr)
        return 1
    print(f"Release content check passed for {len(paths)} files.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
