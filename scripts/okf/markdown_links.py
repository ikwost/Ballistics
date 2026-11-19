"""Markdown link destinations used by the OKF v0.3 reader."""
from __future__ import annotations

import html
import re
import string
from typing import NamedTuple


_FENCE = re.compile(r"^ {0,3}(\x60{3,}|~{3,})(.*)$")
_QUOTED = re.compile(r"^(?: {0,3}> ?)+")
_LIST_ITEM = re.compile(r"^ {0,3}(?:[*+-]|\d{1,9}[.)])[ \t]{1,4}(?=\S)")
_INLINE_CODE = re.compile(r"(?<!\x60)(\x60+)(?!\x60).*?(?<!\x60)\1(?!\x60)", re.S)
_ESCAPED = re.compile(r"\\([" + re.escape(string.punctuation) + "])")
_DEFINITION = re.compile(r"(?m)^ {0,3}\[([^\]\n]+)\]:[ \t]*")
_LABEL = re.compile(r"(?<!!)(?<!\\)\[((?:\\.|[^\[\]\\]|\[[^\[\]]*\])*)\]")
_MARKER = re.compile(r"(?<!\\)(!?)\[((?:\\.|[^\[\]\\]|\[[^\[\]]*\])*)\]")
_TITLE = r"""(?:"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|\((?:\\.|[^()\\])*\))"""


def _prose_projection(body):
    """Return visible Markdown and its character offsets in the original."""
    visible = []
    offsets = []
    position = 0
    fence = ""
    list_indent = 0
    indented_code = False
    block_start = True
    def mask(match):
        return "".join(char if char in "\r\n" else " " for char in match[0])

    body = re.sub(r"<!--.*?-->|<(pre|code)\b[^>]*>.*?</\1\s*>", mask, body, flags=re.S | re.I)
    for line in body.splitlines(keepends=True):
        text = line.rstrip("\r\n")
        quote = _QUOTED.match(text)
        prefix = quote.end() if quote else 0
        content = text[prefix:]
        indices = []
        column = 0
        for index, char in enumerate(content):
            width = 4 - column % 4 if char == "\t" else 1
            indices.extend([position + prefix + index] * width)
            column += width
        content = content.expandtabs(4)
        if content.strip():
            indentation = len(content) - len(content.lstrip(" "))
            if indentation < list_indent:
                list_indent = 0
            content = content[list_indent:]
            indices = indices[list_indent:]
            item = _LIST_ITEM.match(content) if not fence else None
            if item:
                list_indent += item.end()
                content = content[item.end():]
                indices = indices[item.end():]
        marker = _FENCE.match(content)
        if fence:
            if marker and marker[1][0] == fence[0] and len(marker[1]) >= len(fence) and not marker[2].strip():
                fence = ""
            visible.append("")
        elif marker:
            fence = marker[1]
            visible.append("")
        elif content.startswith("    ") and (block_start or indented_code):
            indented_code = True
            visible.append("")
        else:
            if content.strip():
                indented_code = False
            visible.append(content)
            offsets.extend(indices)
        block_start = not visible[-1].strip()
        offsets.append(position + len(text))
        position += len(line)
    text = _INLINE_CODE.sub(lambda match: " " * len(match[0]), "\n".join(visible))
    return text, offsets


def prose(body):
    """Mask code examples, inline code spans and HTML comments."""
    return _prose_projection(body)[0]


class MarkdownReference(NamedTuple):
    kind: str
    value: str
    start: int
    end: int


def _label(value):
    return " ".join(html.unescape(_ESCAPED.sub(r"\1", value)).casefold().split())


def _destination(text, start):
    while start < len(text) and text[start] in " \t\n":
        start += 1
    if start == len(text):
        return None
    end = start
    if text[start] == "<":
        end += 1
        while end < len(text) and text[end] not in ">\n":
            end += 1
        if end < len(text) and text[end] == ">":
            return text[start + 1:end], end + 1, start + 1, end
        return None
    depth = 0
    while end < len(text) and not text[end].isspace():
        char = text[end]
        if char == "\\" and end + 1 < len(text) and text[end + 1] in string.punctuation:
            end += 2
            continue
        if char == "(":
            depth += 1
        elif char == ")":
            if not depth:
                break
            depth -= 1
        end += 1
    return (text[start:end], end, start, end) if not depth else None


def markdown_references(body):
    """Yield each Markdown link and image, including repeated reference uses."""
    body, offsets = _prose_projection(body)
    definitions = {}
    definition_spans = []
    for match in _DEFINITION.finditer(body):
        if match[1].startswith("^"):
            continue
        result = _destination(body, match.end())
        if result is None or not result[0]:
            continue
        raw, end, first, last = result
        line_end = body.find("\n", end)
        remainder = body[end:line_end] if line_end != -1 else body[end:]
        if remainder.strip() and not re.fullmatch(_TITLE, remainder.strip()):
            continue
        definitions.setdefault(_label(match[1]), (raw, first, last))
        definition_spans.append((match.start(), end + len(remainder)))
    for first, last in reversed(definition_spans):
        body = body[:first] + " " * (last - first) + body[last:]

    consumed = 0
    def reference(match, raw, first, last):
        start = offsets[first]
        end = offsets[last - 1] + 1 if last > first else start
        kind = "image" if match[1] else "link"
        return MarkdownReference(kind, html.unescape(_ESCAPED.sub(r"\1", raw)), start, end)

    for match in _MARKER.finditer(body):
        if match.start() < consumed or match[2].startswith("^"):
            continue
        index = match.end()
        if body[index:index + 1] == "(":
            result = _destination(body, index + 1)
            if result is not None:
                raw, end, first, last = result
                closing = re.match(r"\s*(?:" + _TITLE + r"\s*)?\)", body[end:])
                if closing:
                    consumed = end + closing.end()
                    yield reference(match, raw, first, last)
                    continue
        label = _LABEL.match(body, index)
        key = _label(label[1] or match[2]) if label else _label(match[2])
        if key in definitions:
            if label:
                consumed = label.end()
            yield reference(match, *definitions[key])


def link_destinations(body):
    """Yield inline and reference-style link destinations outside code."""
    return (reference.value for reference in markdown_references(body) if reference.kind == "link")
