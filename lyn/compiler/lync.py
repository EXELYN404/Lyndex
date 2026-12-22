#!/usr/bin/env python3
"""ly nc - reference compiler for the Lyn language.

Lyn is a small, statically-checked language used for the Lyndex core logic
layer. This compiler transpiles Lyn source (`.lyn`) to JavaScript ES modules
(`.mjs`) and performs a lightweight static check of type annotations and brace
balance. It is intentionally dependency free so it runs in any environment that
has Python 3.

Usage:
    python3 lyn/compiler/lync.py check
    python3 lyn/compiler/lync.py build
"""

import argparse
import glob
import os
import re
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CORE_DIR = os.path.join(ROOT, "lyn", "core")
OUT_DIR = os.path.join(ROOT, "preview", "lyn-dist")
RUNTIME = os.path.join(ROOT, "lyn", "runtime", "lyn_rt.mjs")

BUILTIN_TYPES = {
    "string", "number", "boolean", "void", "Json", "any", "Array", "Map",
    "Set", "null", "undefined", "object",
}


def split_top(text, sep=","):
    """Split on `sep` at the top level, ignoring brackets and strings."""
    parts, depth, cur, quote, esc = [], 0, "", None, False
    for ch in text:
        if quote:
            cur += ch
            if esc:
                esc = False
            elif ch == "\\":
                esc = True
            elif ch == quote:
                quote = None
            continue
        if ch in "\"'`":
            quote = ch
            cur += ch
            continue
        if ch in "<([{":
            depth += 1
        elif ch in ">)]}":
            depth -= 1
        if ch == sep and depth == 0:
            parts.append(cur)
            cur = ""
        else:
            cur += ch
    if cur.strip():
        parts.append(cur)
    return parts


def _find_top_level(text, target):
    depth, quote, esc = 0, None, False
    for i, ch in enumerate(text):
        if quote:
            if esc:
                esc = False
            elif ch == "\\":
                esc = True
            elif ch == quote:
                quote = None
            continue
        if ch in "\"'`":
            quote = ch
            continue
        if ch in "<([{":
            depth += 1
        elif ch in ">)]}":
            depth -= 1
        elif ch == target and depth == 0:
            return i
    return -1


def strip_annotation(decl):
    """Turn `raw: Json = {}` into `raw = {}` and `x: Array<Post>` into `x`."""
    idx = _find_top_level(decl, ":")
    if idx < 0:
        return decl.strip()
    name = decl[:idx].strip()
    if name.endswith("?"):
        name = name[:-1].rstrip()
    rest = decl[idx + 1:].strip()
    eq = _find_top_level(rest, "=")
    if eq >= 0:
        default = rest[eq + 1:].strip()
        return f"{name} = {default}"
    return name


def annotation_type(decl):
    idx = _find_top_level(decl, ":")
    if idx < 0:
        return ""
    rest = decl[idx + 1:].strip()
    eq = _find_top_level(rest, "=")
    return (rest[:eq] if eq >= 0 else rest).strip()


def compile_source(path):
    """Transpile one Lyn file. Returns (js, types, functions, annotations)."""
    with open(path, encoding="utf-8") as handle:
        lines = handle.read().splitlines()

    out, types, functions, annotations = [], {}, [], []
    i = 0
    while i < len(lines):
        line = lines[i]
        stripped = line.strip()

        if not stripped or stripped.startswith("//"):
            out.append(line)
            i += 1
            continue

        m = re.match(r"^module\s+([\w.]+)\s*$", stripped)
        if m:
            out.append(f"// module {m.group(1)}")
            i += 1
            continue

        m = re.match(r'^import\s+\{([^}]*)\}\s+from\s+"([^"]+)"\s*$', stripped)
        if m:
            names, src = m.group(1).strip(), m.group(2)
            if src.endswith(".lyn"):
                src = src[:-4] + ".mjs"
            if "lyn_rt" in src:
                src = "./lyn_rt.mjs"
            out.append(f'import {{ {names} }} from "{src}";')
            i += 1
            continue

        m = re.match(r"^type\s+([A-Z]\w*)\s*\{\s*$", stripped)
        if m:
            type_name = m.group(1)
            fields = []
            i += 1
            while i < len(lines) and lines[i].strip() != "}":
                field = lines[i].strip()
                if field and not field.startswith("//"):
                    fields.append(field)
                i += 1
            i += 1
            types[type_name] = fields
            out.append(f"/** @typedef {{Object}} {type_name} */")
            continue

        m = re.match(
            r"^fn\s+([a-zA-Z_]\w*)\s*\((.*)\)\s*->\s*([^{]+?)\s*\{\s*$", stripped
        )
        if m:
            name, params, ret = m.group(1), m.group(2), m.group(3).strip()
            functions.append(name)
            annotations.append(ret)
            clean = []
            if params.strip():
                for param in split_top(params):
                    annotations.append(annotation_type(param))
                    clean.append(strip_annotation(param))
            out.append(f"export function {name}({', '.join(clean)}) {{")
            i += 1
            continue

        m = re.match(r"^(\s*)(let|const)\s+([A-Za-z_]\w*)\s*:\s*(.+)$", line)
        if m:
            indent, kind, name, rest = m.groups()
            annotations.append(annotation_type(rest))
            eq = _find_top_level(rest, "=")
            if eq < 0:
                out.append(f"{indent}{kind} {name} = undefined;")
            else:
                out.append(f"{indent}{kind} {name} = {rest[eq + 1:].strip()}")
            i += 1
            continue

        out.append(line)
        i += 1

    return "\n".join(out) + "\n", types, functions, annotations


