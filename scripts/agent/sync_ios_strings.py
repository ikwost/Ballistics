"""Deterministic SSOT Android strings.xml -> Apple Localizable.xcstrings generator and parity verifier."""
from __future__ import annotations

import argparse
import json
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

LEGACY_ALIAS_PAIRS = (
    ("he", "iw"),
    ("id", "in"),
    ("nb", "no"),
    ("fil", "tl"),
)
SKIPPED_ALIAS_DIRS = {f"values-{legacy}" for _, legacy in LEGACY_ALIAS_PAIRS}

ESCAPE_RE = re.compile(r'\\(?:u([0-9a-fA-F]{4})|([nrt\'"\\])|(.))')
FORMAT_RE = re.compile(r'%(?:(\d+)\$)?([-#+0,(]*)(\d*)(?:\.(\d+))?([sdf%])')
STRING_KEY_RE = re.compile(r'override\s+val\s+stableCode\s*:\s*String\s*=\s*"([^"]+)"')
LOCALIZATION_KEY_BLOCK_RE = re.compile(
    r'var\s+localizationKey\s*:\s*String\s*\{(.*?)\n\s*\}',
    re.DOTALL,
)
LOCALIZATION_KEY_CASE_RE = re.compile(r'return\s+"([a-z0-9_]+)"|"([a-z0-9_]+)"')


class ParityError(ValueError):
    """Raised when Android strings.xml, Apple locale mapping, or code contracts diverge."""


def android_dir_to_apple_locale(dir_name: str) -> str | None:
    """Map an Android values* directory name to a canonical Apple .xcstrings BCP-47 tag."""
    if dir_name == "values":
        return "en"
    if dir_name in SKIPPED_ALIAS_DIRS:
        return None
    if not dir_name.startswith("values-"):
        raise ParityError(f"Unexpected Android resource directory name: {dir_name}")
    suffix = dir_name[len("values-"):]
    if suffix == "zh-rCN":
        return "zh-Hans"
    if suffix == "zh-rTW":
        return "zh-Hant"
    match = re.fullmatch(r"([a-z]{2,3})-r([A-Z]{2})", suffix)
    if match:
        return f"{match.group(1)}-{match.group(2)}"
    if re.fullmatch(r"[a-z]{2,3}", suffix):
        return suffix
    raise ParityError(f"Unsupported Android locale qualifier: {dir_name}")


def decode_android_escapes(text: str) -> str:
    """Decode Android XML string backslash escapes into plain Unicode characters."""
    escape_map = {
        "n": "\n",
        "r": "\r",
        "t": "\t",
        "'": "'",
        '"': '"',
        "\\": "\\",
    }

    def _replace(match: re.Match[str]) -> str:
        hex_code, simple, other = match.groups()
        if hex_code is not None:
            return chr(int(hex_code, 16))
        if simple is not None:
            return escape_map[simple]
        return other

    return ESCAPE_RE.sub(_replace, text)


def convert_format_specifiers(text: str) -> tuple[str, str]:
    """Convert Android printf tokens to Apple .xcstrings tokens and return (converted, signature)."""
    if "%" not in text:
        return text, ""

    index = 0
    signature: list[str] = []

    def _replace(match: re.Match[str]) -> str:
        nonlocal index
        pos_str, flags, width, precision, kind = match.groups()
        if kind == "%":
            return "%%"
        if pos_str is not None:
            arg_idx = int(pos_str)
        else:
            index += 1
            arg_idx = index
        if arg_idx < 1:
            raise ParityError(f"Format argument indices start at 1: {match.group(0)}")

        dot_prec = f".{precision}" if precision is not None else ""
        if kind == "s":
            apple_kind = "@"
        elif kind == "d":
            apple_kind = "lld"
        elif kind == "f":
            apple_kind = "f"
        else:
            raise ParityError(f"Unsupported format conversion %{kind}")

        signature.append(f"{arg_idx}:{apple_kind}")
        if pos_str is not None:
            return f"%{pos_str}${flags}{width}{dot_prec}{apple_kind}"
        return f"%{flags}{width}{dot_prec}{apple_kind}"

    converted = FORMAT_RE.sub(_replace, text)
    return converted, "|".join(sorted(signature))


def parse_strings_xml(path: pathlib.Path) -> dict[str, str]:
    """Parse one Android strings.xml file into raw {name: text} pairs."""
    try:
        tree = ET.parse(path)
    except ET.ParseError as exc:
        raise ParityError(f"Invalid XML in {path}: {exc}") from exc

    root = tree.getroot()
    if root.tag != "resources":
        raise ParityError(f"Expected <resources> root in {path}, got <{root.tag}>")

    entries: dict[str, str] = {}
    for child in root:
        if child.tag != "string":
            continue
        name = child.attrib.get("name")
        if not name:
            raise ParityError(f"Missing string name attribute in {path}")
        if name in entries:
            raise ParityError(f"Duplicate string key '{name}' in {path}")
        entries[name] = "".join(child.itertext())
    return entries


