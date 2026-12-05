"""Windows-native static verifier and structured Swift reader for BallisticSpec iOS."""
from __future__ import annotations

import argparse
import html
import json
import pathlib
import plistlib
import re
import sys
import xml.etree.ElementTree as ET
from dataclasses import dataclass

PRUNE_DIRS = {".build", ".swiftpm", "Frameworks", "DerivedData"}
PRUNE_SUFFIXES = (".xcodeproj", ".xcworkspace")

FORMAT_RE = re.compile(r"%(?:(\d+)\$)?([-#+0,(]*)(\d*)(?:\.(\d+))?([sdf%])")
ESCAPE_RE = re.compile(r'\\(?:u([0-9a-fA-F]{4})|([nrt\'"\\])|(.))')

BANNED_M3_COLOR_RE = re.compile(
    r"\bColor\.(?:primary|secondary|accentColor|background|surface|surfaceContainer|"
    r"onPrimary|onBackground|onSurfaceVariant|outline|error)\b"
)

ENUM_KEYWORDS = (
    "enum",
    "struct",
    "class",
    "protocol",
    "extension",
    "func",
    "var",
    "let",
)


@dataclass
class CheckResult:
    name: str
    passed: bool
    summary: str
    errors: list[str]


def _configure_stdio() -> None:
    for stream in (sys.stdout, sys.stderr):
        reconf = getattr(stream, "reconfigure", None)
        if callable(reconf):
            reconf(encoding="utf-8", errors="replace")


def lex_swift(raw: str) -> tuple[str, str]:
    """Return index-aligned (mask_code_only, strip_comments_only) views of Swift source.

    - strip_comments_only spaces out // and nested /* ... */ comments (keeping \\n/\\r).
    - mask_code_only additionally spaces string literal interiors while preserving
      recursive \\(...) interpolation code unmasked for structural scanning.
    Never lexes bare /.../ regexes because Swift division /.../ is common.
    """
    n = len(raw)
    mask = list(raw)
    no_comm = list(raw)

    # Mode stack entries: ("code", base_paren) | ("str", is_multi, hashes, paren_depth)
    modes: list[tuple] = [("code", 0)]
    paren_depth = 0
    comment_depth = 0
    i = 0

    def blank_at(idx: int, in_mask_only: bool) -> None:
        ch = raw[idx]
        if ch in ("\n", "\r"):
            return
        mask[idx] = " "
        if not in_mask_only:
            no_comm[idx] = " "

    def match_hashes_then_quote(pos: int) -> int | None:
        h = 0
        while pos + h < n and raw[pos + h] == "#":
            h += 1
        if pos + h < n and raw[pos + h] == '"':
            return h
        return None

    while i < n:
        ch = raw[i]
        if comment_depth > 0:
            if raw[i : i + 2] == "/*":
                blank_at(i, False)
                blank_at(i + 1, False)
                comment_depth += 1
                i += 2
                continue
            if raw[i : i + 2] == "*/":
                blank_at(i, False)
                blank_at(i + 1, False)
                comment_depth -= 1
                i += 2
                continue
            blank_at(i, False)
            i += 1
            continue

        top = modes[-1]
        if top[0] == "code":
            _, base_paren = top
            if raw[i : i + 2] == "//":
                while i < n and raw[i] not in ("\n", "\r"):
                    blank_at(i, False)
                    i += 1
                continue
            if raw[i : i + 2] == "/*":
                blank_at(i, False)
                blank_at(i + 1, False)
                comment_depth = 1
                i += 2
                continue
            hashes = match_hashes_then_quote(i)
            if hashes is not None:
                qstart = i + hashes
                is_multi = raw[qstart : qstart + 3] == '"""'
                delim_len = hashes + (3 if is_multi else 1)
                for k in range(i, qstart):
                    blank_at(k, True)
                # Keep quote chars masked in mask_code_only too so regexes don't see fake identifiers;
                # only replace interior in mask_code_only with spaces. Let's keep quotes as spaces or quotes?
                # Wait: keeping quotes in mask_code_only prevents merging adjacent tokens if any,
                # while keeping string interiors blanked! Keep delim chars in mask_code_only.
                i += delim_len
                modes.append(("str", is_multi, hashes, paren_depth))
                continue
            if ch == "(":
                paren_depth += 1
            elif ch == ")":
                if paren_depth > 0:
                    paren_depth -= 1
                if len(modes) > 1 and paren_depth == base_paren:
                    # End of \(...) interpolation
                    modes.pop()
                    i += 1
                    continue
            i += 1
            continue

        # Inside string literal mode
        _, is_multi, hashes, str_paren = top
        # Check closing delimiter
        if is_multi:
            close_pat = '"""' + ("#" * hashes)
        else:
            close_pat = '"' + ("#" * hashes)

        if (is_multi or ch != "\n") and raw.startswith(close_pat, i):
            for k in range(i + len(close_pat) - hashes, i + len(close_pat)):
                blank_at(k, True)
            i += len(close_pat)
            modes.pop()
            continue

        # Check escape / interpolation: \ + hashes * #
        interp_prefix = "\\" + ("#" * hashes)
        if raw.startswith(interp_prefix, i):
            after = i + len(interp_prefix)
            if after < n and raw[after] == "(":
                # Keep \( ... ) visible in mask_code_only
                for k in range(i, after):
                    blank_at(k, True)
                modes.append(("code", paren_depth))
                paren_depth += 1
                i = after + 1
                continue
            # Regular escaped sequence (e.g., \", \\, \n) — consume 2 chars safely
            blank_at(i, True)
            if i + 1 < n:
                blank_at(i + 1, True)
                i += 2
            else:
                i += 1
            continue

        blank_at(i, True)
        i += 1

    return "".join(mask), "".join(no_comm)


def strip_kotlin_comments(raw: str) -> tuple[str, str]:
    """Return index-aligned (mask_code_only, strip_comments_only) for Kotlin source."""
    n = len(raw)
    mask = list(raw)
    no_comm = list(raw)
    i = 0
    comment_depth = 0
    in_str = False
    is_multi = False

    def blank(idx: int, mask_only: bool) -> None:
        if raw[idx] in ("\n", "\r"):
            return
        mask[idx] = " "
        if not mask_only:
            no_comm[idx] = " "

    while i < n:
        if comment_depth > 0:
            if raw[i : i + 2] == "/*":
                blank(i, False)
                blank(i + 1, False)
                comment_depth += 1
                i += 2
                continue
            if raw[i : i + 2] == "*/":
                blank(i, False)
                blank(i + 1, False)
                comment_depth -= 1
                i += 2
                continue
            blank(i, False)
            i += 1
            continue

        if in_str:
            if is_multi:
                if raw.startswith('"""', i):
                    i += 3
                    in_str = False
                    is_multi = False
                    continue
                blank(i, True)
                i += 1
                continue
            if raw[i] == "\\":
                blank(i, True)
                if i + 1 < n:
                    blank(i + 1, True)
                    i += 2
                else:
                    i += 1
                continue
            if raw[i] == '"':
                in_str = False
                i += 1
                continue
            blank(i, True)
            i += 1
            continue

        if raw[i : i + 2] == "//":
            while i < n and raw[i] not in ("\n", "\r"):
                blank(i, False)
                i += 1
            continue
        if raw[i : i + 2] == "/*":
            blank(i, False)
            blank(i + 1, False)
            comment_depth = 1
            i += 2
            continue
        if raw.startswith('"""', i):
            in_str = True
            is_multi = True
            i += 3
            continue
        if raw[i] == '"':
            in_str = True
            is_multi = False
            i += 1
            continue
        i += 1

    return "".join(mask), "".join(no_comm)


