"""Exercise the infrastructure gate with disposable synthetic Surefire reports."""

from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET


CHECKER = Path(__file__).with_name("check-infrastructure-tests.py")
REPORTS = (
    ("ruoyi-framework", "com.ruoyi.framework.config.ConversationServiceRedisIntegrationTest"),
    ("ruoyi-framework", "com.ruoyi.framework.web.service.LoginSnapshotRedisIntegrationTest"),
    ("ruoyi-framework", "com.ruoyi.framework.web.service.TokenSessionRedisIntegrationTest"),
    ("ruoyi-framework", "com.ruoyi.framework.web.service.SecurityMutationBoundaryRedisIntegrationTest"),
    ("ruoyi-admin", "com.ruoyi.web.controller.system.ProfileSecurityMysqlIntegrationTest"),
    ("ruoyi-admin", "com.ruoyi.web.controller.system.WorkspaceConflictMysqlIntegrationTest"),
)
PRIVATE_PAYLOAD = "SYNTHETIC_PRIVATE_TEST_PAYLOAD"


class InfrastructureTestGateTests(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        for module, suite in REPORTS:
            self.write_report(module, suite)

    def report_path(self, module, suite):
        return self.root / module / "target" / "surefire-reports" / f"TEST-{suite}.xml"

    def write_report(self, module, suite, **attributes):
        values = {"name": suite, "tests": "2", "failures": "0", "errors": "0", "skipped": "0"}
        values.update(attributes)
        report = ET.Element("testsuite", values)
        ET.SubElement(report, "testcase", {"name": "firstCase", "classname": suite})
        ET.SubElement(report, "testcase", {"name": "secondCase", "classname": suite})
        ET.SubElement(report, "system-out").text = PRIVATE_PAYLOAD
        path = self.report_path(module, suite)
        path.parent.mkdir(parents=True, exist_ok=True)
        ET.ElementTree(report).write(path, encoding="utf-8", xml_declaration=True)
        return report

    def save_report(self, report):
        ET.ElementTree(report).write(self.report_path(*REPORTS[0]), encoding="utf-8", xml_declaration=True)

    def run_checker(self):
        result = subprocess.run(
            [sys.executable, str(CHECKER), "--root", str(self.root)],
            capture_output=True, text=True, check=False,
        )
        self.assertNotIn(PRIVATE_PAYLOAD, result.stdout + result.stderr)
        return result

    def assert_rejected(self, result, reason):
        self.assertNotEqual(0, result.returncode)
        self.assertIn(REPORTS[0][1], result.stderr)
        self.assertIn(reason, result.stderr)

    def test_complete_set_of_executed_suites_passes_with_concise_counts(self):
        result = self.run_checker()

        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual("", result.stderr)
        self.assertEqual(
            [f"{suite}: tests=2 failures=0 errors=0 skipped=0" for _, suite in REPORTS],
            result.stdout.splitlines(),
        )

    def test_missing_required_report_is_rejected(self):
        self.report_path(*REPORTS[0]).unlink()

        self.assert_rejected(self.run_checker(), "missing report")

    def test_other_module_report_cannot_replace_the_required_report(self):
        required = self.report_path(*REPORTS[0])
        unrelated = self.root / "unrelated" / required.name
        unrelated.parent.mkdir()
        required.rename(unrelated)

        self.assert_rejected(self.run_checker(), "missing report")

    def test_malformed_xml_is_rejected_without_printing_payloads(self):
        self.report_path(*REPORTS[0]).write_text(
            f"<testsuite>{PRIVATE_PAYLOAD}", encoding="utf-8",
        )

        self.assert_rejected(self.run_checker(), "malformed XML")

    def test_invalid_xml_encoding_is_rejected_without_printing_payloads(self):
        self.report_path(*REPORTS[0]).write_text(
            f'<?xml version="1.0" encoding="{PRIVATE_PAYLOAD}"?><testsuite/>',
            encoding="utf-8",
        )

        self.assert_rejected(self.run_checker(), "malformed XML")

    def test_a_report_for_a_different_suite_is_rejected(self):
        self.write_report(*REPORTS[0], name="unrelated.OtherTest")

        self.assert_rejected(self.run_checker(), "suite mismatch")

    def test_unexpected_report_root_is_rejected(self):
        self.save_report(ET.Element("testsuites"))

        self.assert_rejected(self.run_checker(), "expected testsuite root")

    def test_zero_test_cases_are_rejected(self):
        self.save_report(ET.Element("testsuite", {
            "name": REPORTS[0][1], "tests": "0", "failures": "0", "errors": "0", "skipped": "0",
        }))

        self.assert_rejected(self.run_checker(), "zero test cases")

    def test_declared_and_actual_skips_failures_and_errors_are_rejected(self):
        for counter, marker in (("skipped", "skipped"), ("failures", "failure"), ("errors", "error")):
            with self.subTest(counter=counter):
                report = self.write_report(*REPORTS[0], **{counter: "1"})
                ET.SubElement(report.find("testcase"), marker).text = PRIVATE_PAYLOAD
                self.save_report(report)

                self.assert_rejected(self.run_checker(), counter)

    def test_testcase_markers_cannot_be_hidden_by_zero_counters(self):
        for counter, marker in (("skipped", "skipped"), ("failures", "failure"), ("errors", "error")):
            with self.subTest(counter=counter):
                report = self.write_report(*REPORTS[0])
                ET.SubElement(report.find("testcase"), marker).text = PRIVATE_PAYLOAD
                self.save_report(report)

                self.assert_rejected(self.run_checker(), f"{counter} counter mismatch")

    def test_declared_markers_without_actual_markers_are_rejected(self):
        for counter in ("skipped", "failures", "errors"):
            with self.subTest(counter=counter):
                self.write_report(*REPORTS[0], **{counter: "1"})

                self.assert_rejected(self.run_checker(), f"{counter} counter mismatch")

    def test_declared_test_count_must_match_actual_testcases(self):
        for declared in ("1", "3"):
            with self.subTest(declared=declared):
                self.write_report(*REPORTS[0], tests=declared)

                self.assert_rejected(self.run_checker(), "tests counter mismatch")

    def test_testcase_classnames_must_match_the_required_suite(self):
        report = self.write_report(*REPORTS[0])
        report.find("testcase").set("classname", "unrelated.OtherTest")
        self.save_report(report)

        self.assert_rejected(self.run_checker(), "testcase suite mismatch")

    def test_counters_must_be_present_nonnegative_integers(self):
        for counter in ("tests", "failures", "errors", "skipped"):
            for value in (None, "-1", "1.5", "NaN"):
                with self.subTest(counter=counter, value=value):
                    report = self.write_report(*REPORTS[0])
                    if value is None:
                        del report.attrib[counter]
                    else:
                        report.set(counter, value)
                    self.save_report(report)

                    self.assert_rejected(self.run_checker(), f"invalid {counter} counter")


if __name__ == "__main__":
    unittest.main()
