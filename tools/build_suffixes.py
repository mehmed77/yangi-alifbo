#!/usr/bin/env python3
"""
Qo'shimchalar zanjiri jadvali (1.6.0 F1 — Suffixes): lug'atda yo'q, lekin o'zak + qo'shimchalar bo'lgan so'z shaklini
to'ldirish uchun ("universitetlarimizd" → "universitetlarimizda"). Jadvalda so'z YO'Q — faqat qo'shimcha ketma-ketliklari.

Bitta manba: qo'shimcha ro'yxatlari (NOUN, VERB, AFTER_CONS, AFTER_VOWEL, SHORT_VERB, VOWELS) UzMorph.java dan, o'zak
chegaralari (TABLE_STEM_FREQ, MIN_STEM_LEN) Suffixes.java dan regex bilan o'qiladi — Python'da takrorlanmaydi
(SuffixesTest har zanjirni Java qoidalari bilan qayta tekshiradi).

Usul: lug'atdagi har so'z (chastota ≥ 1) uchun eng uzun o'zak — ot: o'zak lug'atda chastota ≥ TABLE_STEM_FREQ (oxiri g/ğ bo'lsa
k/q varianti ham); fe'l: o'zak+moq lug'atda (2 harfli — faqat SHORT_VERB) — va qolgan qism UzMorph.chain qoidalari bilan
qo'shimchalarga bo'linsa (uzun qism birinchi, ko'pi bilan 5 ta, har biri ≤ 7 harf, unli/undosh mosligi), zanjir sanog'iga
so'z chastotasi qo'shiladi. Sanoq ≥ MIN_COUNT, eng ko'p TOP ta. Manba — o'z lug'atimiz (litsenziya o'zgarmaydi, D-024).

  python tools/build_suffixes.py app/src/main/assets/uz_words.txt app/src/main/assets/uz_suffixes.txt

Chiqish (zanjir, keyin tur bo'yicha tartiblangan — Java String.compareTo bilan bir xil, hammasi BMP):
  # manba: uz_words.txt sha256=... (tools/build_suffixes.py)
  zanjir<TAB>qismlar (+ bilan)<TAB>sanoq<TAB>N|V
"""
import hashlib
import io
import os
import re
import sys
from collections import defaultdict

TOOLS = os.path.dirname(os.path.abspath(__file__))
KDIR = os.path.join(TOOLS, "..", "app", "src", "main", "java", "uz", "yangialifbo", "keyboard")
MIN_COUNT = 3
TOP = 3000


def java_sets(path):
    """UzMorph.java dagi `NAME = set("..." + "...")` ro'yxatlari va VOWELS."""
    src = io.open(path, encoding="utf-8").read()
    out = {}
    for m in re.finditer(r'(\w+)\s*=\s*set\(((?:\s*\+?\s*"[^"]*")+)\s*\)', src):
        out[m.group(1)] = set("".join(re.findall(r'"([^"]*)"', m.group(2))).split())
    out["VOWELS"] = re.search(r'VOWELS\s*=\s*"([^"]*)"', src).group(1)
    return out


def java_int(path, name):
    return int(re.search(name + r"\s*=\s*(\d+)", io.open(path, encoding="utf-8").read()).group(1))


def main():
    words_path, out_path = sys.argv[1], sys.argv[2]
    m = java_sets(os.path.join(KDIR, "UzMorph.java"))
    NOUN, VERB, AFTER_CONS, AFTER_VOWEL, SHORT_VERB, VOWELS = (m["NOUN"], m["VERB"], m["AFTER_CONS"], m["AFTER_VOWEL"],
                                                               m["SHORT_VERB"], m["VOWELS"])
    sfx = os.environ.get("YA_SUFFIXES_JAVA") or os.path.join(KDIR, "Suffixes.java")   # tajriba uchun boshqa nusxa (SuffixEval)
    TABLE_STEM_FREQ = java_int(sfx, "TABLE_STEM_FREQ")    # jadval uchun o'zak chegarasi (to'ldirishniki — MIN_STEM_FREQ)
    MIN_STEM_LEN = java_int(sfx, "MIN_STEM_LEN")

    raw = open(words_path, "rb").read()
    sha = hashlib.sha256(raw).hexdigest()
    freq = {}
    for line in raw.decode("utf-8").splitlines():
        if "\t" not in line:
            continue
        w, f = line.split("\t", 1)
        k = w.lower()
        freq[k] = max(freq.get(k, -1), int(f or 0))

    def attaches(prev, suf):
        if not prev:
            return True
        vowel = prev[-1] in VOWELS
        if vowel and suf in AFTER_CONS:
            return False
        return vowel or suf not in AFTER_VOWEL

    def chain(s, prev, depth, sufs):
        """UzMorph.chain bilan bir xil qoidalar; qismlar ro'yxati yoki None. Uzun qism birinchi (ning, gan, mi — ni+ng,
        ga+n, m+i emas): Suffixes.complete birinchi qismni o'zakka UzMorph.attaches bilan tekshiradi (kitobmi ✔, m+i ✘)."""
        if not s:
            return [] if depth > 0 else None
        if depth >= 5:
            return None
        for l in range(min(7, len(s)), 0, -1):
            x = s[:l]
            if x in sufs and attaches(prev, x):
                r = chain(s[l:], x, depth + 1, sufs)
                if r is not None:
                    return [x] + r
        return None

    def noun_stem(q):
        return len(q) >= MIN_STEM_LEN and freq.get(q, -1) >= TABLE_STEM_FREQ

    def verb_stem(q):
        return (len(q) >= MIN_STEM_LEN or q in SHORT_VERB) and freq.get(q + "moq", -1) >= 0

    counts = defaultdict(int)       # (zanjir, tur) -> sanoq
    parts_of = {}
    for w, f in freq.items():
        if f < 1:
            continue
        for i in range(len(w) - 1, 1, -1):          # eng uzun o'zak birinchi
            p, rest = w[:i], w[i:]
            found = None
            qs = [p]
            if p[-1] == "g":
                qs.append(p[:-1] + "k")
            elif p[-1] == "ğ":
                qs.append(p[:-1] + "q")
            for qi, q in enumerate(qs):
                if noun_stem(q):
                    c = chain(rest, p, 0, NOUN)
                    if c:
                        found = (c, "N")
                        break
                if qi == 0 and verb_stem(q):           # fe'l o'zagida k→g almashuvi yo'q (Suffixes.complete bilan bir xil)
                    c = chain(rest, p, 0, VERB)
                    if c:
                        found = (c, "V")
                        break
            if found:
                key = (rest, found[1])
                counts[key] += f
                parts_of.setdefault(key, "+".join(found[0]))
                break

    rows = [(k, c) for k, c in counts.items() if c >= MIN_COUNT]
    rows.sort(key=lambda kc: -kc[1])
    rows = rows[:TOP]
    rows.sort(key=lambda kc: (kc[0][0], kc[0][1]))
    with io.open(out_path, "w", encoding="utf-8", newline="\n") as o:
        o.write("# manba: %s sha256=%s (tools/build_suffixes.py; TABLE_STEM_FREQ=%d, sanoq>=%d, top %d)\n"
                % (os.path.basename(words_path), sha, TABLE_STEM_FREQ, MIN_COUNT, TOP))
        for (ch, t), c in rows:
            o.write("%s\t%s\t%d\t%s\n" % (ch, parts_of[(ch, t)], c, t))
    print("zanjirlar: %d (jami %d), hajm %d bayt" % (len(rows), len(counts), os.path.getsize(out_path)))


if __name__ == "__main__":
    main()