def _should_prune_dir(name: str) -> bool:
    return name in PRUNE_DIRS or name.endswith(PRUNE_SUFFIXES)


def iter_swift_files(root: pathlib.Path, sub: str = "app/iosApp") -> list[pathlib.Path]:
    base = root / sub
    out: list[pathlib.Path] = []
    if not base.is_dir():
        return out
    stack = [base]
    while stack:
        cur = stack.pop()
        for entry in sorted(cur.iterdir(), key=lambda p: p.name):
            if entry.is_dir():
                if _should_prune_dir(entry.name):
                    continue
                stack.append(entry)
            elif entry.is_file() and entry.suffix == ".swift":
                out.append(entry)
    return sorted(out)


def find_matching_delim(text: str, start: int, open_ch: str, close_ch: str) -> int:
    depth = 0
    for idx in range(start, len(text)):
        c = text[idx]
        if c == open_ch:
            depth += 1
        elif c == close_ch:
            depth -= 1
            if depth == 0:
                return idx
    return -1


def split_top_level(text: str, sep: str = ",") -> list[str]:
    parts: list[str] = []
    cur: list[str] = []
    p = b = k = 0
    i = 0
    in_str = False
    while i < len(text):
        ch = text[i]
        if in_str:
            cur.append(ch)
            if ch == "\\" and i + 1 < len(text):
                cur.append(text[i + 1])
                i += 2
                continue
            if ch == '"':
                in_str = False
            i += 1
            continue
        if ch == '"':
            in_str = True
            cur.append(ch)
            i += 1
            continue
        if ch == "(":
            p += 1
        elif ch == ")" and p > 0:
            p -= 1
        elif ch == "[":
            b += 1
        elif ch == "]" and b > 0:
            b -= 1
        elif ch == "{":
            k += 1
        elif ch == "}" and k > 0:
            k -= 1
        elif ch == sep and p == 0 and b == 0 and k == 0:
            parts.append("".join(cur))
            cur = []
            i += 1
            continue
        cur.append(ch)
        i += 1
    parts.append("".join(cur))
    return parts


def decode_android_escapes(text: str) -> str:
    esc_map = {"n": "\n", "r": "\r", "t": "\t", "'": "'", '"': '"', "\\": "\\"}

    def _rep(m: re.Match[str]) -> str:
        hx, sim, oth = m.groups()
        if hx is not None:
            return chr(int(hx, 16))
        if sim is not None:
            return esc_map[sim]
        return oth

    return ESCAPE_RE.sub(_rep, html.unescape(text))


def load_android_strings(root: pathlib.Path) -> dict[str, str]:
    xml_path = root / "core/common/src/main/res/values/strings.xml"
    tree = ET.parse(xml_path)
    res: dict[str, str] = {}
    for elem in tree.getroot().findall("string"):
        name = elem.attrib.get("name")
        if name:
            raw_text = "".join(elem.itertext())
            res[name] = decode_android_escapes(raw_text)
    return res


def kotlin_enum_to_swift_case(name: str) -> str:
    """Convert Kotlin SCREAMING_SNAKE_CASE or PascalCase enum entry to Swift camelCase."""
    if not name:
        return name
    if "_" in name or name.isupper():
        parts = [p for p in name.split("_") if p]
        if not parts:
            return name.lower()
        return parts[0].lower() + "".join(p[0].upper() + p[1:].lower() for p in parts[1:])
    if len(name) > 1 and name[0].isupper() and name[1].isupper():
        i = 0
        while i < len(name) and name[i].isupper():
            i += 1
        if i < len(name):
            return name[: i - 1].lower() + name[i - 1 :]
        return name.lower()
    return name[0].lower() + name[1:]


def check_packaging(root: pathlib.Path) -> CheckResult:
    errors: list[str] = []
    ios_dir = root / "app/iosApp"
    pkg_file = ios_dir / "Packages/BallisticSpecIOS/Package.swift"
    if not pkg_file.is_file():
        return CheckResult("packaging", False, "Missing Package.swift", [f"Missing {pkg_file}"])

    raw = pkg_file.read_text(encoding="utf-8")
    _, no_comm = lex_swift(raw)

    target_names: list[str] = []
    test_names: list[str] = []
    for m in re.finditer(r"\.(target|testTarget|binaryTarget)\s*\(", no_comm):
        kind = m.group(1)
        open_idx = no_comm.find("(", m.start())
        close_idx = find_matching_delim(no_comm, open_idx, "(", ")")
        if close_idx < 0:
            errors.append(f"Package.swift: unbalanced delimiter for .{kind}")
            continue
        body = no_comm[open_idx + 1 : close_idx]
        nm = re.search(r'\bname\s*:\s*"([^"]+)"', body)
        if not nm:
            errors.append(f"Package.swift: missing name in .{kind}")
            continue
        tname = nm.group(1)
        if kind == "target":
            target_names.append(tname)
        elif kind == "testTarget":
            test_names.append(tname)

    pkg_root = pkg_file.parent
    for tname in target_names:
        tdir = pkg_root / "Sources" / tname
        if not tdir.is_dir() or not list(tdir.rglob("*.swift")):
            errors.append(f"Package.swift: target {tname} missing Swift sources in Sources/{tname}")
    for tname in test_names:
        tdir = pkg_root / "Tests" / tname
        if not tdir.is_dir() or not list(tdir.rglob("*.swift")):
            errors.append(f"Package.swift: testTarget {tname} missing Swift tests in Tests/{tname}")

    sources_dir = pkg_root / "Sources"
    if sources_dir.is_dir():
        actual_sources = {d.name for d in sources_dir.iterdir() if d.is_dir() and not d.name.startswith(".")}
        for orphan in sorted(actual_sources - set(target_names)):
            errors.append(f"Package.swift: orphan directory Sources/{orphan} not declared in Package.swift")
    tests_dir = pkg_root / "Tests"
    if tests_dir.is_dir():
        actual_tests = {d.name for d in tests_dir.iterdir() if d.is_dir() and not d.name.startswith(".")}
        for orphan in sorted(actual_tests - set(test_names)):
            errors.append(f"Package.swift: orphan directory Tests/{orphan} not declared in Package.swift")

    # project.yml & Info.plist & PrivacyInfo.xcprivacy & Assets.xcassets
    proj_yml = ios_dir / "project.yml"
    if not proj_yml.is_file():
        errors.append("Missing app/iosApp/project.yml")
    else:
        yml_text = proj_yml.read_text(encoding="utf-8")
        info_m = re.search(r"(?m)^\s*INFOPLIST_FILE:\s*(.+?)\s*$", yml_text)
        if not info_m:
            errors.append("project.yml: missing INFOPLIST_FILE")
        else:
            info_path = ios_dir / info_m.group(1).strip().strip('"').strip("'")
            if not info_path.is_file():
                errors.append(f"project.yml: missing INFOPLIST_FILE {info_path.name}")
            else:
                try:
                    with info_path.open("rb") as f:
                        plist = plistlib.load(f)
                    bg = plist.get("UIBackgroundModes", [])
                    if "audio" not in bg:
                        errors.append("Info.plist: UIBackgroundModes missing 'audio'")
                    url_schemes: list[str] = []
                    for item in plist.get("CFBundleURLTypes", []):
                        if isinstance(item, dict):
                            url_schemes.extend(item.get("CFBundleURLSchemes", []))
                    if "app" not in url_schemes:
                        errors.append("Info.plist: CFBundleURLTypes missing scheme 'app'")
                except Exception as exc:
                    errors.append(f"Info.plist: parse failure: {exc}")

        if "PrivacyInfo.xcprivacy" in yml_text:
            priv = ios_dir / "PrivacyInfo.xcprivacy"
            if not priv.is_file():
                errors.append("Missing app/iosApp/PrivacyInfo.xcprivacy")
            else:
                try:
                    with priv.open("rb") as f:
                        plistlib.load(f)
                except Exception as exc:
                    errors.append(f"PrivacyInfo.xcprivacy: parse failure: {exc}")

        if not (ios_dir / "Sources").is_dir() or not list((ios_dir / "Sources").rglob("*.swift")):
            errors.append("app/iosApp/Sources: expected Swift entry point files")

    assets_dir = ios_dir / "Assets.xcassets"
    if assets_dir.is_dir():
        for cjson in sorted(assets_dir.rglob("Contents.json")):
            try:
                data = json.loads(cjson.read_text(encoding="utf-8"))
                for img in data.get("images", []):
                    fname = img.get("filename")
                    if fname and not (cjson.parent / fname).is_file():
                        errors.append(f"{cjson.relative_to(root)}: missing asset file {fname}")
            except Exception as exc:
                errors.append(f"{cjson.relative_to(root)}: invalid JSON: {exc}")

    summary = f"{len(target_names)} targets, {len(test_names)} testTargets, packaging/plist/assets"
    return CheckResult("packaging", len(errors) == 0, summary, errors)


