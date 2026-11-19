import unittest

from format_change_selection import render


class ChangeSelectionSummaryTests(unittest.TestCase):
    def test_revision_links_and_removed_citation(self):
        repo = 'https://github.example/owner/project'
        base, candidate = 'a' * 40, 'b' * 40
        doc = 'docs/features/settings.md'
        old_source = 'core/Old settings.kt'
        report = {
            'base': base,
            'candidate': candidate,
            'scope': 'GIT_CANDIDATE',
            'paths': [{'path': old_source, 'baseConsumers': [doc], 'candidateConsumers': []}],
            'citationChanges': [{
                'path': doc,
                'old': {'target': {'kind': 'repository', 'location': old_source, 'fragment': 'L5'}},
                'new': {'target': {'kind': 'external'}, 'resource': '<example&source>'},
            }],
            'errors': ['contract-review missing'],
        }
        summary = render(report, 'failure', repo)
        self.assertIn(f'{repo}/blob/{base}/core/Old%20settings.kt#L5', summary)
        self.assertIn(f'{repo}/blob/{candidate}/{doc}', summary)
        self.assertIn('&lt;example&amp;source&gt;', summary)
        self.assertIn('1 affected contracts, 2 changes, 1 selection issues.', summary)
        self.assertIn('Selection step: <code>failure</code>', summary)

    def test_truncation_and_unknown_scope_preserve_counts(self):
        rows = [
            {'path': f'core/{i}.kt', 'baseConsumers': [f'docs/{i}.md'], 'candidateConsumers': []}
            for i in (2, 1, 3)
        ]
        report = {'paths': rows, 'scope': 'UNKNOWN', 'errors': ['incomplete base']}
        summary = render(report, 'failure', limit=1)
        self.assertIn('3 affected contracts, 3 changes, 1 selection issues.', summary)
        self.assertIn('The scope is unknown.', summary)
        self.assertIn('Showing 1 of 3 changes.', summary)
        self.assertIn('docs/1.md', summary)
        self.assertNotIn('docs/2.md', summary)

    def test_missing_report_retains_the_step_outcome(self):
        self.assertIn('Selection step: <code>skipped</code>.', render(None, 'skipped'))
        self.assertIn('Selection evidence is unavailable.', render(None, 'cancelled'))
