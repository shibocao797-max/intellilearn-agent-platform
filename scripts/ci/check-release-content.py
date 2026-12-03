#!/usr/bin/env python3
"""Check public-facing English content and reject common private artifacts."""

from pathlib import Path
import json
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
SOURCE_SUFFIXES = {
    ".java", ".xml", ".yml", ".yaml", ".json", ".js", ".ts", ".vue",
    ".html", ".css", ".scss", ".svg", ".properties", ".txt", ".vm",
    ".sh", ".bat", ".ps1", ".py", ".md",
}
ENCODED_CODEPOINT = re.compile(
    r"\\u\{([0-9a-fA-F]{1,6})\}|\\u([0-9a-fA-F]{4})|\\U([0-9a-fA-F]{8})"
    r"|&#[xX]([0-9a-fA-F]+);|&#([0-9]+);"
)
COMPATIBILITY_FILE = "scripts/ci/english-compatibility.json"
LOCALE_RESOURCES = {
    "edu-ai-vue3/src/locales/zh-CN.json",
    "ruoyi-ui/src/locales/zh-CN.json",
}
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
        or Path(path).suffix.lower() in SOURCE_SUFFIXES
        or Path(path).name.startswith(".env.")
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


def contains_encoded_han(line):
    for match in ENCODED_CODEPOINT.finditer(line):
        value = next(group for group in match.groups() if group is not None)
        codepoint = int(value, 10 if match.group(5) is not None else 16)
        if codepoint <= 0x10FFFF and HAN.search(chr(codepoint)):
            return True
    return False


def approved_compatibility_lines():
    path = Path(__file__).with_name("english-compatibility.json")
    entries = json.loads(path.read_text(encoding="utf-8"))
    return {
        name: {entry["line"].strip() for entry in approved if entry["reason"].strip()}
        for name, approved in entries.items()
    }


def unique_locale_object(pairs):
    catalog = {}
    for key, value in pairs:
        if key in catalog:
            raise ValueError("locale resources require unique keys")
        catalog[key] = value
    return catalog


def inspect_files(root, paths):
    violations = []
    compatibility = approved_compatibility_lines()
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

        if normalized in LOCALE_RESOURCES:
            try:
                catalog = json.loads(content, object_pairs_hook=unique_locale_object)
                if not isinstance(catalog, dict) or not all(
                    key and not HAN.search(key) and isinstance(value, str)
                    for key, value in catalog.items()
                ):
                    raise ValueError("locale resources require English keys and string values")
            except (ValueError, TypeError):
                violations.append(f"{normalized}: locale resource must be a flat JSON object with unique English keys and string values")
        elif is_public_english_content(normalized) and HAN.search(content):
            violations.append(f"{normalized}: non-English characters found in public content")
        if is_public_english_content(normalized) and normalized != COMPATIBILITY_FILE:
            approved = compatibility.get(normalized, set())
            for number, line in enumerate(content.splitlines(), 1):
                if contains_encoded_han(line) and line.strip() not in approved:
                    violations.append(f"{normalized}:{number}: escaped non-English text is not an approved compatibility literal")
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
