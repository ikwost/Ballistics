"""Hermetic unit tests for scripts/agent/sync_ios_strings.py."""
from __future__ import annotations

import json
import pathlib
import sys
import tempfile
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import sync_ios_strings  # noqa: E402


def write_xml(res_dir: pathlib.Path, folder: str, entries: dict[str, str]) -> None:
    target = res_dir / folder
    target.mkdir(parents=True, exist_ok=True)
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for key, val in entries.items():
        lines.append(f'    <string name="{key}">{val}</string>')
    lines.append("</resources>\n")
    (target / "strings.xml").write_text("\n".join(lines), encoding="utf-8")


def write_required_alias_pairs(res_dir: pathlib.Path, entries: dict[str, str]) -> None:
    for canon, legacy in sync_ios_strings.LEGACY_ALIAS_PAIRS:
        write_xml(res_dir, f"values-{canon}", entries)
        write_xml(res_dir, f"values-{legacy}", entries)


class SyncIosStringsTest(unittest.TestCase):
    def test_locale_mapping_escapes_and_format_conversion(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            res = root / "res"
            base = {
                "settings_title": "Settings",
                "turret": r"Label: %1$s (%2$d clicks, %3$+.2f MOA)",
                "accuracy": r"Accuracy: %1$.1f%%",
                "humidity": "Humidity 0% to 100%",
                "escaped": r"Line1\nLine2 \'quote\' \"q\" (+0.0\)",
                "bidi": r"\u2066%1$s\u2069",
            }
            write_xml(res, "values", base)
            write_required_alias_pairs(res, base)
            write_xml(res, "values-zh-rCN", base)
            write_xml(res, "values-zh-rTW", base)
            write_xml(res, "values-ar-rEG", base)

            sk = root / "StringKey.kt"
            sk.write_text('override val stableCode: String = "settings_title"\n', encoding="utf-8")

            out = root / "Localizable.xcstrings"
            rc = sync_ios_strings.main([
                "--repo-root", str(root),
                "--android-res", str(res),
                "--string-key-kt", str(sk),
                "--output", str(out),
                "--write",
            ])
            self.assertEqual(rc, 0)
            self.assertTrue(out.is_file())
            raw_bytes = out.read_bytes()
            self.assertFalse(raw_bytes.startswith(b"\xef\xbb\xbf"))

            catalog = json.loads(raw_bytes.decode("utf-8"))
            self.assertEqual(catalog["sourceLanguage"], "en")
            self.assertEqual(catalog["version"], "1.0")
            locs = catalog["strings"]["settings_title"]["localizations"]
            for expected_tag in ("en", "he", "id", "nb", "fil", "zh-Hans", "zh-Hant", "ar-EG"):
                self.assertIn(expected_tag, locs)
            for skipped_tag in ("iw", "in", "no", "tl"):
                self.assertNotIn(skipped_tag, locs)

            self.assertEqual(
                catalog["strings"]["turret"]["localizations"]["en"]["stringUnit"]["value"],
                "Label: %1$@ (%2$lld clicks, %3$+.2f MOA)",
            )
            self.assertEqual(
                catalog["strings"]["accuracy"]["localizations"]["en"]["stringUnit"]["value"],
                "Accuracy: %1$.1f%%",
            )
            self.assertEqual(
                catalog["strings"]["humidity"]["localizations"]["en"]["stringUnit"]["value"],
                "Humidity 0% to 100%",
            )
            self.assertEqual(
                catalog["strings"]["escaped"]["localizations"]["en"]["stringUnit"]["value"],
                "Line1\nLine2 'quote' \"q\" (+0.0)",
            )
            self.assertEqual(
                catalog["strings"]["bidi"]["localizations"]["ar-EG"]["stringUnit"]["value"],
                "\u2066%1$@\u2069",
            )

            rc_check = sync_ios_strings.main([
                "--repo-root", str(root),
                "--android-res", str(res),
                "--string-key-kt", str(sk),
                "--check-file", str(out),
            ])
            self.assertEqual(rc_check, 0)

    def test_mismatched_alias_pair_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            res = root / "res"
            base = {"settings_title": "Settings"}
            write_xml(res, "values", base)
            write_required_alias_pairs(res, base)
            write_xml(res, "values-iw", {"settings_title": "Different"})

            with self.assertRaises(sync_ios_strings.ParityError):
                sync_ios_strings.build_xcstrings_catalog(res)

    def test_format_signature_mismatch_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            res = root / "res"
            write_xml(res, "values", {"fmt": "%1$d clicks"})
            write_required_alias_pairs(res, {"fmt": "%1$d clicks"})
            write_xml(res, "values-de", {"fmt": "%1$s clicks"})

            with self.assertRaises(sync_ios_strings.ParityError):
                sync_ios_strings.build_xcstrings_catalog(res)

    def test_missing_contract_key_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            res = root / "res"
            base = {"settings_title": "Settings"}
            write_xml(res, "values", base)
            write_required_alias_pairs(res, base)
            sk = root / "StringKey.kt"
            sk.write_text('override val stableCode: String = "missing_key"\n', encoding="utf-8")

            with self.assertRaises(sync_ios_strings.ParityError):
                sync_ios_strings.build_xcstrings_catalog(res, string_key_kt=sk)


if __name__ == "__main__":
    unittest.main()
