"""Hermetic Git fixture tests for scripts/okf/doc_drift_prefilter.py."""
from __future__ import annotations

import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from doc_drift_prefilter import classify_path_tier, evaluate_prefilter, is_production_kotlin, main as prefilter_main


class DocDriftPrefilterTests(unittest.TestCase):
    def test_kmp_source_sets_preserve_test_only_classification(self) -> None:
        for source_set in ('commonTest', 'androidHostTest', 'androidDeviceTest', 'iosTest', 'swiftTest'):
            with self.subTest(source_set=source_set):
                path = f'shared/src/{source_set}/kotlin/SettingsTest.kt'
                self.assertFalse(is_production_kotlin(path))
                entry = {'path': path, 'isBinary': False}
                self.assertEqual(classify_path_tier(entry, set()), 3)
                self.assertEqual(classify_path_tier(entry, {'docs/cited.md'}), 1)
        self.assertTrue(is_production_kotlin('shared/src/commonMain/kotlin/Settings.kt'))
        for path in ('shared/src/iosMain/kotlin/Settings.kt', 'iosApp/Settings/View.swift', 'iosApp/Settings/Localizable.xcstrings'):
            self.assertEqual(classify_path_tier({'path': path, 'isBinary': False}, set()), 1)

    def setUp(self) -> None:
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.repo = Path(self.temp.name)
        subprocess.run(['git', 'init', '-q', str(self.repo)], check=True, capture_output=True)
        subprocess.run(['git', 'config', 'user.email', 'test@example.com'], cwd=self.repo, check=True, capture_output=True)
        subprocess.run(['git', 'config', 'user.name', 'Test User'], cwd=self.repo, check=True, capture_output=True)

        self.write('docs/index.md', "---\nokf_version: '0.3'\ntitle: Test Bundle\ndescription: Test bundle.\n---\n")
        self.write('AGENTS.md', '# Agents\n')
        self.write('llms.txt', ':app\n:core:model\n:core:data\n:feature:ballistics:impl\n:feature:sniper:impl\n')
        self.write(
            'settings.gradle.kts',
            'include(":app")\n'
            'include(":core:model")\n'
            'include(":core:data")\n'
            'include(":core:designsystem")\n'
            'include(":feature:ballistics:impl")\n'
            'include(":feature:sniper:impl")\n',
        )

    def write(self, rel_path: str, content: str) -> Path:
        target = self.repo / rel_path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(content, encoding='utf-8', newline='\n')
        return target

    def write_bytes(self, rel_path: str, content: bytes) -> Path:
        target = self.repo / rel_path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(content)
        return target

    def commit(self, msg: str = 'commit') -> str:
        subprocess.run(['git', 'add', '-A'], cwd=self.repo, check=True, capture_output=True)
        subprocess.run(['git', 'commit', '-q', '-m', msg, '--allow-empty'], cwd=self.repo, check=True, capture_output=True)
        return self.rev_parse('HEAD')

    def rev_parse(self, rev: str) -> str:
        return subprocess.run(
            ['git', 'rev-parse', rev], cwd=self.repo, check=True, capture_output=True, text=True
        ).stdout.strip()

    def seed_standard_docs(self) -> None:
        self.write(
            '.agents/skills/ballistic-table/SKILL.md',
            '---\nname: ballistic-table\ndescription: Ballistics.\n---\n'
            '- **Contracts:** Read [OKF contract](../../../docs/features/ballistic-table.md).\n',
        )
        self.write(
            '.agents/skills/sniper-mode/SKILL.md',
            '---\nname: sniper-mode\ndescription: Sniper.\n---\n'
            '- **Contracts:** Read [OKF contract](../../../docs/features/sniper-mode.md) and [Match Management](../../../docs/features/match-management.md).\n',
        )
        self.write(
            '.agents/skills/mvi-architecture/SKILL.md',
            '---\nname: mvi-architecture\ndescription: MVI.\n---\n'
            'Read the [OKF contract](../../../docs/architecture/mvi-architecture.md) first.\n\n'
            '## Entry points\nSee [nav](../../../docs/architecture/ui-navigation.md).\n',
        )
        self.write(
            'docs/features/ballistic-table.md',
            '---\ntype: Feature Contract\ntitle: Ballistic Table\ndescription: Table.\ntags: [b]\n'
            'sources:\n  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticUseCases.kt\n'
            'status: stable\n---\n# Ballistic Table\n',
        )
        self.write(
            'docs/features/sniper-mode.md',
            '---\ntype: Feature Contract\ntitle: Sniper Mode\ndescription: Sniper.\ntags: [s]\n'
            'sources:\n'
            '  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt\n'
            '  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperScreen.kt\n'
            '  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHud.kt\n'
            '  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperExtra.kt\n'
            'status: stable\n---\n# Sniper Mode\n',
        )
        self.write(
            'docs/features/match-management.md',
            '---\ntype: Feature Contract\ntitle: Match\ndescription: Match.\ntags: [m]\n'
            'sources:\n  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchScreen.kt\n'
            'status: stable\n---\n# Match\n',
        )
        self.write(
            'docs/architecture/mvi-architecture.md',
            '---\ntype: Architecture Guide\ntitle: MVI\ndescription: MVI.\ntags: [mvi]\n'
            'sources:\n  - resource: ../../app/src/main/java/com/eli/ballisticspec/AppModule.kt\n'
            'status: stable\n---\n# MVI\n',
        )
        self.write(
            'docs/architecture/ui-navigation.md',
            '---\ntype: Architecture Guide\ntitle: Nav\ndescription: Nav.\ntags: [nav]\n'
            'sources:\n  - resource: ../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt\n'
            'status: stable\n---\n# Nav\n',
        )
        self.write(
            'docs/architecture/data-layer.md',
            '---\ntype: Architecture Guide\ntitle: Data\ndescription: Data.\ntags: [data]\n'
            'sources:\n  - resource: ../../core/data/schemas/TargetDatabase/13.json\n'
            'status: stable\n---\n# Data\n',
        )
        self.write(
            'docs/architecture/design-system.md',
            '---\ntype: Architecture Guide\ntitle: Design\ndescription: Design.\ntags: [design]\n'
            'sources:\n  - resource: ../../core/designsystem/BallisticText.kt\n'
            '  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/LegacyUi.kt\n'
            'status: stable\n---\n# Design\n',
        )
        self.write(
            'docs/architecture/ADR-001-test.md',
            '---\ntype: Architecture Decision\ntitle: ADR 1\ndescription: Historical.\ntags: [adr]\n'
            'sources:\n  - resource: ../../core/model/DecisionTarget.kt\n'
            'status: stable\n---\n# ADR\n',
        )
        self.write(
            'docs/architecture/README.md',
            '---\ntype: Architecture Guide\ntitle: ADR Index\ndescription: ADR index.\ntags: [documentation]\n'
            'sources:\n  - resource: ../../AGENTS.md\n'
            'status: stable\n---\n# ADR Index\n',
        )

    def test_direct_deleted_citation_adr_skip_and_doc_touched_retention(self) -> None:
        self.seed_standard_docs()
        self.write('core/model/DecisionTarget.kt', 'package com.eli.ballisticspec.core.model\nclass DecisionTarget\n')
        self.write(
            'feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticUseCases.kt',
            'package com.eli.ballisticspec.ui.ballistics\nclass BallisticUseCases\n',
        )
        base = self.commit('base')

        # Edit DecisionTarget (ADR only), remove BallisticUseCases citation while editing it, and edit doc too
        self.write('core/model/DecisionTarget.kt', 'package com.eli.ballisticspec.core.model\nclass DecisionTarget { val v = 1 }\n')
        self.write(
            'feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticUseCases.kt',
            'package com.eli.ballisticspec.ui.ballistics\nclass BallisticUseCases { val v = 2 }\n',
        )
        self.write(
            'docs/features/ballistic-table.md',
            '---\ntype: Feature Contract\ntitle: Ballistic Table\ndescription: Table.\ntags: [b]\nsources: []\nstatus: stable\n---\n# Ballistic Table updated\n',
        )
        self.commit('change')

        report = evaluate_prefilter(self.repo, base, 'HEAD')
        docs = {c['doc']: c for c in report['candidateContracts']}
        self.assertIn('docs/features/ballistic-table.md', docs)
        self.assertTrue(docs['docs/features/ballistic-table.md']['docTouchedInDiff'])
        self.assertEqual(['.agents/skills/ballistic-table/SKILL.md'], docs['docs/features/ballistic-table.md']['pairedSkills'])
        self.assertEqual(['docs/architecture/ADR-001-test.md'], report['skippedAdrs'])
        # Ensure mvi-architecture/SKILL.md only paired with mvi-architecture.md (not ui-navigation.md)
        self.assertNotIn('docs/architecture/ui-navigation.md', docs)

    def test_implementation_status_table1_vs_table2_and_unmapped_fallback(self) -> None:
        self.seed_standard_docs()
        self.write('core/model/FooModel.kt', 'package com.eli.ballisticspec.core.model\nclass FooModel\n')
        self.write('core/model/UnmappedModel.kt', 'package com.eli.ballisticspec.core.model\nclass UnmappedModel\n')
        self.write(
            'docs/architecture/implementation-status.md',
            '---\ntype: Requirements Register\ntitle: Status\ndescription: Status.\ntags: [status]\n'
            'sources:\n'
            '  - id: foo-fn\n    resource: ../../core/model/FooModel.kt\n'
            '  - resource: ../../core/model/UnmappedModel.kt\n'
            'status: stable\n---\n\n'
            '# Implemented contracts\n\n'
            '| ID | Implemented behavior and evidence | Open |\n'
            '| :--- | :--- | :--- |\n'
            '| APP-04 | Ships Foo feature.[^foo-fn] | Open |\n\n'
            '## Operational limitations\n\n- FooModel limit noted.\n\n'
            '## Evidence ledger\n\n'
            '| APP | Existing test classes | Status |\n'
            '| :--- | :--- | :--- |\n'
            '| APP-99 | `UnmappedModelTest` | NOT_RUN |\n\n'
            '[^foo-fn]: [FooModel](../../core/model/FooModel.kt).\n',
        )
        base = self.commit('base')
        self.write('core/model/FooModel.kt', 'package com.eli.ballisticspec.core.model\nclass FooModel { val a = 1 }\n')
        self.write('core/model/UnmappedModel.kt', 'package com.eli.ballisticspec.core.model\nclass UnmappedModel { val b = 1 }\n')
        self.commit('edit ledger targets')

        report = evaluate_prefilter(self.repo, base, 'HEAD')
        advisory = report['ledgerAdvisory']
        self.assertIsNotNone(advisory)
        rows = advisory['matchedRows']
        self.assertIn('APP-04', rows)
        self.assertIn('OPERATIONAL_LIMITATIONS', rows)
        self.assertIn('footnote:[^foo-fn]', rows)
        self.assertIn('UNMAPPED_INSPECT_L56_L88', rows)
        self.assertNotIn('APP-99', rows)  # Table 2 must be ignored

    def test_inline_fqn_extension_same_package_and_wiring_hub_exclusion(self) -> None:
        self.seed_standard_docs()
        self.write(
            'core/domain/src/main/java/com/eli/ballisticspec/domain/ResolveParamsUseCase.kt',
            'package com.eli.ballisticspec.domain\n'
            'class ResolveParamsUseCase\n'
            'fun ResolveParamsUseCase.extendHelper(): Int = 1\n',
        )
        self.write(
            'core/domain/src/main/java/com/eli/ballisticspec/domain/SiblingHelper.kt',
            'package com.eli.ballisticspec.domain\nclass SiblingHelper\n',
        )
        self.write(
            'feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticUseCases.kt',
            'package com.eli.ballisticspec.ui.ballistics\n'
            'import com.eli.ballisticspec.domain.extendHelper\n'
            'class BallisticUseCases {\n'
            '  fun f() = com.eli.ballisticspec.domain.ResolveParamsUseCase()\n'
            '}\n',
        )
        self.write(
            'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt',
            'package com.eli.ballisticspec.feature.sniper.ui\nclass SniperViewModel\n',
        )
        self.write(
            'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/di/SniperFeatureModule.kt',
            'package com.eli.ballisticspec.feature.sniper.di\n'
            'import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel\n'
            'import com.eli.ballisticspec.feature.sniper.ui.match.MatchScreen\n'
            'val mod = listOf(SniperViewModel::class, MatchScreen::class)\n',
        )
        self.write(
            'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchScreen.kt',
            'package com.eli.ballisticspec.feature.sniper.ui.match\nclass MatchScreen\n',
        )
        self.write(
            'app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt',
            'package com.eli.ballisticspec.ui.navigation\n'
            'import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel\n'
            'class AppScreenNavigation(val vm: SniperViewModel)\n',
        )
        base = self.commit('base')

        # Case 1: Inline FQN triggers ballistic-table.md via BallisticUseCases.kt
        self.write(
            'core/domain/src/main/java/com/eli/ballisticspec/domain/ResolveParamsUseCase.kt',
            'package com.eli.ballisticspec.domain\n'
            'class ResolveParamsUseCase { val x = 1 }\n'
            'fun ResolveParamsUseCase.extendHelper(): Int = 2\n',
        )
        self.commit('inline fqn edit')
        r1 = evaluate_prefilter(self.repo, base, 'HEAD')
        self.assertEqual(['docs/features/ballistic-table.md'], [c['doc'] for c in r1['candidateContracts']])

        # Case 2: Same-package sibling + Wiring hub isolation on SniperViewModel -> Match / Nav must NOT leak
        b2 = self.rev_parse('HEAD')
        self.write(
            'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperScreen.kt',
            'package com.eli.ballisticspec.feature.sniper.ui\n'
            'class SniperScreen(val vm: SniperViewModel)\n',
        )
        self.write(
            'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt',
            'package com.eli.ballisticspec.feature.sniper.ui\nclass SniperViewModel { val y = 9 }\n',
        )
        self.commit('sniper edit')
        r2 = evaluate_prefilter(self.repo, b2, 'HEAD')
        docs2 = [c['doc'] for c in r2['candidateContracts']]
        self.assertIn('docs/features/sniper-mode.md', docs2)
        self.assertNotIn('docs/features/match-management.md', docs2)
        self.assertNotIn('docs/architecture/ui-navigation.md', docs2)

        # Case 3: Feature Contract-only directory scoping in feature/ballistics/.../ui/ballistics/
        # Adding an uncited NewBallisticHelper.kt must hit ballistic-table.md, NOT design-system.md (which cited LegacyUi.kt)
        b3 = self.rev_parse('HEAD')
        self.write(
            'feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/NewBallisticHelper.kt',
            'package com.eli.ballisticspec.ui.ballistics\nclass NewBallisticHelper\n',
        )
        self.commit('new feature file')
        r3 = evaluate_prefilter(self.repo, b3, 'HEAD')
        docs3 = [c['doc'] for c in r3['candidateContracts']]
        self.assertEqual(['docs/features/ballistic-table.md'], docs3)

    def test_sniper_match_isolation_and_new_orphan_forward_and_hub_damping(self) -> None:
        # 6 feature contracts citing 6 consumer screens that all import UncitedHub.kt
        self.write('.agents/skills/sniper-mode/SKILL.md', '---\nname: sniper-mode\ndescription: S.\n---\nRead [OKF contract](../../../docs/features/sniper-mode.md).\n')
        for idx, feat in enumerate(('alpha', 'beta', 'gamma', 'delta', 'epsilon', 'zeta'), 1):
            self.write(f'docs/features/{feat}.md', f'---\ntype: Feature Contract\ntitle: {feat}\ndescription: {feat}.\ntags: [t]\nsources:\n  - resource: ../../feature/{feat}/impl/{feat.title()}Screen.kt\nstatus: stable\n---\n')
            reps = 2 if idx == 1 else 1  # alpha imports hub twice? Use 2 files in alpha so alpha is dominant!
            self.write(
                f'feature/{feat}/impl/{feat.title()}Screen.kt',
                f'package com.eli.ballisticspec.f{idx}\nimport com.eli.ballisticspec.core.model.UncitedHub\nclass {feat.title()}Screen(val h: UncitedHub)\n',
            )
        self.write('docs/features/alpha.md', '---\ntype: Feature Contract\ntitle: alpha\ndescription: a.\ntags: [t]\nsources:\n  - resource: ../../feature/alpha/impl/AlphaScreen.kt\n  - resource: ../../feature/alpha/impl/AlphaVm.kt\nstatus: stable\n---\n')
        self.write('feature/alpha/impl/AlphaVm.kt', 'package com.eli.ballisticspec.f1\nimport com.eli.ballisticspec.core.model.UncitedHub\nclass AlphaVm(val h: UncitedHub)\n')
        self.write('feature/sniper/impl/ui/match/MatchExtra.kt', 'package com.eli.ballisticspec.m\nclass MatchExtra\n')
        self.write('docs/features/match-management.md', '---\ntype: Feature Contract\ntitle: M\ndescription: M.\ntags: [m]\nsources:\n  - resource: ../../feature/sniper/impl/ui/match/MatchScreen.kt\nstatus: stable\n---\n')
        self.write('feature/sniper/impl/ui/match/MatchScreen.kt', 'package com.eli.ballisticspec.m\nclass MatchScreen\n')
        self.write('docs/features/sniper-mode.md', '---\ntype: Feature Contract\ntitle: S\ndescription: S.\ntags: [s]\nsources:\n  - resource: ../../feature/sniper/impl/ui/SniperScreen.kt\nstatus: stable\n---\n')
        self.write('feature/sniper/impl/ui/SniperScreen.kt', 'package com.eli.ballisticspec.s\nclass SniperScreen\n')
        self.write('core/model/UncitedHub.kt', 'package com.eli.ballisticspec.core.model\nclass UncitedHub\n')
        self.write('core/model/LeafTarget.kt', 'package com.eli.ballisticspec.core.model\nclass LeafTarget\n')
        base = self.commit('base hub')

        # Edit UncitedHub -> hub damped (>=6 contracts) + dominant alpha attached, MatchExtra isolated to match-management
        self.write('core/model/UncitedHub.kt', 'package com.eli.ballisticspec.core.model\nclass UncitedHub { val x = 1 }\n')
        self.write('feature/sniper/impl/ui/match/MatchExtra.kt', 'package com.eli.ballisticspec.m\nclass MatchExtra { val y = 2 }\n')
        self.write('core/domain/NewOrphanUseCase.kt', 'package com.eli.ballisticspec.domain\nimport com.eli.ballisticspec.f2.BetaScreen\nclass NewOrphanUseCase(val s: BetaScreen)\n')
        self.commit('hub + match + orphan')

        r = evaluate_prefilter(self.repo, base, 'HEAD')
        self.assertEqual(1, len(r['hubAlerts']))
        self.assertEqual(6, r['hubAlerts'][0]['affectedContractCount'])
        docs = {c['doc']: c for c in r['candidateContracts']}
        self.assertIn('docs/features/alpha.md', docs)
        self.assertEqual('HUB_DOMINANT', docs['docs/features/alpha.md']['tier'])
        self.assertIn('docs/features/match-management.md', docs)
        self.assertNotIn('docs/features/sniper-mode.md', docs)
        self.assertIn('docs/features/beta.md', docs)
        self.assertEqual('FORWARD_1HOP', docs['docs/features/beta.md']['tier'])
        # Ensure non-dominant hub consumers gamma..zeta were damped out
        self.assertNotIn('docs/features/gamma.md', docs)

    def test_structural_rules_and_noise_exclusions(self) -> None:
        self.seed_standard_docs()
        self.write('app/build.gradle.kts', 'android {}\n')
        self.write('gradle/libs.versions.toml', '[versions]\nagp = "9.5.1"\n')
        self.write('core/common/src/main/res/values/strings.xml', '<resources><string name="a">A</string></resources>\n')
        self.write('core/common/src/main/res/values-es/strings.xml', '<resources><string name="a">A</string></resources>\n')
        self.write('feature/ballistics/impl/src/debug/Preview.kt', 'fun prev() {}\n')
        self.write('feature/ballistics/impl/src/test/BallisticTest.kt', 'class BallisticTest\n')
        self.write_bytes('app/icon.png', b'\x89PNG\r\n\x1a\n\x00\x00\x00')
        base = self.commit('base')

        # Noise-only commit: values-es + test + debug + binary -> 0 Tier-1 behavioral files and 0 contracts
        self.write('core/common/src/main/res/values-es/strings.xml', '<resources><string name="a">B</string></resources>\n')
        self.write('feature/ballistics/impl/src/debug/Preview.kt', 'fun prev() { val x = 1 }\n')
        self.write('feature/ballistics/impl/src/test/BallisticTest.kt', 'class BallisticTest { fun t() {} }\n')
        self.write_bytes('app/icon.png', b'\x89PNG\r\n\x1a\n\x00\x00\x01')
        self.commit('noise only')

        r_noise = evaluate_prefilter(self.repo, base, 'HEAD')
        self.assertEqual(0, r_noise['counts']['tier1BehavioralFiles'])
        self.assertEqual([], r_noise['candidateContracts'])

        # Structural commit: TOML + app/build.gradle.kts + base strings.xml + Room schema
        b2 = self.rev_parse('HEAD')
        self.write('gradle/libs.versions.toml', '[versions]\nagp = "9.5.2"\n')
        self.write('app/build.gradle.kts', 'android { namespace = "com.eli.ballisticspec" }\n')
        self.write('core/common/src/main/res/values/strings.xml', '<resources><string name="a">C</string></resources>\n')
        self.write('core/data/schemas/TargetDatabase/14.json', '{"version":14}\n')
        self.write('core/database/schemas/TargetDatabase/14.json', '{"version":14}\n')
        self.write('AGENTS.md', '# Agents updated\n')
        self.commit('structural')

        r_struct = evaluate_prefilter(self.repo, b2, 'HEAD')
        docs = {c['doc'] for c in r_struct['candidateContracts']}
        gov = {c['doc']: c for c in r_struct['governanceDocs']}
        self.assertEqual({'docs/architecture/mvi-architecture.md', 'docs/architecture/design-system.md', 'docs/architecture/data-layer.md'}, docs)
        self.assertNotIn('docs/architecture/README.md', docs)
        self.assertIn('llms.txt', gov)
        self.assertIn('AGENTS.md', gov)
        self.assertTrue(gov['AGENTS.md']['verifyDocsPartial'])

    def test_relocated_android_manifest_triggers_registry_audit(self) -> None:
        self.seed_standard_docs()
        manifest = 'app/androidApp/src/main/AndroidManifest.xml'
        self.write(manifest, '<manifest/>\n')
        base = self.commit('base')
        self.write(manifest, '<manifest><application/></manifest>\n')
        self.commit('change app manifest')

        report = evaluate_prefilter(self.repo, base, 'HEAD')
        governance = {item['doc']: item for item in report['governanceDocs']}
        self.assertEqual(1, report['counts']['tier1BehavioralFiles'])
        self.assertTrue(governance['AGENTS.md']['verifyDocsPartial'])

    def test_streaming_patch_chunks_worktree_base_diverged_summary_and_exit2(self) -> None:
        self.seed_standard_docs()
        big_lines = '\n'.join(f'  "line_{i}": {i},' for i in range(950))
        self.write('core/data/schemas/TargetDatabase/13.json', f'{{\n{big_lines}\n}}\n')
        self.write('app/src/main/java/com/eli/ballisticspec/Large.kt', '\n'.join(f'// pad {i}\nval v{i} = {i}' for i in range(300)) + '\n')
        fork = self.commit('fork')

        # Advance base branch separately to trigger baseDiverged=True
        subprocess.run(['git', 'checkout', '-q', '-b', 'feat/work'], cwd=self.repo, check=True)
        # Update 13.json with 850 changed lines (triggers >700 line chunk split!) and Large.kt >128KB (triggers streaming cap!)
        new_big = '\n'.join(f'  "line_new_{i}": {i},' for i in range(850))
        self.write('core/data/schemas/TargetDatabase/13.json', f'{{\n{new_big}\n}}\n')
        self.write('app/src/main/java/com/eli/ballisticspec/Large.kt', '\n'.join(f'val changed_{i} = "{"x"*80}"' for i in range(1400)) + '\n')
        self.commit('feat commit')

        # Create an untracked Kotlin file in worktree
        self.write('feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/UntrackedHelper.kt', 'package com.eli.ballisticspec.feature.sniper.ui\nclass UntrackedHelper\n')

        # Advance original branch (create 'master' / base_oid ahead)
        base_branch = self.commit_on_new_branch_from(fork, 'upstream-base')

        patch_path = self.repo / 'build/agent-evidence/test.patch'
        summary_path = self.repo / 'build/agent-evidence/summary.md'
        summary_path.parent.mkdir(parents=True, exist_ok=True)
        summary_path.write_text('## Existing section\n\nKeep me.\n', encoding='utf-8')

        report = evaluate_prefilter(
            self.repo,
            base_branch,
            'HEAD',
            worktree=True,
            write_patch_path=patch_path,
            patch_context=3,
        )
        self.assertTrue(report['baseDiverged'])
        self.assertEqual(fork, report['mergeBase'])
        self.assertEqual('WORKTREE_ONLY', report['scope'])
        self.assertIn('feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/UntrackedHelper.kt', report['worktree']['untrackedPaths'])

        idx = {item['path']: item for item in report['patchIndex']}
        self.assertTrue(idx['app/src/main/java/com/eli/ballisticspec/Large.kt']['truncated'])
        self.assertFalse(idx['core/data/schemas/TargetDatabase/13.json']['truncated'])
        json_chunks = idx['core/data/schemas/TargetDatabase/13.json']['chunks']
        self.assertGreaterEqual(len(json_chunks), 2)
        for s, e in json_chunks:
            self.assertLessEqual(e - s + 1, 700)

        # CLI summary append preserves prior text + exit 2 on invalid base
        old_argv = sys.argv
        try:
            sys.argv = [
                'doc_drift_prefilter.py',
                '--repo-root', str(self.repo),
                '--base', base_branch,
                '--candidate', 'HEAD',
                '--worktree',
                '--summary-output', str(summary_path),
            ]
            self.assertEqual(0, prefilter_main())
            summary_body = summary_path.read_text(encoding='utf-8')
            self.assertIn('Keep me.', summary_body)
            self.assertIn('## Behavioral doc-drift prefilter (advisory)', summary_body)

            sys.argv = ['doc_drift_prefilter.py', '--repo-root', str(self.repo), '--base', 'nonexistent-ref']
            self.assertEqual(2, prefilter_main())
        finally:
            sys.argv = old_argv

    def commit_on_new_branch_from(self, start_rev: str, branch_name: str) -> str:
        cur = self.rev_parse('HEAD')
        # Add commit on detached branch tip without losing worktree untracked file
        subprocess.run(['git', 'branch', branch_name, start_rev], cwd=self.repo, check=True)
        # Create commit object cleanly using commit-tree
        tree = subprocess.run(['git', 'rev-parse', f'{start_rev}^{{tree}}'], cwd=self.repo, check=True, capture_output=True, text=True).stdout.strip()
        new_base = subprocess.run(['git', 'commit-tree', tree, '-p', start_rev, '-m', 'upstream'], cwd=self.repo, check=True, capture_output=True, text=True).stdout.strip()
        subprocess.run(['git', 'branch', '-f', branch_name, new_base], cwd=self.repo, check=True)
        self.assertEqual(cur, self.rev_parse('HEAD'))
        return new_base

    def test_nested_import_after_resolved_import_fun_interface_and_annotations(self) -> None:
        self.seed_standard_docs()
        self.write(
            'core/model/FirstDep.kt',
            'package com.eli.ballisticspec.core.model\nclass FirstDep\n',
        )
        self.write(
            'core/model/OuterContainer.kt',
            'package com.eli.ballisticspec.core.model\n'
            'fun interface OuterCallback { fun onEvent() }\n'
            'class OuterContainer { enum class InnerMode { FAST } }\n',
        )
        self.write(
            'feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticUseCases.kt',
            'package com.eli.ballisticspec.ui.ballistics\n'
            'import com.eli.ballisticspec.core.model.FirstDep\n'
            'import com.eli.ballisticspec.core.model.OuterContainer.InnerMode\n'
            '@Composable fun BallisticUseCases(a: FirstDep, m: InnerMode) {}\n',
        )
        self.write(
            'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperScreen.kt',
            'package com.eli.ballisticspec.feature.sniper.ui\n'
            'import com.eli.ballisticspec.core.model.OuterCallback\n'
            'import com.eli.ballisticspec.ui.ballistics.BallisticUseCases\n'
            'class SniperScreen(val cb: OuterCallback)\n',
        )
        base = self.commit('base nested')
        self.write(
            'core/model/OuterContainer.kt',
            'package com.eli.ballisticspec.core.model\n'
            'fun interface OuterCallback { fun onEvent(x: Int) }\n'
            'class OuterContainer { enum class InnerMode { FAST, ACCURATE } }\n',
        )
        self.commit('edit outer container')

        r = evaluate_prefilter(self.repo, base, 'HEAD')
        docs = {c['doc']: c for c in r['candidateContracts']}
        self.assertIn('docs/features/ballistic-table.md', docs)
        self.assertIn('docs/features/sniper-mode.md', docs)

    def test_tier1_wrapper_yaml_summary_cap_and_exit2_summary(self) -> None:
        self.seed_standard_docs()
        self.write('gradlew', '#!/bin/sh\n')
        self.write('.github/workflows/ci.yaml', 'name: CI\n')
        base = self.commit('base tier1')
        self.write('gradlew', '#!/bin/sh\necho hi\n')
        self.write('.github/workflows/ci.yaml', 'name: CI2\n')
        self.commit('edit wrapper and yaml')

        r = evaluate_prefilter(self.repo, base, 'HEAD')
        self.assertEqual(2, r['counts']['tier1BehavioralFiles'])

        from doc_drift_prefilter import render_summary_markdown
        fake_report = {
            'scope': 'GIT_CANDIDATE',
            'base': base,
            'mergeBase': base,
            'candidate': self.rev_parse('HEAD'),
            'baseDiverged': False,
            'counts': {'tier1BehavioralFiles': 1, 'candidateContracts': 0, 'skippedAdrs': 0},
            'candidateContracts': [],
            'governanceDocs': [],
            'ledgerAdvisory': None,
            'hubAlerts': [
                {'path': f'core/Hub{i}.kt', 'affectedContractCount': 6, 'topContracts': ['docs/a.md']}
                for i in range(18)
            ],
        }
        md = render_summary_markdown(fake_report)
        self.assertIn('Hub14.kt', md)
        self.assertNotIn('Hub15.kt', md)
        self.assertIn('(+3 more shared-hub notices; see artifact.)', md)

        summary_err = self.repo / 'build/agent-evidence/err-summary.md'
        old_argv = sys.argv
        try:
            sys.argv = [
                'doc_drift_prefilter.py',
                '--repo-root', str(self.repo),
                '--base', 'nonexistent-ref',
                '--summary-output', str(summary_err),
            ]
            self.assertEqual(2, prefilter_main())
        finally:
            sys.argv = old_argv
        err_text = summary_err.read_text(encoding='utf-8')
        self.assertIn('Prefilter unavailable (advisory exit `2`)', err_text)

    def test_metro_graphs_and_bindings_route_to_mvi_and_act_as_wiring_hubs(self):
        from doc_drift_prefilter import is_wiring_hub, structural_matches_for_path
        self.assertTrue(is_wiring_hub('app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt'))
        self.assertTrue(is_wiring_hub('app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppGraph.kt'))
        self.assertTrue(is_wiring_hub('feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/di/SettingsFeatureBindings.kt'))
        self.assertIn(
            ('docs/architecture/mvi-architecture.md', 'structural:metro_di', False),
            structural_matches_for_path('app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt'),
        )
        self.assertIn(
            ('docs/architecture/mvi-architecture.md', 'structural:metro_di', False),
            structural_matches_for_path('feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/di/SettingsFeatureBindings.kt'),
        )


if __name__ == '__main__':
    unittest.main()