def parse_kotlin_ios_bridge_api(root: pathlib.Path) -> tuple[dict[str, set[str]], set[str]]:
    """Parse public members of classes/objects in app/shared/src/iosMain/kotlin/** plus top-level kt functions."""
    ios_kt_dir = root / "app/shared/src/iosMain/kotlin"
    type_members: dict[str, set[str]] = {}
    top_level_funcs: set[str] = set()

    for kt_file in sorted(ios_kt_dir.rglob("*.kt")):
        mask, no_comm = strip_kotlin_comments(kt_file.read_text(encoding="utf-8"))
        # Top-level helper funcs (file *Kt namespace)
        lines = mask.splitlines()
        raw_lines = no_comm.splitlines()

        depth = 0
        current_type: str | None = None
        type_depth = 0
        i = 0
        n = len(mask)

        # Simpler & exact token/line scanner using brace depth on mask
        cur_brace = 0
        # Walk lines while tracking top-level classes and their primary ctor params + depth-1 members
        idx = 0
        while idx < len(lines):
            line = lines[idx]
            stripped = line.strip()
            # Detect class/interface/object/enum at cur_brace == 0 or inside sealed class at cur_brace == 1
            cls_m = re.match(
                r"^(?:(?:public|sealed|data|value|open|abstract|enum)\s+)*(?:class|interface|object)\s+([A-Za-z_]\w*)\b",
                stripped,
            )
            if cur_brace == 0 and cls_m and not re.match(r"^(?:private|internal)\b", stripped):
                tname = cls_m.group(1)
                members = type_members.setdefault(tname, set())
                # Collect header up to first '{' or line end for primary constructor val/var
                # Use mask slice from current line offset to '{'
                line_start = sum(len(l) + 1 for l in lines[:idx])
                brace_pos = mask.find("{", line_start)
                header = mask[line_start : brace_pos if brace_pos >= 0 else line_start + len(line)]
                for pm in re.finditer(r"\b(?:val|var)\s+([A-Za-z_]\w*)\s*:", header):
                    members.add(pm.group(1))
                if "{" in header or (brace_pos >= 0 and "(" in header):
                    # If header spans multiple lines before '{', that's okay because brace_pos captured all lines to '{'
                    pass
                current_type = tname
                type_depth = cur_brace + 1

            # If at depth 1 inside a tracked class, collect depth-1 public fun / val / var
            if current_type is not None and cur_brace == type_depth:
                if not re.match(r"^(?:private|internal|protected)\b", stripped):
                    # Public function (non-extension: no dot before paren)
                    fn_m = re.match(
                        r"^(?:(?:public|override|suspend|inline|open|final)\s+)*fun\s+(?:<[^>]+>\s*)?([A-Za-z_]\w*)\s*\(",
                        stripped,
                    )
                    if fn_m:
                        type_members[current_type].add(fn_m.group(1))
                    # Property at paren depth 0
                    prop_m = re.match(
                        r"^(?:(?:public|override|const)\s+)*(?:val|var)\s+([A-Za-z_]\w*)\s*[:=]",
                        stripped,
                    )
                    if prop_m:
                        type_members[current_type].add(prop_m.group(1))

            # Track top-level functions (called via FileNameKt.<fn>)
            if cur_brace == 0 and not re.match(r"^(?:private|internal)\b", stripped):
                tfn_m = re.match(
                    r"^(?:(?:public|suspend|inline)\s+)*fun\s+(?:[A-Za-z_]\w*\.)?([A-Za-z_]\w*)\s*\(",
                    stripped,
                )
                if tfn_m:
                    top_level_funcs.add(tfn_m.group(1))

            # Update brace count on line
            cur_brace += line.count("{") - line.count("}")
            if cur_brace < 0:
                cur_brace = 0
            if current_type is not None and cur_brace < type_depth:
                current_type = None
            idx += 1

    return type_members, top_level_funcs


