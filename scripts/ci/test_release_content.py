import importlib.util
from pathlib import Path
import tempfile
import unittest


SCRIPT = Path(__file__).with_name("check-release-content.py")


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

    def test_application_ui_and_source_comments_must_be_english(self):
        violations = self.check_files({
            "edu-ai-vue3/src/views/ChatView.vue": "<p>\u5b66\u4e60</p>\n",
            "ruoyi-system/src/main/java/Example.java": '// \u591a\u8bed\u8a00\n',
        })
        self.assertEqual(2, len(violations))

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