def extract_string_keys(path: pathlib.Path) -> list[str]:
    """Extract stableCode constants declared inside StringKey.kt."""
    text = path.read_text(encoding="utf-8")
    keys = STRING_KEY_RE.findall(text)
    if not keys:
        raise ParityError(f"No StringKey.stableCode entries found in {path}")
    return keys


def extract_app_destination_keys(path: pathlib.Path) -> list[str]:
    """Extract AppDestination.localizationKey return literals from AppModels.swift."""
    text = path.read_text(encoding="utf-8")
    block_match = LOCALIZATION_KEY_BLOCK_RE.search(text)
    if not block_match:
        raise ParityError(f"Missing AppDestination.localizationKey property in {path}")
    block = block_match.group(1)
    keys = [m.group(1) or m.group(2) for m in LOCALIZATION_KEY_CASE_RE.finditer(block)]
    if not keys:
        raise ParityError(f"No localizationKey cases found in {path}")
    return keys


def build_xcstrings_catalog(
    android_res_dir: pathlib.Path,
    string_key_kt: pathlib.Path | None = None,
    app_models_swift: pathlib.Path | None = None,
) -> tuple[dict[str, object], dict[str, int]]:
    """Validate all Android strings.xml locales and return (xcstrings_dict, stats)."""
    if not android_res_dir.is_dir():
        raise ParityError(f"Missing Android resource root: {android_res_dir}")

    base_xml = android_res_dir / "values" / "strings.xml"
    if not base_xml.is_file():
        raise ParityError(f"Missing base strings.xml: {base_xml}")

    locale_dirs = sorted(
        p for p in android_res_dir.glob("values*")
        if p.is_dir() and (p / "strings.xml").is_file()
    )
    if not locale_dirs:
        raise ParityError(f"No values*/strings.xml files found under {android_res_dir}")

    raw_by_dir: dict[str, dict[str, str]] = {}
    for d in locale_dirs:
        raw_by_dir[d.name] = parse_strings_xml(d / "strings.xml")

    base_raw = raw_by_dir["values"]
    if not base_raw:
        raise ParityError(f"Base strings.xml has zero keys: {base_xml}")

    # Validate Android legacy alias pairs before deduplicating to canonical Apple locales.
    for canonical, legacy in LEGACY_ALIAS_PAIRS:
        canon_dir = f"values-{canonical}"
        legacy_dir = f"values-{legacy}"
        if canon_dir not in raw_by_dir or legacy_dir not in raw_by_dir:
            raise ParityError(f"Required locale pair missing: {canon_dir} / {legacy_dir}")
        left = raw_by_dir[canon_dir]
        right = raw_by_dir[legacy_dir]
        for key in base_raw:
            if left.get(key) != right.get(key):
                raise ParityError(f"Alias pair {canonical}/{legacy} differs for key '{key}'")

    # Validate full key parity and map canonical directories to Apple BCP-47 tags.
    apple_locales: dict[str, dict[str, str]] = {}
    base_signatures: dict[str, str] = {}

    for dir_name, entries in raw_by_dir.items():
        missing = sorted(set(base_raw) - set(entries))
        if missing:
            raise ParityError(f"{dir_name}: missing {len(missing)} key(s), first: {missing[0]}")
        extra = sorted(set(entries) - set(base_raw))
        if extra:
            raise ParityError(f"{dir_name}: extra {len(extra)} key(s), first: {extra[0]}")

        apple_tag = android_dir_to_apple_locale(dir_name)
        if apple_tag is None:
            continue
        if apple_tag in apple_locales:
            raise ParityError(f"Duplicate Apple locale mapping '{apple_tag}' from {dir_name}")

        converted_map: dict[str, str] = {}
        sigs: dict[str, str] = {}
        for key, raw_val in entries.items():
            decoded = decode_android_escapes(raw_val)
            converted, sig = convert_format_specifiers(decoded)
            converted_map[key] = converted
            sigs[key] = sig

        if apple_tag == "en":
            base_signatures = sigs
        else:
            for key, expected_sig in base_signatures.items():
                if sigs[key] != expected_sig:
                    raise ParityError(
                        f"{dir_name} ({apple_tag}): format specifier signature mismatch for '{key}': "
                        f"expected '{expected_sig}', got '{sigs[key]}'"
                    )

        apple_locales[apple_tag] = converted_map

    if not base_signatures:
        base_en = apple_locales.get("en", {})
        for key, val in base_en.items():
            _, sig = convert_format_specifiers(val)
            base_signatures[key] = sig
        for apple_tag, converted_map in apple_locales.items():
            if apple_tag == "en":
                continue
            for key, raw_val in raw_by_dir[
                next(d for d in raw_by_dir if android_dir_to_apple_locale(d) == apple_tag)
            ].items():
                _, sig = convert_format_specifiers(decode_android_escapes(raw_val))
                if sig != base_signatures[key]:
                    raise ParityError(
                        f"{apple_tag}: format specifier signature mismatch for '{key}': "
                        f"expected '{base_signatures[key]}', got '{sig}'"
                    )

    contract_keys: list[str] = []
    if string_key_kt is not None and string_key_kt.is_file():
        contract_keys.extend(extract_string_keys(string_key_kt))
    if app_models_swift is not None and app_models_swift.is_file():
        contract_keys.extend(extract_app_destination_keys(app_models_swift))

    for req_key in contract_keys:
        if req_key not in base_raw:
            raise ParityError(f"Missing required localization key '{req_key}' in values/strings.xml")

    strings_obj: dict[str, object] = {}
    sorted_tags = sorted(apple_locales.keys())
    for key in sorted(base_raw.keys()):
        localizations: dict[str, object] = {}
        for tag in sorted_tags:
            localizations[tag] = {
                "stringUnit": {
                    "state": "translated",
                    "value": apple_locales[tag][key],
                }
            }
        strings_obj[key] = {
            "extractionState": "manual",
            "localizations": localizations,
        }

    catalog: dict[str, object] = {
        "sourceLanguage": "en",
        "strings": strings_obj,
        "version": "1.0",
    }
    stats = {
        "android_files": len(raw_by_dir),
        "apple_locales": len(apple_locales),
        "keys": len(base_raw),
        "contract_keys": len(set(contract_keys)),
    }
    return catalog, stats