def check_kotlin_swift_bridge(root: pathlib.Path) -> CheckResult:
    type_members, top_funcs = parse_kotlin_ios_bridge_api(root)
    errors: list[str] = []

    # Collect member accesses on known Ios*Bridge / IosHostBootstrap / IosHostBridgeKt in SharedGraphContainer & tests
    all_bridge_members: set[str] = set(top_funcs)
    for tname, mems in type_members.items():
        if tname.startswith("Ios"):
            all_bridge_members.update(mems)

    checked_calls = 0
    swift_targets = [
        p
        for p in iter_swift_files(root)
        if "/Sources/BallisticSpecSharedBridge/" in p.as_posix()
        or "/Tests/BallisticSpecSharedBridgeTests/" in p.as_posix()
    ]
    bridge_access_re = re.compile(
        r"\b(?:container\.)?(?:settingsBridge|trajectoryBridge|favoritesBridge|matchBridge|"
        r"sniperBridge|targetBridge|shotTimerBridge|IosHostBootstrap\.shared|IosHostBridgeKt)\s*\.\s*([A-Za-z_]\w*)"
    )

    # Map field name on SharedGraphContainer -> Kotlin bridge type
    field_to_type = {
        "settingsBridge": "IosSettingsBridge",
        "trajectoryBridge": "IosTrajectoryBridge",
        "favoritesBridge": "IosFavoritesBridge",
        "matchBridge": "IosMatchBridge",
        "sniperBridge": "IosSniperBridge",
        "targetBridge": "IosTargetBridge",
        "shotTimerBridge": "IosShotTimerBridge",
        "IosHostBootstrap.shared": "IosHostBootstrap",
    }

    full_access_re = re.compile(
        r"\b(?:container\.)?(settingsBridge|trajectoryBridge|favoritesBridge|matchBridge|"
        r"sniperBridge|targetBridge|shotTimerBridge|IosHostBootstrap\.shared|IosHostBridgeKt)\s*\.\s*([A-Za-z_]\w*)"
    )

    for sf in swift_targets:
        mask, _ = lex_swift(sf.read_text(encoding="utf-8"))
        for lineno, line in enumerate(mask.splitlines(), 1):
            for m in full_access_re.finditer(line):
                recv, member = m.group(1), m.group(2)
                checked_calls += 1
                if recv == "IosHostBridgeKt":
                    if member not in top_funcs:
                        errors.append(f"{sf.relative_to(root)}:{lineno}: missing IosHostBridgeKt.{member}")
                else:
                    kt_type = field_to_type[recv]
                    allowed = type_members.get(kt_type, set())
                    if member not in allowed:
                        errors.append(f"{sf.relative_to(root)}:{lineno}: missing {kt_type}.{member}")

    if checked_calls == 0:
        errors.append("Zero Ios*Bridge references found across BallisticSpecSharedBridge")

    return CheckResult(
        "bridge_api",
        len(errors) == 0,
        f"{len(type_members)} Kotlin Ios* types, {checked_calls} Swift bridge calls verified",
        errors,
    )


def check_dependency_clients(root: pathlib.Path) -> CheckResult:
    clients_file = root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecClients/DependencyClients.swift"
    container_file = root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecSharedBridge/SharedGraphContainer.swift"
    errors: list[str] = []

    c_mask, _ = lex_swift(clients_file.read_text(encoding="utf-8"))
    s_mask, _ = lex_swift(container_file.read_text(encoding="utf-8"))

    # Parse @DependencyClient public struct <Name>
    client_props: dict[str, list[str]] = {}
    for m in re.finditer(r"@DependencyClient\s+public\s+struct\s+(\w+)\b[^{]*\{", c_mask):
        cname = m.group(1)
        brace_open = c_mask.find("{", m.start())
        brace_close = find_matching_delim(c_mask, brace_open, "{", "}")
        if brace_close < 0:
            errors.append(f"DependencyClients.swift: unbalanced struct {cname}")
            continue
        body = c_mask[brace_open + 1 : brace_close]
        # Scan depth-0 stored `public var <name>:`
        props: list[str] = []
        depth = 0
        paren_d = 0
        for line in body.splitlines():
            st = line.strip()
            if depth == 0 and paren_d == 0:
                vm = re.match(r"^public\s+var\s+(`?[A-Za-z_]\w*`?)\s*:", st)
                if vm:
                    props.append(vm.group(1).strip("`"))
            depth += line.count("{") - line.count("}")
            paren_d += line.count("(") - line.count(")")
        client_props[cname] = props

    # Find configureLive body
    live_m = re.search(r"mutating\s+func\s+configureLive\s*\([^)]*\)\s*\{", s_mask)
    if not live_m:
        return CheckResult("dependency_clients", False, "configureLive not found", ["Missing configureLive"])
    live_open = s_mask.find("{", live_m.start())
    live_close = find_matching_delim(s_mask, live_open, "{", "}")
    live_body = s_mask[live_open + 1 : live_close]

    verified_clients = 0
    for cname, expected_props in client_props.items():
        cm = re.search(rf"=\s*{re.escape(cname)}\s*\(", live_body)
        if not cm:
            errors.append(f"SharedGraphContainer.swift: configureLive missing {cname}(...)")
            continue
        p_open = live_body.find("(", cm.start())
        p_close = find_matching_delim(live_body, p_open, "(", ")")
        if p_close < 0:
            errors.append(f"SharedGraphContainer.swift: unbalanced {cname}(...)")
            continue
        args_str = live_body[p_open + 1 : p_close]
        labels: list[str] = []
        for item in split_top_level(args_str, ","):
            im = re.match(r"^\s*(`?[A-Za-z_]\w*`?)\s*:", item)
            if im:
                labels.append(im.group(1).strip("`"))
        verified_clients += 1
        if labels != expected_props:
            errors.append(
                f"{cname}: configureLive labels {labels} != declared stored properties {expected_props}"
            )

    if verified_clients == 0:
        errors.append("No @DependencyClient structs verified")

    return CheckResult(
        "dependency_clients",
        len(errors) == 0,
        f"{verified_clients}/{len(client_props)} DependencyClients parity",
        errors,
    )


def check_theme_tokens(root: pathlib.Path) -> CheckResult:
    theme_file = root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecDesignSystem/BallisticTheme.swift"
    t_mask, _ = lex_swift(theme_file.read_text(encoding="utf-8"))
    errors: list[str] = []

    tm = re.search(r"public\s+struct\s+BallisticThemeTokens\b[^{]*\{", t_mask)
    if not tm:
        return CheckResult("theme_tokens", False, "BallisticThemeTokens not found", ["Missing BallisticThemeTokens"])
    b_open = t_mask.find("{", tm.start())
    b_close = find_matching_delim(t_mask, b_open, "{", "}")
    tbody = t_mask[b_open + 1 : b_close]

    all_props: set[str] = set()
    rgb_props: set[str] = set()
    depth = 0
    for line in tbody.splitlines():
        if depth == 0:
            pm = re.match(r"^\s*public\s+(?:let|var)\s+(\w+)\s*:\s*([A-Za-z_]\w*\??)", line)
            if pm:
                pname, ptype = pm.group(1), pm.group(2)
                all_props.add(pname)
                if ptype == "BallisticRgbColor":
                    rgb_props.add(pname)
        depth += line.count("{") - line.count("}")

    theme_refs = 0
    for sf in iter_swift_files(root):
        if "/Tests/" in sf.as_posix():
            continue
        mask, _ = lex_swift(sf.read_text(encoding="utf-8"))
        for lineno, line in enumerate(mask.splitlines(), 1):
            for rm in re.finditer(r"(?<![.\w])theme\.([A-Za-z_]\w*)(?:\.([A-Za-z_]\w*))?", line):
                prop = rm.group(1)
                sub = rm.group(2)
                theme_refs += 1
                if prop not in all_props:
                    errors.append(f"{sf.relative_to(root)}:{lineno}: unknown BallisticThemeTokens property theme.{prop}")
                elif sub == "swiftUIColor" and prop not in rgb_props:
                    errors.append(f"{sf.relative_to(root)}:{lineno}: .swiftUIColor on non-RGB property theme.{prop}")
            if sf != theme_file:
                bm = BANNED_M3_COLOR_RE.search(line)
                if bm:
                    errors.append(f"{sf.relative_to(root)}:{lineno}: disallowed raw SwiftUI semantic color {bm.group(0)}; use theme tokens")

    if theme_refs == 0:
        errors.append("Zero theme.* usages verified")

    return CheckResult("theme_tokens", len(errors) == 0, f"{len(all_props)} token props, {theme_refs} theme refs", errors)


