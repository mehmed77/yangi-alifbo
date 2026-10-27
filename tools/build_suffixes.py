#!/usr/bin/env python3
"""
Qo'shimchalar zanjiri jadvali (1.6.0 F1 — Suffixes): lug'atda yo'q, lekin o'zak + qo'shimchalar bo'lgan so'z shaklini
to'ldirish uchun ("universitetlarimizd" → "universitetlarimizda"). Jadvalda so'z YO'Q — faqat qo'shimcha ketma-ketliklari.

Bitta manba: qo'shimcha ro'yxatlari (NOUN, VERB, AFTER_CONS, AFTER_VOWEL, SHORT_VERB, VOWELS) UzMorph.java dan, o'zak
chegaralari (TABLE_STEM_FREQ, MIN_STEM_LEN) Suffixes.java dan regex bilan o'qiladi — Python'da takrorlanmaydi
(SuffixesTest har zanjirni Java qoidalari bilan qayta tekshiradi). Qo'shimchalar tartibi (2026-10-27): tartib to'plamlari
(AFTER_GERUND, AFTER_MOQDA, PARTICIPLE…) ham UzMorph.java dan; follows/verb_tail — UzMorph.follows/verbTail ning aynan nusxasi
(ravishdoshga ot qo'shimchasi, sifatdoshga -li, -moqda ga kelishik yo'q; lug'atda ot bo'lib turgan olib/borayotgan;
-a/-di/-ti/-i dan keyin nisbat va -k yo'q, -k faqat di/ti/sa/mi dan keyin — linguist 2026-10-27; ot zanjirida kelishik
(CASE_END) dan keyin faqat yuklama/bog'lama — UzMorph.afterCase, 1.8.0 T5: ga+lar, ga+ni, ni+ni yo'q). O'zgarmas so'zlar
(UzMorph.INVARIANT: lekin, çunki, faqat…) o'zak sifatida olinmaydi (1.8.0: faqat+gina zanjir sanog'iga qo'shilmaydi).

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
    AFTER_GERUND, AFTER_MOQDA, PARTICIPLE, NOT_AFTER_PARTICIPLE, NOUN_EVIDENCE = (
        m["AFTER_GERUND"], m["AFTER_MOQDA"], m["PARTICIPLE"], m["NOT_AFTER_PARTICIPLE"], m["NOUN_EVIDENCE"])
    VERB_EVIDENCE, AFTER_GERUND_MI, AFTER_GERUND_END = m["VERB_EVIDENCE"], m["AFTER_GERUND_MI"], m["AFTER_GERUND_END"]
    AFTER_A_DI_I, NOT_AFTER_A_DI_I, BEFORE_K, AFTER_KI = m["AFTER_A_DI_I"], m["NOT_AFTER_A_DI_I"], m["BEFORE_K"], m["AFTER_KI"]
    CASE_END, INVARIANT = m["CASE_END"], m["INVARIANT"]
    IMPERATIVE_SUF, NOMINAL, AFTER_IMPERATIVE = m["IMPERATIVE_SUF"], m["NOMINAL"], m["AFTER_IMPERATIVE"]
    AFTER_CASE = {"ga": m["AFTER_CASE_GA"], "ka": m["AFTER_CASE_GA"], "qa": m["AFTER_CASE_GA"], "ni": m["AFTER_CASE_NI"],
                  "ning": m["AFTER_CASE_NING"], "dan": m["AFTER_CASE_DAN"], "tan": m["AFTER_CASE_DAN"], "da": m["AFTER_CASE_DA"]}
    assert set(AFTER_CASE) == CASE_END, "UzMorph.CASE_END va afterCase mos emas"
    GERUND_FREQ = java_int(os.path.join(KDIR, "UzMorph.java"), "GERUND_FREQ")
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

    def follows(prev, suf):
        """UzMorph.follows: ravishdosh (-ib/-b), -moqda, sifatdoshdan keyingi qo'shimchalar tartibi."""
        if prev.startswith("+"):                # ravishdosh/-moqda dan keyingi qo'shimchadan keyin (chain belgilaydi)
            return suf in (AFTER_GERUND_MI if prev == "+mi" else AFTER_GERUND_END)
        if prev.startswith("!"):                # buyruq -ing/-ingiz dan keyin faqat -lar (1.8.0 T5)
            return suf in AFTER_IMPERATIVE
        if prev in ("ib", "b"):
            return suf in AFTER_GERUND
        if prev == "moqda":
            return suf in AFTER_MOQDA
        if prev in PARTICIPLE:
            return suf not in NOT_AFTER_PARTICIPLE
        if prev == "ki":                        # menikida; keldiki — oxirgi
            return suf in AFTER_KI
        if suf == "k":                          # -k faqat di/ti/sa/mi dan keyin (kettik, bormikin; kelmak — yo'q)
            return prev in BEFORE_K
        if suf == "ki" and prev in ("di", "ti"):   # keldiki, kettiki
            return True
        return not (prev in AFTER_A_DI_I and suf in NOT_AFTER_A_DI_I)   # bil+a+n, ol+di+n — yo'q

    def label(prev, x, verb):
        """UzMorph.label: yopuvchidan keyingisi "+x", fe'l zanjirida o'zakdan keyingi buyruq "!x", aks holda x."""
        if prev in ("ib", "b", "moqda"):
            return "+" + x
        return "!" + x if verb and x in IMPERATIVE_SUF and prev not in NOMINAL and not prev.startswith("+") else x

    def after_case(prev, suf):
        """UzMorph.afterCase: ot zanjirida kelishikdan keyin faqat yuklama/bog'lama (taksigani, ni+ni — yo'q)."""
        return prev not in CASE_END or suf in AFTER_CASE[prev]

    def verb_root(r):
        """UzMorph.verbRoot."""
        if len(r) < 2 or (len(r) == 2 and r not in SHORT_VERB):
            return False
        if freq.get(r + "moq", -1) >= 0:
            return True
        v = r[-1] in VOWELS
        for s in VERB_EVIDENCE:
            if (s == "adi") if v else (s == "ydi"):
                continue
            if freq.get(r + s, -1) >= 1:
                return True
        return False

    def verb_tail(w):
        """UzMorph.verbTail: lug'atda ot sifatida turgan fe'l shakli (olib, borayotgan, kelmoqda) — oxirgi qo'shimcha yoki None."""
        n = len(w)
        if n < 4:
            return None
        if w[-1] == "b":
            ib = w[-2] == "i" and w[-3] not in VOWELS
            if not ib and w[-2] not in VOWELS:
                return None
            if any(freq.get(w + s, -1) >= 1 for s in NOUN_EVIDENCE):
                return None
            if (ib and verb_root(w[:-2])) or verb_root(w[:-1]) or (ib and freq.get(w, -1) >= GERUND_FREQ):
                return "ib" if ib else "b"
            return None
        if w[-1] == "n":
            if w.endswith("yotgan"):
                return "yotgan"
            if w.endswith("digan"):
                return "digan"
            if n >= 6 and w[-3:] in ("gan", "kan", "qan") and verb_root(w[:-3]):
                return w[-3:]
            return None
        if n >= 7 and w.endswith("moqda"):
            return "moqda"
        return None

    def chain(s, prev, depth, sufs):
        """UzMorph.chain bilan bir xil qoidalar; qismlar ro'yxati yoki None. Uzun qism birinchi (ning, gan, mi — ni+ng,
        ga+n, m+i emas): Suffixes.complete birinchi qismni o'zakka UzMorph.attaches bilan tekshiradi (kitobmi ✔, m+i ✘)."""
        if not s:
            return [] if depth > 0 else None
        if depth >= 5:
            return None
        for l in range(min(7, len(s)), 0, -1):
            x = s[:l]
            if x in sufs and attaches(prev, x) and follows(prev, x) and (sufs is not NOUN or after_case(prev, x)):
                r = chain(s[l:], label(prev, x, sufs is VERB), depth + 1, sufs)
                if r is not None:
                    return [x] + r
        return None

    def noun_stem(q):
        # o'zgarmas so'z (UzMorph.INVARIANT: lekin, faqat) o'zak emas — Suffixes.complete bilan bir xil (1.8.0)
        return len(q) >= MIN_STEM_LEN and q not in INVARIANT and freq.get(q, -1) >= TABLE_STEM_FREQ

    def verb_stem(q):
        return (len(q) >= MIN_STEM_LEN or q in SHORT_VERB) and q not in INVARIANT and freq.get(q + "moq", -1) >= 0

    counts = defaultdict(int)       # (zanjir, tur) -> sanoq
    parts_of = {}
    for w, f in freq.items():
        if f < 1:
            continue
        for i in range(len(w) - 1, 1, -1):          # eng uzun o'zak birinchi
            p, rest = w[:i], w[i:]
            if p in INVARIANT:                          # uçun+dir, faqat+gina — qisqaroq o'zakka (uç+u+n+dir) tushmasin
                break
            found = None
            via = None                                  # ravishdosh o'zak (olib) orqali topildi — "ib"/"b"
            qs = [p]
            if p[-1] == "g":
                qs.append(p[:-1] + "k")
            elif p[-1] == "ğ":
                qs.append(p[:-1] + "q")
            for qi, q in enumerate(qs):
                if noun_stem(q):
                    tail = verb_tail(q)           # olib, borayotgan: qo'shimchalar fe'l shaklidan keyin (UzMorph.stemOk)
                    c = chain(rest, tail or p, 0, NOUN)
                    if c:
                        found = (c, "N")
                        via = tail if tail in ("ib", "b") and qi == 0 else None
                        break
                    if tail in ("ib", "b"):
                        c = chain(rest, tail, 0, VERB)
                        if c:
                            found = (c, "V")
                            via = tail if qi == 0 else None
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
                if via:
                    # ravishdosh o'zakdan (kelib + di) — fe'l o'zagi uchun ham (kel + ibdi): -moq lug'atdagi fe'llar to'ldiriladi
                    key = (via + rest, "V")
                    counts[key] += f
                    parts_of.setdefault(key, "+".join([via] + found[0]))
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