def serialize_catalog(catalog: dict[str, object]) -> bytes:
    """Serialize .xcstrings JSON deterministically as compact UTF-8 without BOM."""
    text = json.dumps(catalog, ensure_ascii=False, separators=(",", ":"), sort_keys=True) + "\n"
    return text.encode("utf-8")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo-root", type=pathlib.Path, default=pathlib.Path("."))
    parser.add_argument("--android-res", type=pathlib.Path, default=None)
    parser.add_argument("--output", type=pathlib.Path, default=None)
    parser.add_argument("--string-key-kt", type=pathlib.Path, default=None)
    parser.add_argument("--app-models-swift", type=pathlib.Path, default=None)
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--verify", action="store_true", help="Verify parity in memory (default).")
    group.add_argument("--write", action="store_true", help="Write deterministic Localizable.xcstrings.")
    group.add_argument("--check-file", type=pathlib.Path, default=None, help="Verify file matches generated bytes.")
    args = parser.parse_args(argv)

    root = args.repo_root.resolve()
    android_res = (args.android_res or (root / "core/common/src/main/res")).resolve()
    output_path = (
        args.output
        or (root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecLocalization/Resources/Localizable.xcstrings")
    ).resolve()
    string_key_kt = (
        args.string_key_kt
        or (root / "core/localization/src/commonMain/kotlin/com/eli/ballisticspec/core/localization/StringKey.kt")
    ).resolve()
    app_models_swift = (
        args.app_models_swift
        or (root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecClients/AppModels.swift")
    ).resolve()

    try:
        catalog, stats = build_xcstrings_catalog(
            android_res_dir=android_res,
            string_key_kt=string_key_kt if string_key_kt.is_file() else None,
            app_models_swift=app_models_swift if app_models_swift.is_file() else None,
        )
        payload = serialize_catalog(catalog)
    except ParityError as exc:
        sys.stderr.write(f"FAIL: {exc}\n")
        return 1

    if args.check_file is not None:
        check_path = args.check_file.resolve()
        if not check_path.is_file():
            sys.stderr.write(f"FAIL: Missing Localizable.xcstrings at {check_path}\n")
            return 1
        actual = check_path.read_bytes()
        if actual != payload:
            sys.stderr.write(f"FAIL: {check_path} is out of date vs Android strings.xml\n")
            return 1
        print(
            f"PASS: {stats['android_files']} Android locales -> {stats['apple_locales']} Apple locales, "
            f"{stats['keys']} keys ({stats['contract_keys']} contract keys); catalog matches byte-for-byte."
        )
        return 0

    if args.write:
        output_path.parent.mkdir(parents=True, exist_ok=True)
        output_path.write_bytes(payload)
        print(
            f"PASS: wrote {output_path} ({stats['android_files']} Android locales -> "
            f"{stats['apple_locales']} Apple locales, {stats['keys']} keys, {len(payload)} bytes)."
        )
        return 0

    print(
        f"PASS: {stats['android_files']} Android locales -> {stats['apple_locales']} Apple locales, "
        f"{stats['keys']} keys ({stats['contract_keys']} contract keys); format specifiers and aliases verified."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