def brace_balance(js):
    depth, quote, esc, line_comment, block_comment = 0, None, False, False, False
    i = 0
    while i < len(js):
        ch = js[i]
        nxt = js[i + 1] if i + 1 < len(js) else ""
        if line_comment:
            if ch == "\n":
                line_comment = False
            i += 1
            continue
        if block_comment:
            if ch == "*" and nxt == "/":
                block_comment = False
                i += 2
                continue
            i += 1
            continue
        if quote:
            if esc:
                esc = False
            elif ch == "\\":
                esc = True
            elif ch == quote:
                quote = None
            i += 1
            continue
        if ch == "/" and nxt == "/":
            line_comment = True
            i += 2
            continue
        if ch == "/" and nxt == "*":
            block_comment = True
            i += 2
            continue
        if ch in "\"'`":
            quote = ch
        elif ch == "{":
            depth += 1
        elif ch == "}":
            depth -= 1
            if depth < 0:
                return depth
        i += 1
    return depth


TYPE_TOKEN = re.compile(r"[A-Za-z_][A-Za-z0-9_]*")


def validate(path, js, types, annotations):
    errors = []
    for ann in annotations:
        for token in TYPE_TOKEN.findall(ann):
            if token in BUILTIN_TYPES or token in types:
                continue
            if token in {"Record", "Partial", "Promise"}:
                continue
            errors.append(f"unknown type '{token}' in annotation '{ann}'")
    balance = brace_balance(js)
    if balance != 0:
        errors.append(f"unbalanced braces (offset {balance})")
    if not any(line.startswith("// module ") for line in js.splitlines()):
        errors.append("missing `module` declaration")
    return errors


def core_files():
    return sorted(glob.glob(os.path.join(CORE_DIR, "*.lyn")))


def cmd_check():
    failed = 0
    for path in core_files():
        js, types, _fns, annotations = compile_source(path)
        errors = validate(path, js, types, annotations)
        rel = os.path.relpath(path, ROOT)
        if errors:
            failed += 1
            print(f"FAIL {rel}")
            for err in errors:
                print(f"  - {err}")
        else:
            print(f"ok   {rel}")
    if failed:
        print(f"\n{failed} file(s) failed")
        return 1
    print(f"\nall {len(core_files())} Lyn modules passed static checks")
    return 0


def cmd_build():
    os.makedirs(OUT_DIR, exist_ok=True)
    if os.path.exists(RUNTIME):
        shutil.copy(RUNTIME, os.path.join(OUT_DIR, "lyn_rt.mjs"))
    modules = []
    for path in core_files():
        js, types, _fns, annotations = compile_source(path)
        errors = validate(path, js, types, annotations)
        if errors:
            for err in errors:
                print(f"error: {os.path.relpath(path, ROOT)}: {err}", file=sys.stderr)
            return 1
        name = os.path.splitext(os.path.basename(path))[0]
        with open(os.path.join(OUT_DIR, name + ".mjs"), "w", encoding="utf-8") as out:
            out.write(js)
        modules.append(name)
        print(f"compiled lyn/core/{name}.lyn -> preview/lyn-dist/{name}.mjs")
    index = "".join(f'export * from "./{name}.mjs";\n' for name in modules)
    with open(os.path.join(OUT_DIR, "index.mjs"), "w", encoding="utf-8") as out:
        out.write(index)
    print(f"generated preview/lyn-dist/index.mjs ({len(modules)} modules)")
    return 0


def main():
    parser = argparse.ArgumentParser(prog="ly nc")
    parser.add_argument("command", choices=["build", "check"], nargs="?", default="build")
    args = parser.parse_args()
    if args.command == "check":
        sys.exit(cmd_check())
    sys.exit(cmd_build())


if __name__ == "__main__":
    main()
