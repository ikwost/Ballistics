import copy
import tempfile
import unittest
from pathlib import Path
import check_html_guides as guides


class HtmlInventoryTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.repo = Path(self.temp.name)
        (self.repo / 'docs').mkdir()
        for page in guides.PAGES:
            (self.repo / page).write_text("const item={file: 'docs/contract.md', cli: '-Class ExampleTest'};", encoding='utf-8')
        (self.repo / 'docs/contract.md').write_text('# Overview\n\nline two\n', encoding='utf-8')
        self.tracked = ['feature/example/impl/src/test/java/ExampleTest.kt']
        self.record = {'schema': 1, 'pages': guides.inventory(self.repo)}

    def test_valid_paths_and_selector(self):
        self.assertEqual(guides.check(self.repo, self.record, self.tracked), [])

    def test_multiplatform_unit_test_sources_resolve(self):
        for source_set in ('commonTest', 'androidHostTest'):
            with self.subTest(source_set=source_set):
                tracked = [f'feature/example/domain/src/{source_set}/kotlin/ExampleTest.kt']
                self.assertEqual(guides.check(self.repo, self.record, tracked), [])

    def test_missing_path_fails_even_when_inventory_matches(self):
        (self.repo / 'docs/contract.md').unlink()
        self.assertIn('missing canonical path', ' '.join(guides.check(self.repo, self.record, self.tracked)))

    def test_nonexistent_or_ambiguous_selector_fails(self):
        self.assertIn('resolves to 0', ' '.join(guides.check(self.repo, self.record, [])))
        self.assertIn('resolves to 2', ' '.join(guides.check(self.repo, self.record, self.tracked + ['app/src/test/java/ExampleTest.kt'])))

    def test_inventory_drift_fails(self):
        record = copy.deepcopy(self.record)
        record['pages'][guides.PAGES[0]]['selectors'] = []
        self.assertIn('inventory drift', ' '.join(guides.check(self.repo, record, self.tracked)))

    def test_broadened_inline_paths_and_anchors(self):
        (self.repo / 'app').mkdir()
        (self.repo / 'app/build.gradle.kts').write_text('// build', encoding='utf-8')
        (self.repo / 'scripts/agent').mkdir(parents=True)
        (self.repo / 'scripts/agent/documentation.psd1').write_text('@{}\n', encoding='utf-8')
        (self.repo / 'README.md').write_text('# Repo\n\nBody\n', encoding='utf-8')
        html = (
            'See ../docs/contract.md#overview, ../README.md#repo, '
            'app/build.gradle.kts#L1, (scripts/agent/documentation.psd1), '
            'docs/features/*.md, feature/${mod}/build.gradle.kts, '
            'https://example.org/docs/missing.md, and docs/&lt;name&gt;.md.'
        )
        (self.repo / guides.PAGES[0]).write_text(html, encoding='utf-8')
        rec = {'schema': 1, 'pages': guides.inventory(self.repo)}
        self.assertEqual(
            rec['pages'][guides.PAGES[0]]['paths'],
            ['README.md#repo', 'app/build.gradle.kts#L1', 'docs/contract.md#overview', 'scripts/agent/documentation.psd1'],
        )
        self.assertEqual(guides.check(self.repo, rec, self.tracked), [])

    def test_invalid_heading_line_anchor_case_and_directory_fail(self):
        (self.repo / guides.PAGES[0]).write_text(
            'docs/contract.md#missing-anchor and docs/contract.md#L1-L99 and docs/Contract.md',
            encoding='utf-8',
        )
        rec = {'schema': 1, 'pages': guides.inventory(self.repo)}
        errs = ' '.join(guides.check(self.repo, rec, self.tracked))
        self.assertIn('missing heading anchor docs/contract.md#missing-anchor', errs)
        self.assertIn('invalid line anchor docs/contract.md#L1-L99', errs)
        self.assertIn('missing canonical path docs/Contract.md', errs)

        (self.repo / 'docs/dir.md').mkdir()
        (self.repo / guides.PAGES[0]).write_text('docs/dir.md', encoding='utf-8')
        rec2 = {'schema': 1, 'pages': guides.inventory(self.repo)}
        self.assertIn('missing canonical path docs/dir.md', ' '.join(guides.check(self.repo, rec2, self.tracked)))


if __name__ == '__main__':
    unittest.main()
