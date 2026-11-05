import copy
import tempfile
import unittest
from pathlib import Path
import check_html_guides as guides

class HtmlInventoryTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.addCleanup(self.temp.cleanup);self.repo=Path(self.temp.name)
        (self.repo/'docs').mkdir()
        for page in guides.PAGES:(self.repo/page).write_text("const item={file: 'docs/contract.md', cli: '-Class ExampleTest'};",encoding='utf-8')
        (self.repo/'docs/contract.md').write_text('canonical',encoding='utf-8')
        self.tracked=['feature/example/impl/src/test/java/ExampleTest.kt']
        self.record={'schema':1,'pages':guides.inventory(self.repo)}
    def test_valid_paths_and_selector(self):self.assertEqual(guides.check(self.repo,self.record,self.tracked),[])
    def test_missing_path_fails_even_when_inventory_matches(self):
        (self.repo/'docs/contract.md').unlink();self.assertIn('missing canonical path',' '.join(guides.check(self.repo,self.record,self.tracked)))
    def test_nonexistent_or_ambiguous_selector_fails(self):
        self.assertIn('resolves to 0',' '.join(guides.check(self.repo,self.record,[])))
        self.assertIn('resolves to 2',' '.join(guides.check(self.repo,self.record,self.tracked+['app/src/test/java/ExampleTest.kt'])))
    def test_inventory_drift_fails(self):
        record=copy.deepcopy(self.record);record['pages'][guides.PAGES[0]]['selectors']=[]
        self.assertIn('inventory drift',' '.join(guides.check(self.repo,record,self.tracked)))
if __name__=='__main__':unittest.main()
