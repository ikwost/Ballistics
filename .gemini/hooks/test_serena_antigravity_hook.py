"""Behavioral checks for the actual guard command and its persistent state."""

from concurrent.futures import ThreadPoolExecutor
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import unittest


SCRIPT = Path(__file__).with_name("serena_antigravity_hook.py")
REPO_ROOT = SCRIPT.resolve().parents[2]
GEMINI_SETTINGS = REPO_ROOT / ".gemini" / "settings.json"
AGENTS_HOOKS = REPO_ROOT / ".agents" / "hooks.json"


class AntigravityGuardTest(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory(prefix="serena-guard-test-")
        self.addCleanup(self.temporary.cleanup)
        self.state = Path(self.temporary.name) / "state.json"

    def invoke(
        self,
        path="MainViewModel.kt",
        *,
        client="gemini",
        session="first",
        tool="read_file",
        args=None,
        error=None,
    ):
        if client == "antigravity":
            default_args = {"Path": path} if tool == "read_file" else {"AbsolutePath": path}
            payload = {
                "conversationId": session,
                "toolCall": {
                    "name": tool,
                    "args": args if args is not None else default_args,
                },
            }
            if error is not None:
                payload["error"] = error
        else:
            payload = {
                "session_id": session,
                "tool_name": tool,
                "tool_input": args if args is not None else {"file_path": path},
            }
            if error is not None:
                payload["error"] = error
        result = subprocess.run(
            [sys.executable, str(SCRIPT), "--client=" + client],
            input=json.dumps(payload),
            text=True,
            encoding="utf-8",
            capture_output=True,
            env=dict(os.environ, SERENA_ANTIGRAVITY_STATE_FILE=str(self.state)),
            timeout=3,
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        return json.loads(result.stdout), result.stderr

    def count(self, session="first"):
        return json.loads(self.state.read_text(encoding="utf-8")).get(session, 0) if self.state.exists() else 0

    def test_android_config_reads_are_exempt(self):
        for path in ("AndroidManifest.xml", "libs.versions.toml", "build.gradle.kts", "AGENTS.md"):
            self.assertEqual(self.invoke(path)[0], {})
            self.assertEqual(self.invoke(path, client="antigravity", tool="read_file")[0], {"decision": "allow"})
        self.assertEqual(self.count(), 0)

    def test_third_source_read_blocks_and_resets(self):
        self.assertEqual(self.invoke()[0], {})
        self.assertEqual(self.invoke()[0], {})
        blocked = self.invoke()[0]
        self.assertEqual(blocked["decision"], "block")
        self.assertIn("SERENA SYMBOLIC PROTOCOL", blocked["reason"])
        self.assertEqual(self.count(), 0)

    def test_native_antigravity_dialect_and_decision(self):
        for path in ("MainViewModel.KT", "Service.java"):
            self.assertEqual(
                self.invoke(path, client="antigravity", tool="view_file")[0],
                {"decision": "allow"},
            )
        denied = self.invoke("main.cpp", client="antigravity", tool="view_file")[0]
        self.assertEqual(denied["decision"], "deny")
        self.assertIn("SERENA SYMBOLIC PROTOCOL", denied["reason"])
        self.assertEqual(self.count(), 0)

    def test_native_read_file_with_path_argument(self):
        for _ in range(2):
            self.assertEqual(
                self.invoke(
                    "C:\\Users\\ikwos\\AndroidStudioProjects\\BallisticSpec\\MainActivity.kt",
                    client="antigravity",
                    tool="read_file",
                )[0],
                {"decision": "allow"},
            )
        denied = self.invoke(
            "C:\\Users\\ikwos\\AndroidStudioProjects\\BallisticSpec\\MainActivity.kt",
            client="antigravity",
            tool="read_file",
        )[0]
        self.assertEqual(denied["decision"], "deny")
        self.assertIn("SERENA SYMBOLIC PROTOCOL", denied["reason"])
        self.assertEqual(self.count(), 0)

    def test_symbolic_tool_resets_burst(self):
        self.invoke()
        self.invoke()
        self.assertEqual(self.invoke(tool="mcp_serena_jet_brains_find_symbol")[0], {})
        self.assertEqual(self.count(), 0)
        self.assertEqual(self.invoke()[0], {})

    def test_sessions_are_independent(self):
        self.invoke()
        self.invoke()
        self.assertEqual(self.invoke(session="second")[0], {})
        self.assertEqual(self.count("second"), 1)
        self.assertEqual(self.invoke()[0]["decision"], "block")
        self.assertEqual(self.count("second"), 1)

    def test_native_mcp_step_resets_burst(self):
        self.assertEqual(self.invoke(client="antigravity", tool="view_file")[0], {"decision": "allow"})
        self.assertEqual(self.invoke(client="antigravity", tool="view_file")[0], {"decision": "allow"})
        output, _ = self.invoke(
            client="antigravity",
            tool="call_mcp_tool",
            args={
                "ServerName": "serena",
                "ToolName": "jet_brains_find_symbol",
                "Arguments": {"name_path": "MainActivity"},
            },
        )
        self.assertEqual(output, {})
        self.assertEqual(self.count(), 0)
        self.assertEqual(self.invoke(client="antigravity", tool="view_file")[0], {"decision": "allow"})
        self.assertEqual(self.count(), 1)
        output_legacy, _ = self.invoke(
            client="antigravity",
            tool="mcp_tool",
            args={
                "serverName": "serena",
                "toolName": "jet_brains_get_symbols_overview",
            },
        )
        self.assertEqual(output_legacy, {})
        self.assertEqual(self.count(), 0)

    def test_failed_symbolic_mcp_step_does_not_reset_burst(self):
        self.invoke(client="antigravity", tool="read_file")
        self.invoke(client="antigravity", tool="read_file")
        output, _ = self.invoke(
            client="antigravity",
            tool="call_mcp_tool",
            args={
                "ServerName": "serena",
                "ToolName": "jet_brains_get_symbols_overview",
            },
            error="exit status 1",
        )
        self.assertEqual(output, {})
        self.assertEqual(self.count(), 2)

    def test_other_mcp_payload_text_does_not_reset_burst(self):
        self.invoke(client="antigravity", tool="view_file")
        output, _ = self.invoke(
            client="antigravity",
            tool="call_mcp_tool",
            args={
                "ServerName": "other",
                "ToolName": "query",
                "query": "serena",
            },
        )
        self.assertEqual(output, {})
        self.assertEqual(self.count(), 1)

    def test_unrelated_native_tools_do_not_grant_allow(self):
        output, _ = self.invoke(
            client="antigravity",
            tool="run_command",
            args={"CommandLine": "git status"},
        )
        self.assertEqual(output, {})
        self.assertEqual(self.count(), 0)

    def test_unknown_grep_path_counts(self):
        self.invoke("", tool="grep_search")
        self.invoke("", tool="grep_search")
        self.assertEqual(self.invoke("", tool="grep_search")[0]["decision"], "block")

    def test_directory_source_searches_count(self):
        for index in range(3):
            result, _ = self.invoke(
                client="antigravity",
                tool="grep_search",
                args={
                    "SearchPath": "app/src/main",
                    "Includes": ["*.kt"],
                },
            )
            self.assertEqual(result.get("decision"), "deny" if index == 2 else "allow")

    def test_directory_config_searches_are_exempt(self):
        for _ in range(3):
            self.assertEqual(
                self.invoke(
                    client="antigravity",
                    tool="grep_search",
                    args={
                        "SearchPath": "app/src/main",
                        "Includes": ["*.xml", "*.toml"],
                    },
                )[0],
                {"decision": "allow"},
            )
        self.assertEqual(self.count(), 0)

    def test_unfiltered_directory_searches_count(self):
        for index in range(3):
            result, _ = self.invoke(
                client="antigravity",
                tool="grep_search",
                args={
                    "SearchPath": "app/src/main",
                },
            )
            self.assertEqual(result.get("decision"), "deny" if index == 2 else "allow")

    def test_concurrent_calls_do_not_lose_counts(self):
        with ThreadPoolExecutor(max_workers=6) as workers:
            results = list(workers.map(lambda _: self.invoke()[0], range(6)))
        self.assertEqual(sum(result.get("decision") == "block" for result in results), 2)
        self.assertEqual(self.count(), 0)

    def test_state_failure_is_visible_without_granting_permissions(self):
        self.state.mkdir()
        output, error = self.invoke()
        self.assertEqual(output, {})
        self.assertIn("could not update state", error)
        native_output, native_error = self.invoke(client="antigravity", tool="read_file")
        self.assertEqual(native_output, {})
        self.assertIn("could not update state", native_error)

    def test_registered_windows_commands_execute_end_to_end(self):
        comspec = os.environ.get("ComSpec") or r"C:\Windows\System32\cmd.exe"
        settings = json.loads(GEMINI_SETTINGS.read_text(encoding="utf-8"))
        gemini_cmd = settings["hooks"]["BeforeTool"][0]["hooks"][0]["command"]
        env = dict(os.environ, SERENA_ANTIGRAVITY_STATE_FILE=str(self.state))

        native_cmd = (
            f"{Path(sys.executable).as_posix()} "
            f"{SCRIPT.resolve().as_posix()} --client=antigravity"
        )
        if AGENTS_HOOKS.exists():
            hooks_cfg = json.loads(AGENTS_HOOKS.read_text(encoding="utf-8"))
            guard = hooks_cfg.get("serena-symbolic-guard")
            if isinstance(guard, dict) and "PreToolUse" in guard:
                pre_group = guard["PreToolUse"][0]
                post_group = guard["PostToolUse"][0]
                native_cmd = pre_group["hooks"][0]["command"]
                pre_matcher = pre_group["matcher"]
                post_matcher = post_group["matcher"]
                for tool in ("read_file", "view_file", "grep_search", "search_file_content", "read", "grep"):
                    self.assertRegex(tool, pre_matcher)
                for non_read in ("run_command", "write_file", "edit_file", "call_mcp_tool"):
                    self.assertNotRegex(non_read, pre_matcher)
                for mcp in ("call_mcp_tool", "mcp_tool", "mcp_serena_jet_brains_find_symbol"):
                    self.assertRegex(mcp, post_matcher)

        def run_cmd(command, payload):
            proc = subprocess.run(
                [comspec, "/c", command],
                input=json.dumps(payload),
                text=True,
                encoding="utf-8",
                capture_output=True,
                cwd=str(REPO_ROOT / ".agents"),
                env=env,
                timeout=3,
            )
            self.assertEqual(proc.returncode, 0, proc.stderr)
            return json.loads(proc.stdout)

        # Verify native Windows cmd.exe /c lifecycle: exempt -> 2 reads -> reset -> 3 reads (3rd denied).
        self.assertEqual(
            run_cmd(
                native_cmd,
                {"conversationId": "win", "toolCall": {"name": "read_file", "args": {"Path": "AGENTS.md"}}},
            ),
            {"decision": "allow"},
        )
        for _ in range(2):
            self.assertEqual(
                run_cmd(
                    native_cmd,
                    {"conversationId": "win", "toolCall": {"name": "read_file", "args": {"Path": "MainActivity.kt"}}},
                ),
                {"decision": "allow"},
            )
        self.assertEqual(
            run_cmd(
                native_cmd,
                {
                    "conversationId": "win",
                    "toolCall": {
                        "name": "call_mcp_tool",
                        "args": {"ServerName": "serena", "ToolName": "jet_brains_get_symbols_overview"},
                    },
                },
            ),
            {},
        )
        for index in range(3):
            out = run_cmd(
                native_cmd,
                {"conversationId": "win", "toolCall": {"name": "read_file", "args": {"Path": "MainActivity.kt"}}},
            )
            self.assertEqual(out["decision"], "deny" if index == 2 else "allow")

        # Verify Gemini CLI registered command remains compatible.
        self.assertEqual(
            run_cmd(
                gemini_cmd,
                {"session_id": "gem", "tool_name": "read_file", "tool_input": {"file_path": "MainActivity.kt"}},
            ),
            {},
        )


if __name__ == "__main__":
    unittest.main()