def check_localization_and_format(root: pathlib.Path, android_strings: dict[str, str]) -> CheckResult:
    errors: list[str] = []
    swift_files = iter_swift_files(root)

    extracted_keys: list[tuple[pathlib.Path, int, str]] = []
    format_calls_checked = 0

    call_start_re = re.compile(r"\bBallisticLocalization\.(resolve|resource|format)\s*\(")
    app_string_enum_re = re.compile(r"\benum\s+AppStringKey\s*:[^{]*\{")
    loc_key_decl_re = re.compile(r"\b(?:var\s+\w*[Ll]ocalizationKey\s*:\s*String\??|func\s+localizationKey\s*\([^)]*\)\s*->\s*String)\s*\{")
    named_or_assign_re = re.compile(
        r"\b(?:titleKey\s*:|\w+ErrorKey\s*=|errorLocalizationKey\s*=|statusMessageKey\s*=)"
    )

    for sf in swift_files:
        raw = sf.read_text(encoding="utf-8")
        _, no_comm = lex_swift(raw)

        def line_of(offset: int) -> int:
            return no_comm.count("\n", 0, offset) + 1

        # 1. AppStringKey enum cases
        for am in app_string_enum_re.finditer(no_comm):
            b_open = no_comm.find("{", am.start())
            b_close = find_matching_delim(no_comm, b_open, "{", "}")
            if b_close > b_open:
                ebody = no_comm[b_open + 1 : b_close]
                for cm in re.finditer(r'case\s+\w+\s*=\s*"([a-z0-9_]+)"', ebody):
                    extracted_keys.append((sf, line_of(am.start() + cm.start()), cm.group(1)))

        # 2. *localizationKey: String? / func localizationKey bodies
        for lm in loc_key_decl_re.finditer(no_comm):
            b_open = no_comm.find("{", lm.start())
            b_close = find_matching_delim(no_comm, b_open, "{", "}")
            if b_close > b_open:
                lbody = no_comm[b_open + 1 : b_close]
                for sm in re.finditer(r'(?:return|case\s+[^:]+:)\s*(?:return\s+)?"([a-z0-9_]+)"', lbody):
                    extracted_keys.append((sf, line_of(b_open + 1 + sm.start()), sm.group(1)))

        # 3. Direct BallisticLocalization.(resolve|resource|format)(...) calls (also catches calls inside "\(...)")
        for cm in call_start_re.finditer(no_comm):
            method = cm.group(1)
            p_open = no_comm.find("(", cm.start())
            p_close = find_matching_delim(no_comm, p_open, "(", ")")
            if p_close < 0:
                continue
            call_args_str = no_comm[p_open + 1 : p_close]
            parts = split_top_level(call_args_str, ",")
            if not parts:
                continue
            first_arg = parts[0].strip()
            call_ln = line_of(cm.start())
            if method == "resource":
                # Only match forKey: "...", skip positional AppStringKey (.caseName)
                km = re.search(r'^forKey\s*:\s*(.+)$', first_arg, re.DOTALL)
            else:
                km = re.search(r'^key\s*:\s*(.+)$', first_arg, re.DOTALL)
            if not km:
                continue
            rhs = km.group(1).strip()
            lits: list[str] = []
            exact_lit = re.fullmatch(r'"([a-z0-9_]+)"', rhs)
            if exact_lit:
                lits = [exact_lit.group(1)]
            elif "?" in rhs and ":" in rhs:
                # Extract ternary branch string literals (top-level RHS)
                lits = re.findall(r'(?<=[?:])\s*"([a-z0-9_]+)"', rhs)
            for k in lits:
                extracted_keys.append((sf, call_ln, k))

            # Format argument count & %s NSString check (skip dynamic/ternary keys cleanly for count if ambiguous)
            if method == "format" and exact_lit:
                fkey = exact_lit.group(1)
                if fkey in android_strings:
                    tmpl = android_strings[fkey]
                    idx = 0
                    slot_kinds: dict[int, str] = {}
                    for fm in FORMAT_RE.finditer(tmpl):
                        pos_s, _, _, _, kind = fm.groups()
                        if kind == "%":
                            continue
                        if pos_s is not None:
                            arg_i = int(pos_s)
                        else:
                            idx += 1
                            arg_i = idx
                        slot_kinds[arg_i] = kind
                    max_slot = max(slot_kinds.keys()) if slot_kinds else 0
                    args_part = next((p.strip() for p in parts if re.match(r"^\s*arguments\s*:", p)), None)
                    if args_part is None:
                        errors.append(f"{sf.relative_to(root)}:{call_ln}: format(key: \"{fkey}\") missing arguments:")
                    else:
                        br_open = args_part.find("[")
                        br_close = find_matching_delim(args_part, br_open, "[", "]") if br_open >= 0 else -1
                        if br_open < 0 or br_close < 0:
                            errors.append(f"{sf.relative_to(root)}:{call_ln}: malformed arguments: [...] in format(\"{fkey}\")")
                        else:
                            inner = args_part[br_open + 1 : br_close]
                            raw_items = [it.strip() for it in split_top_level(inner, ",")]
                            if raw_items and raw_items[-1] == "":
                                raw_items.pop()
                            format_calls_checked += 1
                            if len(raw_items) != max_slot:
                                errors.append(
                                    f"{sf.relative_to(root)}:{call_ln}: format(\"{fkey}\") expects {max_slot} args, got {len(raw_items)}"
                                )
                            else:
                                for s_idx, skind in sorted(slot_kinds.items()):
                                    if skind == "s":
                                        arg_expr = raw_items[s_idx - 1]
                                        if not re.search(r"\bas\s+NSString\b|\bNSString\s*\(|\bas\s+CFString\b", arg_expr):
                                            errors.append(
                                                f"{sf.relative_to(root)}:{call_ln}: format(\"{fkey}\") arg #{s_idx} (%s) missing 'as NSString'"
                                            )

        # 4. titleKey: / *ErrorKey = / errorLocalizationKey = / statusMessageKey = (multiline ternary support)
        lines = no_comm.splitlines()
        i = 0
        while i < len(lines):
            line = lines[i]
            m = named_or_assign_re.search(line)
            if m:
                stmt = line[m.end() :]
                j = i + 1
                while j < len(lines) and re.match(r"^\s*[?:]\s*", lines[j]):
                    stmt += " " + lines[j].strip()
                    j += 1
                # Strip ternary condition/fn calls and extract top-level string literals or ternary branches
                # Ignore arguments inside helper function calls like foo("...") unless direct literal/ternary branch
                # Simple top-level paren stripping keeps string literals outside inner (...) calls
                top_chars: list[str] = []
                pd = 0
                in_q = False
                k_idx = 0
                while k_idx < len(stmt):
                    c = stmt[k_idx]
                    if in_q:
                        if pd == 0:
                            top_chars.append(c)
                        if c == "\\" and k_idx + 1 < len(stmt):
                            if pd == 0:
                                top_chars.append(stmt[k_idx + 1])
                            k_idx += 2
                            continue
                        if c == '"':
                            in_q = False
                        k_idx += 1
                        continue
                    if c == '"':
                        in_q = True
                        if pd == 0:
                            top_chars.append(c)
                    elif c == "(":
                        pd += 1
                    elif c == ")" and pd > 0:
                        pd -= 1
                    elif pd == 0:
                        top_chars.append(c)
                    k_idx += 1
                top_rhs = "".join(top_chars)
                # For titleKey: "...", stop at `,` or `)`
                if m.group(0).rstrip().endswith(":"):
                    top_rhs = top_rhs.split(",", 1)[0]
                for lit in re.findall(r'"([a-z][a-z0-9_]*)"', top_rhs):
                    extracted_keys.append((sf, i + 1, lit))
                i = j
                continue
            i += 1

    if not extracted_keys:
        errors.append("Zero Swift localization keys extracted")

    for sf, ln, key in extracted_keys:
        if key not in android_strings:
            errors.append(f"{sf.relative_to(root)}:{ln}: missing localization key \"{key}\" in values/strings.xml")

    return CheckResult(
        "localization",
        len(errors) == 0,
        f"{len(extracted_keys)} Swift localization keys verified, {format_calls_checked} format() calls verified",
        errors,
    )


