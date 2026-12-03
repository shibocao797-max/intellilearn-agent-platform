import importlib.util
import json
from pathlib import Path
import tempfile
import unittest


SCRIPT = Path(__file__).with_name("check-release-content.py")
CHINESE_FIXTURE = chr(0x767B) + chr(0x5F55)


class ReleaseContentTests(unittest.TestCase):
    def setUp(self):
        spec = importlib.util.spec_from_file_location("release_content", SCRIPT)
        self.checker = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(self.checker)

    def check_files(self, files):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            for name, content in files.items():
                target = root / name
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(content, encoding="utf-8")
            return self.checker.inspect_files(root, list(files))

    def test_english_documentation_and_seed_data_pass(self):
        self.assertEqual([], self.check_files({
            "README.md": "# IntelliLearn\nEnglish documentation.\n",
            "sql/demo.sql": "INSERT INTO topic VALUES (1, 'Java basics');\n",
            "edu-ai-vue3/.env.production": "VITE_API_BASE=/prod-api\n",
            "config/local-secrets.example.yml": "token: replace-with-a-secret\n",
            ".env.example": "TOKEN_SECRET=replace-with-a-long-random-secret\n",
        }))

    def test_chinese_documentation_and_seed_content_fail(self):
        violations = self.check_files({
            "README.md": "# \u5b66\u4e60\u5e73\u53f0\n",
            "sql/demo.sql": "-- \u9898\u5e93\n",
            "examples/README.md": "# \u793a\u4f8b\n",
        })
        self.assertEqual(3, len(violations))
        self.assertTrue(all("non-English" in issue for issue in violations))

    def test_private_environment_overrides_and_documents_fail(self):
        violations = self.check_files({
            ".env": "TOKEN_SECRET=not-a-real-secret\n",
            "edu-ai-vue3/.env.production.local": "PRIVATE=value\n",
            "config/local-secrets.yml": "private: value\n",
            "uploads/learner.txt": "private upload\n",
            "private/resume.docx": "private document\n",
            "backup.sql": "private dump\n",
        })
        self.assertEqual(6, len(violations))

    def test_detects_token_shapes_without_echoing_values(self):
        token = "ghp_" + "A" * 36
        violations = self.check_files({"example.txt": "access_token=" + token})
        self.assertEqual(1, len(violations))
        self.assertNotIn(token, violations[0])

    def test_chinese_copy_belongs_in_locale_resources_not_source_comments(self):
        violations = self.check_files({
            "edu-ai-vue3/src/views/ChatView.vue": "<p>\u5b66\u4e60</p>\n",
            "ruoyi-system/src/main/java/Example.java": '// \u591a\u8bed\u8a00\n',
        })
        self.assertEqual(2, len(violations))

    def test_approved_chinese_locale_resources_pass(self):
        for name in ("edu-ai-vue3/src/locales/zh-CN.json", "ruoyi-ui/src/locales/zh-CN.json"):
            with self.subTest(name=name):
                self.assertEqual([], self.check_files({name: json.dumps({"Sign in": CHINESE_FIXTURE}, ensure_ascii=False)}))

    def test_locale_allowlist_does_not_exempt_siblings_or_documentation(self):
        violations = self.check_files({
            "edu-ai-vue3/src/locales/notes.md": CHINESE_FIXTURE,
            "ruoyi-ui/src/locales/zh-CN.js": 'const message = ' + json.dumps(CHINESE_FIXTURE, ensure_ascii=False),
            "docs/locales/zh-CN.json": json.dumps({"Sign in": CHINESE_FIXTURE}, ensure_ascii=False),
        })
        self.assertEqual(3, len(violations))

    def test_locale_resources_require_flat_json_with_english_keys(self):
        for content in ('broken json', '[]', json.dumps({CHINESE_FIXTURE: CHINESE_FIXTURE}, ensure_ascii=False), '{"Sign in": {"label": "invalid nested value"}}'):
            with self.subTest(content=content):
                violations = self.check_files({"ruoyi-ui/src/locales/zh-CN.json": content})
                self.assertTrue(violations)

    def test_locale_resources_still_reject_credentials(self):
        token = "ghp_" + "A" * 36
        violations = self.check_files({
            "ruoyi-ui/src/locales/zh-CN.json": json.dumps({"Sign in": token}),
        })
        self.assertEqual(1, len(violations))
        self.assertNotIn(token, violations[0])

    def test_locale_resources_reject_duplicate_keys(self):
        for name in ("edu-ai-vue3/src/locales/zh-CN.json", "ruoyi-ui/src/locales/zh-CN.json"):
            with self.subTest(name=name):
                violations = self.check_files({name: '{"Sign in": "First", "Sign in": "Second"}'})
                self.assertEqual(1, len(violations))
                self.assertIn("locale resource", violations[0])

    def test_legacy_input_patterns_can_remain_escaped(self):
        self.assertEqual([], self.check_files({
            "edu-ai-vue3/src/utils/planActions.js": r"  if (/practice|diagnos|exercise|quiz|\u7ec3\u4e60|\u8bca\u65ad/.test(text)) {"+"\n",
            "ruoyi-ui/src/components/RuoYi/Doc/index.vue": "<div>Documentation</div>\n",
        }))

    def test_escaped_ui_text_is_not_an_english_translation(self):
        violations = self.check_files({
            "edu-ai-vue3/src/views/ChatView.vue": r'const label = "\u5b66\u4e60";'+"\n",
        })
        self.assertEqual(1, len(violations))

    def test_escaped_output_in_backend_properties_and_js_is_rejected(self):
        violations = self.check_files({
            "ruoyi-system/src/main/java/Example.java": r'emit("\u5b66\u4e60");',
            "ruoyi-admin/src/main/resources/messages.properties": r'label=\u5b66\u4e60',
            "edu-ai-vue3/src/utils/labels.js": r'const label = "\u5b66\u4e60";',
        })
        self.assertEqual(3, len(violations))

    def test_compatibility_approval_does_not_exempt_other_lines_in_same_file(self):
        violations = self.check_files({
            "edu-ai-vue3/src/utils/planActions.js": r'const label = "\u5b66\u4e60";',
        })
        self.assertEqual(1, len(violations))

    def test_html_entities_and_braced_unicode_cannot_hide_ui_output(self):
        violations = self.check_files({
            "example.html": '<p>&#x5b66;&#20064;</p>',
            "example.js": r'const label = "\u{5b66}\u{4e60}";',
        })
        self.assertEqual(2, len(violations))


if __name__ == "__main__":
    unittest.main()
