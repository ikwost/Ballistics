#!/usr/bin/env python3
"""Keep source navigation symbolic in Gemini CLI and native Antigravity."""

import argparse
from contextlib import contextmanager
import json
import os
from pathlib import Path
import sys
import tempfile
import time


STATE_FILE = Path(os.environ.get(
    "SERENA_ANTIGRAVITY_STATE_FILE",
    str(Path(tempfile.gettempdir()) / "serena_antigravity_read_count.json"),
))
CODE_EXTS = (".kt", ".java", ".cpp", ".c", ".h", ".hpp")
RAW_READ_TOOLS = {
    "read_file", "grep_search", "search_file_content", "view_file", "read", "grep",
}
SEARCH_TOOLS = {"grep_search", "search_file_content", "grep"}
PATH_KEYS = {
    "filepath", "path", "dirpath", "absolutepath", "searchpath", "searchdirectory", "targetfile", "directory",
}
REASON = (
    "SERENA SYMBOLIC PROTOCOL: 3 consecutive raw file/grep reads detected on source code. "
    "Use `jet_brains_get_symbols_overview`, `jet_brains_find_symbol(include_body=False)`, "
    "or `jet_brains_find_referencing_symbols` instead to save tokens."
)


def is_symbolic(tool_name, tool_input, native):
    if "serena" in tool_name or "jet_brains" in tool_name:
        return True
    if native and tool_name in {"mcp_tool", "call_mcp_tool"}:
        # agy names the step mcp_tool or call_mcp_tool; server/tool identity lives in its args.
        pending = [tool_input]
        while pending:
            for key, value in pending.pop().items():
                if isinstance(value, dict):
                    pending.append(value)
                elif key.replace("_", "").lower() in {"server", "servername", "tool", "toolname"}:
                    identity = str(value).strip().strip('"').lower()
                    if "serena" in identity or "jet_brains" in identity:
                        return True
    return False


def is_source_read(tool_name, tool_input, path):
    if tool_name not in RAW_READ_TOOLS:
        return False
    norm_path = path.replace("\\", "/").lower()
    if norm_path.endswith(CODE_EXTS):
        return True
    if tool_name in SEARCH_TOOLS:
        filters = next((value for key, value in tool_input.items()
                        if key.replace("_", "").lower() in {
                            "includes", "include", "includepattern", "glob", "globpattern",
                        } and value), None)
        if isinstance(filters, str):
            filters = [filters]
        if isinstance(filters, list) and filters:
            # Explicit non-source file filters preserve the config carve-out.
            suffixes = [Path(str(pattern).replace("\\", "/").lower()).suffix for pattern in filters]
            return not all(suffix and suffix not in CODE_EXTS and "*" not in suffix
                           and "{" not in suffix for suffix in suffixes)
        return not norm_path or not Path(norm_path).suffix
    return not norm_path


@contextmanager
def state_lock():
    """Serialize the read/update/write transaction across hook processes."""
    STATE_FILE.parent.mkdir(parents=True, exist_ok=True)
    lock = STATE_FILE.with_name(STATE_FILE.name + ".lock")
    deadline = time.monotonic() + 1
    while True:
        try:
            descriptor = os.open(lock, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
            break
        except FileExistsError:
            try:
                if time.time() - lock.stat().st_mtime > 15:
                    lock.unlink(missing_ok=True)
                    continue
            except FileNotFoundError:
                continue
            if time.monotonic() >= deadline:
                raise TimeoutError("state lock timed out")
            time.sleep(0.01)
    try:
        yield
    finally:
        os.close(descriptor)
        lock.unlink(missing_ok=True)


def update_count(session_id, reset=False):
    with state_lock():
        try:
            data = json.loads(STATE_FILE.read_text(encoding="utf-8"))
        except FileNotFoundError:
            data = {}
        if not isinstance(data, dict):
            raise ValueError("state must be a JSON object")
        previous = data.get(session_id, 0)
        if not isinstance(previous, int) or not 0 <= previous < 3:
            raise ValueError("invalid session counter")
        count = 0 if reset else previous + 1
        blocked = count >= 3
        data[session_id] = 0 if blocked else count
        stage = None
        try:
            with tempfile.NamedTemporaryFile(
                mode="w", encoding="utf-8", dir=STATE_FILE.parent,
                prefix=STATE_FILE.name + ".", delete=False,
            ) as stream:
                stage = Path(stream.name)
                json.dump(data, stream)
            os.replace(stage, STATE_FILE)
        finally:
            if stage is not None:
                stage.unlink(missing_ok=True)
        return blocked


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--client", choices=("gemini", "antigravity"))
    options = parser.parse_args()
    try:
        payload = json.load(sys.stdin)
    except (ValueError, UnicodeError):
        print("{}")
        return
    if not isinstance(payload, dict):
        print("{}")
        return
    native = options.client == "antigravity" or (
        options.client is None and ("conversationId" in payload or "toolCall" in payload)
    )
    call = payload.get("toolCall") if native else payload
    call = call if isinstance(call, dict) else {}
    tool_name = str(call.get("name" if native else "tool_name", "")).lower()
    tool_input = call.get("args" if native else "tool_input") or {}
    tool_input = tool_input if isinstance(tool_input, dict) else {}
    session_id = str(payload.get("conversationId" if native else "session_id")
                     or os.environ.get("GEMINI_SESSION_ID") or "default")
    reset = is_symbolic(tool_name, tool_input, native) and not payload.get("error")
    path = next((str(value).strip().strip('"') for key, value in tool_input.items()
                 if key.replace("_", "").lower() in PATH_KEYS and value), "")
    source_read = is_source_read(tool_name, tool_input, path)
    output = {}
    if reset or source_read:
        try:
            if update_count(session_id, reset=reset):
                output = {"decision": "deny" if native else "block", "reason": REASON}
            elif native and source_read:
                output = {"decision": "allow"}
        except (OSError, ValueError, TimeoutError) as error:
            # Preserve the client's normal permissions; expose a broken guard in diagnostics.
            print("Serena symbolic guard could not update state: " + str(error), file=sys.stderr)
    elif native and tool_name in RAW_READ_TOOLS:
        output = {"decision": "allow"}
    print(json.dumps(output))


if __name__ == "__main__":
    main()