def check_deeplinks(root: pathlib.Path) -> CheckResult:
    kt_nav = root / "app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt"
    sw_dl = root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecClients/DeepLinkParser.swift"
    errors: list[str] = []

    _, kt_no_comm = strip_kotlin_comments(kt_nav.read_text(encoding="utf-8"))
    _, sw_no_comm = lex_swift(sw_dl.read_text(encoding="utf-8"))

    uri_re = re.compile(r'"(app://[^"]*)"')
    kt_uris = set(uri_re.findall(kt_no_comm))
    sw_uris = set(uri_re.findall(sw_no_comm))

    if not kt_uris:
        errors.append("AppScreenNavigation.kt: extracted 0 app:// URIs (broken parser guard)")
    if not sw_uris:
        errors.append("DeepLinkParser.swift: extracted 0 app:// URIs (broken parser guard)")
    if kt_uris != sw_uris:
        missing_in_swift = sorted(kt_uris - sw_uris)
        extra_in_swift = sorted(sw_uris - kt_uris)
        if missing_in_swift:
            errors.append(f"DeepLinkParser.swift missing Android URIs: {missing_in_swift}")
        if extra_in_swift:
            errors.append(f"DeepLinkParser.swift has extra URIs not in Android: {extra_in_swift}")

    return CheckResult("deeplinks", len(errors) == 0, f"{len(sw_uris)}/{len(kt_uris)} deep-link URIs match", errors)


def parse_kotlin_enums_and_props(root: pathlib.Path) -> tuple[dict[str, set[str]], dict[tuple[str, str], str]]:
    """Parse all commonMain/iosMain Kotlin enum classes -> Swift case sets & (ClassName, propName) -> EnumType."""
    kt_enums: dict[str, set[str]] = {}
    kt_class_props: dict[tuple[str, str], str] = {}

    kt_files: list[pathlib.Path] = []
    for top in ("core", "feature", "app/shared"):
        base = root / top
        if not base.is_dir():
            continue
        for kt in base.rglob("*.kt"):
            posix = kt.as_posix()
            if "/build/" in posix:
                continue
            if "/src/commonMain/" in posix or "/src/iosMain/" in posix:
                kt_files.append(kt)

    for kt_file in sorted(kt_files):
        mask, no_comm = strip_kotlin_comments(kt_file.read_text(encoding="utf-8"))

        # 1. Enum classes
        for em in re.finditer(r"\benum\s+class\s+([A-Za-z_]\w*)\b", mask):
            ename = em.group(1)
            # Scan forward to '{' ignoring ctor params (...)
            pos = em.end()
            p_d = 0
            while pos < len(mask):
                c = mask[pos]
                if c == "(":
                    p_d += 1
                elif c == ")" and p_d > 0:
                    p_d -= 1
                elif c == "{" and p_d == 0:
                    break
                pos += 1
            if pos >= len(mask) or mask[pos] != "{":
                continue
            b_close = find_matching_delim(mask, pos, "{", "}")
            if b_close < 0:
                continue
            ebody = no_comm[pos + 1 : b_close]
            # Stop at depth-0 ';'
            p = b = k = 0
            semi_pos = len(ebody)
            in_q = False
            idx = 0
            while idx < len(ebody):
                ch = ebody[idx]
                if in_q:
                    if ch == "\\" and idx + 1 < len(ebody):
                        idx += 2
                        continue
                    if ch == '"':
                        in_q = False
                    idx += 1
                    continue
                if ch == '"':
                    in_q = True
                elif ch == "(":
                    p += 1
                elif ch == ")" and p > 0:
                    p -= 1
                elif ch == "[":
                    b += 1
                elif ch == "]" and b > 0:
                    b -= 1
                elif ch == "{":
                    k += 1
                elif ch == "}" and k > 0:
                    k -= 1
                elif ch == ";" and p == 0 and b == 0 and k == 0:
                    semi_pos = idx
                    break
                idx += 1
            entries_raw = ebody[:semi_pos]
            cases: set[str] = set()
            for raw_entry in split_top_level(entries_raw, ","):
                seg = raw_entry.strip()
                if not seg:
                    continue
                # Strip leading @Annotation(...) or @Annotation
                while seg.startswith("@"):
                    at_end = 1
                    while at_end < len(seg) and (seg[at_end].isalnum() or seg[at_end] in "_."):
                        at_end += 1
                    if at_end < len(seg) and seg[at_end] == "(":
                        cl = find_matching_delim(seg, at_end, "(", ")")
                        at_end = (cl + 1) if cl >= 0 else len(seg)
                    seg = seg[at_end:].strip()
                ident_m = re.match(r"^([A-Za-z_]\w*)", seg)
                if ident_m:
                    cases.add(kotlin_enum_to_swift_case(ident_m.group(1)))
            if cases:
                kt_enums[ename] = cases

        # 2. Primary constructor / class property -> Type mapping for (ClassName, prop) disambiguation
        for cm in re.finditer(r"\b(?:data\s+|sealed\s+|open\s+)?class\s+([A-Za-z_]\w*)\b", mask):
            cname = cm.group(1)
            pos = cm.end()
            while pos < len(mask) and mask[pos].isspace():
                pos += 1
            if pos < len(mask) and mask[pos] == "(":
                p_close = find_matching_delim(mask, pos, "(", ")")
                if p_close > pos:
                    ctor = no_comm[pos + 1 : p_close]
                    for pm in re.finditer(r"\b(?:val|var)\s+([A-Za-z_]\w*)\s*:\s*([A-Za-z_]\w*)", ctor):
                        kt_class_props[(cname, pm.group(1))] = pm.group(2)

    return kt_enums, kt_class_props


