"""Chunked Git and file reads for portable OKF preservation."""
from __future__ import annotations

import hashlib
import os
import re
import subprocess
from typing import NamedTuple


BLOCK_BYTES = 1024 * 1024
_OBJECT_ID = re.compile(r"[0-9a-f]{40}|[0-9a-f]{64}")


class GitBatch:
    """Read immutable blobs through one framed Git process."""

    def __init__(self, repo):
        self.repo = repo

    def __enter__(self):
        self.process = subprocess.Popen(
            ["git", "cat-file", "--batch"], cwd=self.repo, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
            stderr=subprocess.DEVNULL,
            env={**os.environ, "GIT_NO_LAZY_FETCH": "1", "GIT_NO_REPLACE_OBJECTS": "1"},
        )
        return self

    def __exit__(self, error_type, error, traceback):
        if error_type and self.process.poll() is None:
            self.process.kill()
        self.process.stdin.close()
        self.process.stdout.close()
        try:
            code = self.process.wait(timeout=10)
        except subprocess.TimeoutExpired:
            self.process.kill()
            self.process.wait(timeout=10)
            if error_type is None:
                raise ValueError("Git blob reader did not close cleanly")
            return
        if code and error_type is None:
            raise ValueError(f"Git blob reader failed with exit {code}")

    def chunks(self, oid):
        if not _OBJECT_ID.fullmatch(oid):
            raise ValueError(f"invalid Git blob ID: {oid}")
        identity = oid.encode("ascii")
        self.process.stdin.write(identity + b"\n")
        self.process.stdin.flush()
        header = self.process.stdout.readline(128).split()
        if len(header) != 3 or header[:2] != [identity, b"blob"] or not header[2].isdigit():
            raise ValueError(f"Git blob unavailable or invalid: {oid}")
        remaining = int(header[2])
        digest = hashlib.new("sha1" if len(oid) == 40 else "sha256")
        digest.update(b"blob " + header[2] + b"\0")
        while remaining:
            block = self.process.stdout.read(min(remaining, BLOCK_BYTES))
            if not block:
                raise ValueError(f"incomplete Git blob: {oid}")
            remaining -= len(block)
            digest.update(block)
            yield block
        if self.process.stdout.read(1) != b"\n" or digest.hexdigest() != oid:
            raise ValueError(f"Git blob bytes differ from {oid}")


def file_chunks(path):
    with path.open("rb") as stream:
        while block := stream.read(BLOCK_BYTES):
            yield block


class FileIdentity(NamedTuple):
    digest: str
    size: int
    prefix: bytes


def measure(chunks, *, destination=None, prefix_size=0):
    """Hash and optionally copy a sequence of byte blocks."""
    digest = hashlib.sha256()
    size = 0
    prefix = b""
    for block in chunks:
        if len(prefix) < prefix_size:
            prefix += block[:prefix_size - len(prefix)]
        digest.update(block)
        size += len(block)
        if destination is not None:
            destination.write(block)
    return FileIdentity(digest.hexdigest(), size, prefix)
