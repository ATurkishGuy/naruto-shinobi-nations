"""Adds what is missing from the table of data.py to the en/tr lang files. (The Java entries were written once from the same table.)"""
import json, os, re, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from data import R
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
for lang, t in (("en_us", 0), ("tr_tr", 1)):
    f = os.path.join(ROOT, "src/main/resources/assets/naruto_shinobi_nations/lang", lang + ".json")
    s = open(f, encoding="utf8", newline="").read(); nl = "\r\n" if "\r\n" in s else "\n"; have = json.loads(s); new = {}
    for k, ne, nt, _, re_, rt, js in R:
        N = "naruto_shinobi_nations."; new["kekkei." + N + k] = (ne, nt)[t]
        new["item." + N + k + "_scroll"] = (re_ + " Scroll", rt + " Parşömeni")[t]
        for i, a, b, c, d, *_ in js:
            nm = (re_ + ": " + a, rt + ": " + b)[t]
            new[f"item.{N}{k}_{i}_jutsu"] = nm; new[f"jutsu.{N}{k}_{i}.name"] = nm; new[f"jutsu.{N}{k}_{i}.description"] = (c, d)[t]
    add = [f"  {json.dumps(a)}: {json.dumps(b, ensure_ascii=False)}" for a, b in new.items() if a not in have]
    if add: s = s.rstrip()[:-1].rstrip() + "," + nl + ("," + nl).join(add) + nl + "}" + nl; json.loads(s); open(f, "w", encoding="utf8", newline="").write(s)
    print(lang, len(add))