def check_enum_switch_parity(root: pathlib.Path) -> CheckResult:
    kt_enums, kt_class_props = parse_kotlin_enums_and_props(root)
    container_file = root / "app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecSharedBridge/SharedGraphContainer.swift"
    errors: list[str] = []

    s_mask, _ = lex_swift(container_file.read_text(encoding="utf-8"))
    matched_switches = 0

    func_re = re.compile(r"\bfunc\s+(\w+)\s*(?:<[^>]*>)?\s*\(")
    for fm in func_re.finditer(s_mask):
        fname = fm.group(1)
        p_open = s_mask.find("(", fm.start())
        p_close = find_matching_delim(s_mask, p_open, "(", ")")
        if p_close < 0:
            continue
        params_str = s_mask[p_open + 1 : p_close]
        param_types: dict[str, str] = {}
        for item in split_top_level(params_str, ","):
            # e.g. "_ raw: AppThemeMode" or "stringing: IosStringingDiagnosis"
            pm = re.match(r"^\s*(?:(\w+)\s+)?(\w+)\s*:\s*([A-Za-z_]\w*)", item)
            if pm:
                local_name = pm.group(2)
                tname = pm.group(3)
                param_types[local_name] = tname

        # Locate function body '{'
        b_open = s_mask.find("{", p_close)
        if b_open < 0:
            continue
        # Ensure we didn't jump past another decl before '{' (signature return type only)
        between = s_mask[p_close + 1 : b_open]
        if ";" in between or "\nfunc " in between:
            continue
        b_close = find_matching_delim(s_mask, b_open, "{", "}")
        if b_close < 0:
            continue
        fbody = s_mask[b_open + 1 : b_close]

        for sm in re.finditer(r"\bswitch\s+([^\{]+)\{", fbody):
            subj = sm.group(1).strip()
            if subj.startswith("onEnum("):
                continue
            target_enum: str | None = None
            if subj in param_types and param_types[subj] in kt_enums:
                target_enum = param_types[subj]
            elif "." in subj:
                parts = [p.strip() for p in subj.split(".", 1)]
                if len(parts) == 2 and parts[0] in param_types:
                    kt_cls = param_types[parts[0]]
                    resolved_type = kt_class_props.get((kt_cls, parts[1]))
                    if resolved_type and resolved_type in kt_enums:
                        target_enum = resolved_type
            if not target_enum:
                continue

            sw_open = sm.end() - 1
            sw_close = find_matching_delim(fbody, sw_open, "{", "}")
            if sw_close < 0:
                continue
            sw_body = fbody[sw_open + 1 : sw_close]

            # Parse top-level case clauses inside sw_body (brace depth 0, paren depth 0)
            matched_switches += 1
            swift_cases: set[str] = set()
            has_default = False
            i = 0
            bd = pd = 0
            while i < len(sw_body):
                c = sw_body[i]
                if bd == 0 and pd == 0:
                    if sw_body[i:].startswith("@unknown default"):
                        has_default = True
                    elif re.match(r"\bdefault\s*:", sw_body[i:]):
                        has_default = True
                    elif re.match(r"\bcase\b", sw_body[i:]):
                        # Advance past 'case' to first depth-0 ':'
                        k = i + 4
                        cpd = cbd = 0
                        colon_pos = -1
                        while k < len(sw_body):
                            cc = sw_body[k]
                            if cc == "(":
                                cpd += 1
                            elif cc == ")" and cpd > 0:
                                cpd -= 1
                            elif cc == "{":
                                cbd += 1
                            elif cc == "}" and cbd > 0:
                                cbd -= 1
                            elif cc == ":" and cpd == 0 and cbd == 0:
                                colon_pos = k
                                break
                            k += 1
                        if colon_pos > i:
                            clause = sw_body[i + 4 : colon_pos]
                            for pat in split_top_level(clause, ","):
                                ptxt = pat.strip()
                                if ptxt == "nil":
                                    continue
                                cm = re.match(r"^(?:let\s+)?\.(`?[A-Za-z_]\w*`?)\b", ptxt)
                                if cm:
                                    swift_cases.add(cm.group(1).strip("`"))
                            i = colon_pos + 1
                            continue
                if c == "{":
                    bd += 1
                elif c == "}" and bd > 0:
                    bd -= 1
                elif c == "(":
                    pd += 1
                elif c == ")" and pd > 0:
                    pd -= 1
                i += 1

            expected = kt_enums[target_enum]
            if not has_default and swift_cases != expected:
                missing = sorted(expected - swift_cases)
                extra = sorted(swift_cases - expected)
                ln = s_mask.count("\n", 0, b_open + 1 + sm.start()) + 1
                errors.append(
                    f"SharedGraphContainer.swift:{ln} ({fname} switch {target_enum}): missing={missing} extra={extra}"
                )

    if matched_switches < 20:
        errors.append(f"Expected >= 20 Kotlin enum switches in SharedGraphContainer.swift, found {matched_switches}")

    return CheckResult(
        "enum_switches",
        len(errors) == 0,
        f"{matched_switches} Swift switches <-> {len(kt_enums)} Kotlin enums verified",
        errors,
    )


def _extract_package_swift_sections(raw: str, no_comm: str) -> list[dict]:
    sections: list[dict] = []
    counts: dict[str, int] = {}
    for m in re.finditer(r"\.(library|target|testTarget|binaryTarget)\s*\(", no_comm):
        kind = m.group(1)
        p_open = no_comm.find("(", m.start())
        p_close = find_matching_delim(no_comm, p_open, "(", ")")
        if p_close < 0:
            continue
        body = no_comm[p_open + 1 : p_close]
        nm = re.search(r'\bname\s*:\s*"([^"]+)"', body)
        label = f"{kind} {nm.group(1)}" if nm else kind
        counts[label] = counts.get(label, 0) + 1
        selector = label if counts[label] == 1 else f"{label}#{counts[label]}"
        start_line = raw.count("\n", 0, m.start()) + 1
        end_line = raw.count("\n", 0, p_close) + 1
        sections.append(
            {
                "kind": kind,
                "name": nm.group(1) if nm else kind,
                "selector": selector,
                "start_line": start_line,
                "end_line": end_line,
            }
        )
    return sections


