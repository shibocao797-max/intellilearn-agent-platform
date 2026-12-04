#!/usr/bin/env python3
"""Require executed, successful infrastructure suites at exact Surefire paths."""

import argparse
from pathlib import Path
import sys
import xml.etree.ElementTree as ET


REQUIRED_SUITES = (
    ("ruoyi-framework", "com.ruoyi.framework.config.ConversationServiceRedisIntegrationTest"),
    ("ruoyi-framework", "com.ruoyi.framework.web.service.LoginSnapshotRedisIntegrationTest"),
    ("ruoyi-framework", "com.ruoyi.framework.web.service.TokenSessionRedisIntegrationTest"),
    ("ruoyi-framework", "com.ruoyi.framework.web.service.SecurityMutationBoundaryRedisIntegrationTest"),
    ("ruoyi-admin", "com.ruoyi.web.controller.system.ProfileSecurityMysqlIntegrationTest"),
    ("ruoyi-admin", "com.ruoyi.web.controller.system.WorkspaceConflictMysqlIntegrationTest"),
)
COUNTERS = ("tests", "failures", "errors", "skipped")


def inspect_report(root, module, suite):
    path = root / module / "target" / "surefire-reports" / f"TEST-{suite}.xml"
    try:
        report = ET.parse(path).getroot()
    except FileNotFoundError:
        raise ValueError("missing report") from None
    except OSError:
        raise ValueError("unreadable report") from None
    except (ET.ParseError, LookupError, ValueError):
        raise ValueError("malformed XML") from None

    if report.tag != "testsuite":
        raise ValueError("expected testsuite root")
    if report.get("name") != suite:
        raise ValueError("suite mismatch")

    declared = {}
    for counter in COUNTERS:
        value = report.get(counter)
        if value is None or not value.isascii() or not value.isdecimal():
            raise ValueError(f"invalid {counter} counter")
        declared[counter] = int(value)

    cases = list(report.iter("testcase"))
    actual = {"tests": len(cases)}
    for counter, marker in (("failures", "failure"), ("errors", "error"), ("skipped", "skipped")):
        actual[counter] = sum(case.find(marker) is not None for case in cases)
    for counter in COUNTERS:
        if declared[counter] != actual[counter]:
            raise ValueError(f"{counter} counter mismatch")
    if not cases:
        raise ValueError("zero test cases")
    if any(case.get("classname") != suite for case in cases):
        raise ValueError("testcase suite mismatch")
    if any(actual[counter] for counter in ("failures", "errors", "skipped")):
        raise ValueError("failures, errors and skipped cases must all be zero")
    return actual


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[2])
    args = parser.parse_args(argv)
    failed = False
    for module, suite in REQUIRED_SUITES:
        try:
            counts = inspect_report(args.root, module, suite)
        except ValueError as error:
            print(f"{suite}: {error}", file=sys.stderr)
            failed = True
        else:
            summary = " ".join(f"{counter}={counts[counter]}" for counter in COUNTERS)
            print(f"{suite}: {summary}")
    return int(failed)


if __name__ == "__main__":
    raise SystemExit(main())
