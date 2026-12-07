#!/usr/bin/env python3
"""Build a language file for EA from a translation table (English text -> translation).

    python3 tools/lang/gen_lang.py uk_ua      (from the repository root)

EA's texts have two sources, and the English text keys both:
- the vanilla lang keys of src/generated/resources/assets/eln/lang/en_us.json (items, blocks, advancements...);
- I18N.tr("English text") in the code, whose lang key is the English text encoded (I18N.encodeLangKey: spaces and
  '/' -> '_', ':' -> '\\:', '=' -> '\\=', newline -> '\\n'), I18N.msg (messages built on the server) and
  I18N.reason (fixed English phrases the server puts in messages: every text of the table is written under its
  encoded key, so these need only a table entry).
Units of measure come from the table's "@units" entry (prefixes x units -> eln.unit.<prefix><unit>, I18N.unit).
The table is tools/lang/<lang>.json; the output, src/main/resources/assets/eln/lang/<lang>.json. Texts the table lacks
are listed (and left out: the game falls back to English).
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC = os.path.join(ROOT, "src/main/java")
EN = os.path.join(ROOT, "src/generated/resources/assets/eln/lang/en_us.json")

CALL = re.compile(r'\b(?:I18N\.)?(tr|msg)\(\s*((?:"(?:[^"\\]|\\.)*"\s*\+?\s*)+)')
LIT = re.compile(r'"((?:[^"\\]|\\.)*)"')


def unescape(s, kotlin):
    out, i = [], 0
    while i < len(s):
        c = s[i]
        if c == "\\" and i + 1 < len(s):
            n = s[i + 1]
            if n == "u" and i + 5 < len(s):
                out.append(chr(int(s[i + 2:i + 6], 16)))
                i += 6
                continue
            out.append({"n": "\n", "t": "\t", '"': '"', "\\": "\\", "'": "'", "$": "$" if kotlin else "\\$"}.get(n, "\\" + n))
            i += 2
            continue
        out.append(c)
        i += 1
    return "".join(out)


def encode_key(text):
    """I18N.encodeLangKey."""
    return text.replace(" ", "_").replace("=", "\\=").replace(":", "\\:").replace("\n", "\\n").replace("/", "_")


def code_texts():
    """English texts of tr(...) and msg(...) calls: {text: first file}."""
    found = {}
    for root, _, files in os.walk(SRC):
        if "/gametest" in root:
            continue
        for f in sorted(files):
            if not f.endswith((".java", ".kt")):
                continue
            p = os.path.join(root, f)
            src = open(p, encoding="utf-8").read()
            for m in CALL.finditer(src):
                text = "".join(unescape(x, f.endswith(".kt")) for x in LIT.findall(m.group(2)))
                found.setdefault(text, os.path.relpath(p, SRC))
    return found


_TEXTS = None


def code_texts_cache():
    global _TEXTS
    if _TEXTS is None:
        _TEXTS = code_texts()
    return _TEXTS


def main():
    lang = sys.argv[1] if len(sys.argv) > 1 else "uk_ua"
    table = json.load(open(os.path.join(ROOT, "tools/lang", lang + ".json"), encoding="utf-8"))
    out, missing = {}, []
    # units of measure (I18N.unit, Utils.plotValue): "@units": {"prefixes": {...}, "units": {...}}
    units = table.pop("@units", None)
    if units:
        for p, tp in units["prefixes"].items():
            for u, tu in units["units"].items():
                out["eln.unit." + p + u] = tp + tu
    for key, english in json.load(open(EN, encoding="utf-8")).items():
        if english in table:
            out[key] = table[english]
        else:
            missing.append(english)
    for text in code_texts():
        if text not in table:
            missing.append(text)
    # every text of the table under its encoded key too: the reasons the server puts in messages (I18N.reason) are
    # variables in the code, so they can't be found there
    english = set(json.load(open(EN, encoding="utf-8")).values())
    for text, translated in table.items():
        key = encode_key(text)
        if key not in out and not (text in english and text not in code_texts_cache()):
            out[key] = translated
    dest = os.path.join(ROOT, "src/main/resources/assets/eln/lang", lang + ".json")
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    with open(dest, "w", encoding="utf-8", newline="\n") as f:
        json.dump(dict(sorted(out.items())), f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(f"{lang}: {len(out)} entries written to {os.path.relpath(dest, ROOT)}; {len(set(missing))} texts untranslated")
    for m in sorted(set(missing)):
        print("  missing:", json.dumps(m, ensure_ascii=False))


if __name__ == "__main__":
    main()
