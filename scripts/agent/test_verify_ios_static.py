"""Hermetic unit tests for scripts/agent/verify_ios_static.py."""
from __future__ import annotations

import io
import json
import pathlib
import sys
import tempfile
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import verify_ios_static as vis  # noqa: E402


class TestVerifyIosStatic(unittest.TestCase):
    def test_swift_lexer_preserves_interpolations_and_division(self) -> None:
        src = (
            'let url = "https://example.com/a/b" // trailing comment /* ignored */\n'
            '/* outer /* nested */ still comment */\n'
            'let x = a / b / c\n'
            'let msg = "val \\(BallisticLocalization.format(key: "fmt_k", arguments: ["hi" as NSString]))"\n'
        )
        mask, no_comm = vis.lex_swift(src)
        self.assertEqual(len(mask), len(src))
        self.assertEqual(len(no_comm), len(src))
        self.assertNotIn("nested", no_comm)
        self.assertIn("https://example.com/a/b", no_comm)
        self.assertIn("a / b / c", mask)
        self.assertIn("BallisticLocalization.format", mask)
        self.assertIn("BallisticLocalization.format", no_comm)

    def test_swift_lexer_balances_nested_parens_inside_interpolation(self) -> None:
        src = (
            "public struct Foo {\n"
            "    public var fn: () -> String = {\n"
            '        return MakeIt(name: "Group \\(letters[count])")\n'
            "    }\n"
            "}\n"
        )
        mask, _ = vis.lex_swift(src)
        open_b = mask.find("{")
        close_b = vis.find_matching_delim(mask, open_b, "{", "}")
        self.assertEqual(close_b, len(mask.rstrip("\n")) - 1)

    def test_kotlin_enum_to_swift_case_handles_screaming_and_pascal(self) -> None:
        self.assertEqual(vis.kotlin_enum_to_swift_case("MOA_QUARTER"), "moaQuarter")
        self.assertEqual(vis.kotlin_enum_to_swift_case("NONE"), "none")
        self.assertEqual(vis.kotlin_enum_to_swift_case("InvalidInput"), "invalidInput")
        self.assertEqual(vis.kotlin_enum_to_swift_case("UnsupportedCombination"), "unsupportedCombination")

    def test_parse_kotlin_enums_handles_trailing_commas_comments_and_annotations(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            kt_dir = root / "core/model/src/commonMain/kotlin"
            kt_dir.mkdir(parents=True)
            (kt_dir / "Enums.kt").write_text(
                'package test\n'
                'enum class TrailingErr {\n'
                '    NO_INTERNET,\n'
                '    TIMEOUT,\n'
                '}\n'
                'enum class TurretInc(val moa: Float, val isMil: Boolean = false) {\n'
                '    MIL_TENTH(0.343775f, isMil = true), // 0.1 MIL = ~0.3438 (1 cm @ 100m, a)\n'
                '    MOA_QUARTER(0.25f),\n'
                '    ;\n'
                '    companion object { val count = 2 }\n'
                '}\n'
                'enum class AppLang {\n'
                '    @Deprecated("old") LEGACY,\n'
                '    SYSTEM,\n'
                '    ;\n'
                '}\n'
                'data class Wrapper(val unit: TurretInc)\n',
                encoding="utf-8",
            )
            enums, props = vis.parse_kotlin_enums_and_props(root)
            self.assertEqual(enums["TrailingErr"], {"noInternet", "timeout"})
            self.assertEqual(enums["TurretInc"], {"milTenth", "moaQuarter"})
            self.assertEqual(enums["AppLang"], {"legacy", "system"})
            self.assertEqual(props[("Wrapper", "unit")], "TurretInc")

    def test_switch_parity_disambiguates_class_prop_and_nil_vs_none(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            (root / "core/model/src/commonMain/kotlin").mkdir(parents=True)
            (root / "core/model/src/commonMain/kotlin/Types.kt").write_text(
                "enum class Diag { NONE, VERTICAL }\n"
                "enum class UnitA { MOA, MIL }\n"
                "enum class UnitB { YARDS, METERS }\n"
                "data class DefA(val unit: UnitA)\n"
                "data class DefB(val unit: UnitB)\n",
                encoding="utf-8",
            )
            sw_dir = root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecSharedBridge"
            sw_dir.mkdir(parents=True)
            funcs = "\n".join(
                f"    static func m{i}(_ d: Diag?) {{ switch d {{ case .none: break; case .vertical: break; case nil: break }} }}"
                for i in range(20)
            )
            (sw_dir / "SharedGraphContainer.swift").write_text(
                "struct SharedGraphContainer {\n"
                "    static func mapA(_ d: DefA) { switch d.unit { case .moa: break; case .mil: break } }\n"
                "    static func mapB(_ d: DefB) { switch d.unit { case .yards: break; case .meters: break } }\n"
                f"{funcs}\n"
                "}\n",
                encoding="utf-8",
            )
            res = vis.check_enum_switch_parity(root)
            self.assertTrue(res.passed, res.errors)

            # Now remove .none from one Diag switch -> must FAIL
            txt = (sw_dir / "SharedGraphContainer.swift").read_text(encoding="utf-8")
            (sw_dir / "SharedGraphContainer.swift").write_text(
                txt.replace("case .none: break; ", "", 1), encoding="utf-8"
            )
            res_fail = vis.check_enum_switch_parity(root)
            self.assertFalse(res_fail.passed)
            self.assertTrue(any("missing=['none']" in e for e in res_fail.errors), res_fail.errors)

    def test_deeplink_vacuous_empty_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            kt = root / "app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt"
            sw = root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecClients/DeepLinkParser.swift"
            kt.parent.mkdir(parents=True)
            sw.parent.mkdir(parents=True)
            kt.write_text('// "app://comment_only"\nclass A {}\n', encoding="utf-8")
            sw.write_text('// "app://comment_only"\nenum DeepLinkParser {}\n', encoding="utf-8")
            res = vis.check_deeplinks(root)
            self.assertFalse(res.passed)

    def test_localization_and_format_guards(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            sw_dir = root / "app/iosApp/Packages/BallisticSpecIOS/Sources/Feature"
            sw_dir.mkdir(parents=True)
            android_strings = {
                "settings_title": "Settings",
                "fmt_two": "Hello %2$s #%1$d",
                "err_a": "A",
                "err_b": "B",
            }
            (sw_dir / "Sample.swift").write_text(
                'public enum AppStringKey: String, Equatable, Sendable {\n'
                '    case settingsTitle = "settings_title"\n'
                '}\n'
                'func test(flag: Bool) {\n'
                '    errorLocalizationKey = flag\n'
                '        ? "err_a"\n'
                '        : "err_b"\n'
                '    let msg = "\\(BallisticLocalization.format(key: "fmt_two", arguments: [1, max(a, b) as NSString,]))"\n'
                '}\n',
                encoding="utf-8",
            )
            res = vis.check_localization_and_format(root, android_strings)
            self.assertTrue(res.passed, res.errors)

            # Missing NSString on %s slot must FAIL
            (sw_dir / "Sample.swift").write_text(
                'let msg = BallisticLocalization.format(key: "fmt_two", arguments: [1, name])\n',
                encoding="utf-8",
            )
            res_fail = vis.check_localization_and_format(root, android_strings)
            self.assertFalse(res_fail.passed)
            self.assertTrue(any("missing 'as NSString'" in e for e in res_fail.errors), res_fail.errors)

    def test_outline_and_section_cover_tca_generics_backticks_duplicates_and_package(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            p = pathlib.Path(tmp) / "Feature.swift"
            p.write_text(
                '@Reducer\n'
                'public struct SampleFeature {\n'
                '    public static let `default` = SampleFeature()\n'
                '    public var body: some ReducerOf<Self> {\n'
                '        Reduce { state, action in\n'
                '            switch action {\n'
                '            case .tap:\n'
                '                return .none\n'
                '            case let .loaded(v):\n'
                '                return .none\n'
                '            }\n'
                '        }\n'
                '    }\n'
                '    func pickerRow<T: Hashable>(x: T) {\n'
                '        _ = x\n'
                '    }\n'
                '    func dup() { }\n'
                '    func dup() { }\n'
                '}\n'
                'private extension SampleFeature.State {\n'
                '    var flag: Bool { true }\n'
                '}\n',
                encoding="utf-8",
            )
            secs = vis.extract_swift_sections(p)
            sels = [s["selector"] for s in secs]
            self.assertIn("let default", sels)
            self.assertIn("case .tap", sels)
            self.assertIn("case .loaded", sels)
            self.assertIn("func pickerRow", sels)
            self.assertIn("func dup", sels)
            self.assertIn("func dup#2", sels)
            self.assertIn("extension SampleFeature.State", sels)

            found_struct = vis.resolve_section(secs, "struct SampleFeature")
            self.assertIsNotNone(found_struct)
            self.assertEqual(found_struct["start_line"], 1)  # includes @Reducer

            pkg = pathlib.Path(tmp) / "Package.swift"
            pkg.write_text(
                'let package = Package(\n'
                '    targets: [\n'
                '        .target(name: "Core"),\n'
                '        .testTarget(name: "CoreTests"),\n'
                '    ]\n'
                ')\n',
                encoding="utf-8",
            )
            pkg_secs = vis.extract_swift_sections(pkg)
            self.assertEqual([s["selector"] for s in pkg_secs], ["target Core", "testTarget CoreTests"])

    def test_unicode_stdout_cp1252_safe(self) -> None:
        buf = io.StringIO()
        old = sys.stdout
        try:
            sys.stdout = buf
            vis._configure_stdio()
            with tempfile.TemporaryDirectory() as tmp:
                f = pathlib.Path(tmp) / "Uni.swift"
                f.write_text('struct Uni { let s = "━ 🎯 ⚡ Δ עברית" }\n', encoding="utf-8")
                rc = vis.main(["--outline", str(f)])
                self.assertEqual(rc, 0)
        finally:
            sys.stdout = old


if __name__ == "__main__":
    unittest.main()