def extract_swift_sections(swift_path: pathlib.Path) -> list[dict]:
    """Return structured outline/section entries with exact line bounds and #N disambiguation."""
    raw = swift_path.read_text(encoding="utf-8")
    mask, no_comm = lex_swift(raw)
    if swift_path.name == "Package.swift":
        return _extract_package_swift_sections(raw, no_comm)

    raw_lines = raw.splitlines()
    mask_lines = mask.splitlines()
    sections: list[dict] = []
    decl_counts: dict[str, int] = {}

    decl_re = re.compile(
        r"^\s*(?:(?:public|internal|private|fileprivate|open|final|static|class|mutating|override|nonisolated|@MainActor)\s+)*"
        r"(enum|struct|class|protocol|extension|func|var|let)\s+"
        r"(`?[A-Za-z_][\w.]*`?)"
    )

    brace_depth = 0
    in_action_switch = False
    action_switch_body_depth = -1
    i = 0

    def find_attr_start(line_idx: int) -> int:
        k = line_idx - 1
        while k >= 0:
            st = raw_lines[k].strip()
            if st.startswith("@"):
                k -= 1
                continue
            break
        return k + 1

    # Track character offsets per line for find_matching_delim
    line_offsets: list[int] = []
    off = 0
    for ln in raw_lines:
        line_offsets.append(off)
        off += len(ln) + 1

    while i < len(mask_lines):
        mline = mask_lines[i]
        stripped = mline.strip()

        # Track `switch action {` inside @Reducer body
        if not in_action_switch and re.match(r"^\s*switch\s+action\s*\{", mline):
            in_action_switch = True
            action_switch_body_depth = brace_depth + 1
        elif in_action_switch and brace_depth == action_switch_body_depth:
            cm = re.match(r"^\s*(?:case\s+(?:let\s+)?(\.`?[A-Za-z_]\w*`?(?:\s*,\s*\.`?[A-Za-z_]\w*`?)*)|(default)\s*:)", stripped)
            if cm:
                arm_name = f"case {cm.group(1)}" if cm.group(1) else "default"
                # Ends just before next sibling case/default or enclosing '}'
                end_i = i
                bd = brace_depth
                j = i + 1
                while j < len(mask_lines):
                    mj = mask_lines[j]
                    if bd == action_switch_body_depth and (
                        re.match(r"^\s*(?:case\s+(?:let\s+)?\.|default\s*:)", mj) or mj.lstrip().startswith("}")
                    ):
                        end_i = j - 1
                        break
                    bd += mj.count("{") - mj.count("}")
                    if bd < action_switch_body_depth:
                        end_i = j - 1
                        break
                    end_i = j
                    j += 1
                decl_counts[arm_name] = decl_counts.get(arm_name, 0) + 1
                sel = arm_name if decl_counts[arm_name] == 1 else f"{arm_name}#{decl_counts[arm_name]}"
                sections.append(
                    {
                        "kind": "case",
                        "name": arm_name,
                        "selector": sel,
                        "start_line": i + 1,
                        "end_line": max(i + 1, end_i + 1),
                    }
                )

        # Match Swift declarations at brace depth 0 or 1
        if brace_depth <= 1:
            dm = decl_re.match(mline)
            if dm:
                dkind, dname_raw = dm.group(1), dm.group(2)
                dname = dname_raw.replace("`", "")
                start_idx = find_attr_start(i)
                # Find matching '{' or '(' for `= Self(...)` clients
                search_start = line_offsets[i]
                brace_pos = mask.find("{", search_start)
                # Scan line or multiline header to see if there's an opening `{` for this decl before next decl
                header_end_limit = min(len(mask), search_start + 600)
                if dkind in ("let", "var") and "=" in mline and (brace_pos < 0 or brace_pos > line_offsets[i] + len(mline) + 120):
                    # Handle `public static let previewValue = Self(...)` or single-line let
                    paren_pos = mask.find("(", search_start)
                    if paren_pos >= 0 and paren_pos < line_offsets[i] + len(mline):
                        p_end = find_matching_delim(mask, paren_pos, "(", ")")
                        end_ln = (raw.count("\n", 0, p_end) + 1) if p_end >= 0 else (i + 1)
                    else:
                        end_ln = i + 1
                elif brace_pos >= 0 and (dkind in ("enum", "struct", "class", "protocol", "extension", "func") or brace_pos <= line_offsets[i] + len(mline) + 200):
                    # Verify no newline-started sibling decl precedes brace_pos on `var` without `{`
                    b_end = find_matching_delim(mask, brace_pos, "{", "}")
                    end_ln = (raw.count("\n", 0, b_end) + 1) if b_end >= 0 else (i + 1)
                else:
                    end_ln = i + 1

                base_key = f"{dkind} {dname}"
                decl_counts[base_key] = decl_counts.get(base_key, 0) + 1
                sel = base_key if decl_counts[base_key] == 1 else f"{base_key}#{decl_counts[base_key]}"
                sections.append(
                    {
                        "kind": dkind,
                        "name": dname,
                        "selector": sel,
                        "start_line": start_idx + 1,
                        "end_line": end_ln,
                    }
                )

        brace_depth += mline.count("{") - mline.count("}")
        if brace_depth < 0:
            brace_depth = 0
        if in_action_switch and brace_depth < action_switch_body_depth:
            in_action_switch = False
            action_switch_body_depth = -1
        i += 1

    return sections


def resolve_section(sections: list[dict], selector: str) -> dict | None:
    for sec in sections:
        if sec["selector"] == selector:
            return sec
    # Allow short name lookup if unambiguous
    matches = [s for s in sections if s["name"] == selector or s["selector"].split("#", 1)[0] == selector]
    if len(matches) == 1:
        return matches[0]
    return None


def run_all_checks(root: pathlib.Path) -> list[CheckResult]:
    android_strings = load_android_strings(root)
    return [
        check_packaging(root),
        check_kotlin_swift_bridge(root),
        check_dependency_clients(root),
        check_theme_tokens(root),
        check_localization_and_format(root, android_strings),
        check_deeplinks(root),
        check_enum_switch_parity(root),
    ]


def main(argv: list[str] | None = None) -> int:
    _configure_stdio()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--repo-root",
        default=str(pathlib.Path(__file__).resolve().parents[2]),
        help="Repository root directory",
    )
    parser.add_argument("--outline", default="", help="Swift file path to print structured outline")
    parser.add_argument("--section", nargs=2, metavar=("FILE", "SELECTOR"), help="Extract exact Swift section")
    parser.add_argument("--json", action="store_true", help="Emit machine-readable JSON")
    args = parser.parse_args(argv)
    root = pathlib.Path(args.repo_root).resolve()

    if args.outline:
        target = pathlib.Path(args.outline)
        if not target.is_absolute():
            target = (root / target).resolve()
        if not target.is_file():
            print(f"FAIL: Swift file not found: {target}", file=sys.stderr)
            return 1
        secs = extract_swift_sections(target)
        if args.json:
            print(json.dumps(secs, indent=2, ensure_ascii=False))
        else:
            for s in secs:
                print(f"{s['start_line']:4d}-{s['end_line']:<4d}  {s['selector']}")
        return 0

    if args.section:
        target = pathlib.Path(args.section[0])
        if not target.is_absolute():
            target = (root / target).resolve()
        if not target.is_file():
            print(f"FAIL: Swift file not found: {target}", file=sys.stderr)
            return 1
        secs = extract_swift_sections(target)
        found = resolve_section(secs, args.section[1])
        if not found:
            print(f"FAIL: Section '{args.section[1]}' not found or ambiguous in {target}", file=sys.stderr)
            return 1
        lines = target.read_text(encoding="utf-8").splitlines()
        slice_lines = lines[found["start_line"] - 1 : found["end_line"]]
        if args.json:
            print(json.dumps({"section": found, "lines": slice_lines}, indent=2, ensure_ascii=False))
        else:
            print(f"# {target.name}:{found['start_line']}-{found['end_line']} ({found['selector']})")
            for idx, ln in enumerate(slice_lines, start=found["start_line"]):
                print(f"{idx:4d}: {ln}")
        return 0

    results = run_all_checks(root)
    passed = all(r.passed for r in results)
    if args.json:
        payload = {
            "passed": passed,
            "checks": [
                {"name": r.name, "passed": r.passed, "summary": r.summary, "errors": r.errors}
                for r in results
            ],
        }
        print(json.dumps(payload, indent=2, ensure_ascii=False))
    else:
        for r in results:
            tag = "PASS" if r.passed else "FAIL"
            print(f"{tag} [{r.name}]: {r.summary}")
            for err in r.errors[:25]:
                print(f"  - {err}")
        if passed:
            print("PASS: all iOS static checks passed.")
        else:
            print("FAIL: one or more iOS static checks failed.")
    return 0 if passed else 1


if __name__ == "__main__":
    raise SystemExit(main())
