#!/usr/bin/env python3
"""
O'zbekcha so'z takliflari lug'atini yaratadi (yangi alifboda).

Manbalar (ochiq, GitHub):
  1) Korpuslar (so'zlarning qanchalik ko'p ishlatilishini aniqlash uchun):
     - elmurod1202/Uzbek-Corpus-Sample — o'zbek lotin matnlar korpusi
     - elmurod1202/uzbek-sentiment-analysis — o'zbekcha ilova sharhlari (UZ_positive/negative)
     - tahrirchi/uzlib — o'zbek tili bo'yicha savollar (data/processed.csv)
  2) u2b3k/uz-hunspell — o'zbek imlo lug'ati (so'zning to'g'riligini tekshirish va qo'shimcha so'zlar)

Ishlatish:
  python3 build_dict.py <uz_UZ.dic> <chiqish.txt> <korpus1.txt> [korpus2 ...]
Chiqish: har qatorda "so'z<TAB>chastota", alifbo tartibida (kichik harf bo'yicha).
"""
import collections
import re
import subprocess
import sys
import tempfile
import os

APOS = "'`‘’ʻʼ"


def normalize(text: str) -> str:
    # o/g dan keyingi har qanday apostrof -> ʻ (oʻ, gʻ); qolganlari -> ʼ (tutuq)
    text = re.sub(r"([oOgG])[" + APOS + "]", lambda m: m.group(1) + "ʻ", text)
    return re.sub(r"[" + APOS.replace("ʻ", "") + "]", "ʼ", text)


def to_new_alphabet(w: str) -> str:
    rep = [("Oʻ", "Ö"), ("oʻ", "ö"), ("Gʻ", "Ğ"), ("gʻ", "ğ"),
           ("SH", "Ş"), ("Sh", "Ş"), ("sh", "ş"), ("CH", "Ç"), ("Ch", "Ç"), ("ch", "ç")]
    for a, b in rep:
        w = w.replace(a, b)
    return w.replace("ʼ", "'")


TOKEN = re.compile(r"[A-Za-zʻʼ]+")

# Korpus (Tatoeba tarjimalari) da haddan tashqari ko'p uchraydigan xorijiy ismlar — takliflarni buzmasligi uchun
STOP_NAMES = {"tom", "meri", "jon", "elis", "jek", "toms", "bob", "bill", "mayk", "tomda", "meriyam", "tomning", "meriga", "merini", "meridan",
              "tomga", "tomni", "tomdan", "merining", "jonning", "jonga", "jonni"}


def parse_corpus_arg(arg):
    """"fayl*30" — fayl 30 baravar og'irlik bilan va ishonchli (imlo tekshiruvisiz) hisoblanadi."""
    if "*" in arg:
        p, n = arg.rsplit("*", 1)
        return p, int(n), True
    return arg, 1, False


def main(dic, out, *corpora):
    counts = collections.Counter()
    mid = collections.Counter()        # gap o'rtasidagi shakllar (bosh harf masalasini hal qilish uchun)
    trusted = set()
    for arg in corpora:
      corpus, weight, trust = parse_corpus_arg(arg)
      with open(corpus, encoding="utf-8", errors="ignore") as f:
        for line in f:
          for sent in re.split(r"[.!?…\n\"]+", line):
            for i, t in enumerate(TOKEN.findall(normalize(sent))):
                t = t.strip("ʼ")
                if len(t) >= 2:
                    counts[t] += weight
                    if trust:
                        trusted.add(t)
                        trusted.add(t.lower())
                    if i > 0:
                        mid[t] += weight

    # Imlo lug'ati bo'yicha tekshirish (hunspell)
    uniq = sorted(set(counts) | {t.lower() for t in counts})
    base = os.path.splitext(dic)[0]
    with tempfile.NamedTemporaryFile("w", encoding="utf-8", delete=False, suffix=".txt") as tf:
        tf.write("\n".join(uniq))
        tmp = tf.name
    bad = set(subprocess.run(["hunspell", "-d", base, "-l", "-i", "utf-8", tmp],
                             capture_output=True, text=True, encoding="utf-8").stdout.split()) - trusted
    os.unlink(tmp)

    # Kichik harfli kalit bo'yicha jamlash; ko'proq bosh harf bilan yozilgan bo'lsa (ism, shahar) — shunday saqlanadi
    by_key = {}
    for t, c in counts.items():
        if t in bad and t.lower() in bad:
            continue
        k = t.lower()
        e = by_key.setdefault(k, {"n": 0, "mid": collections.Counter()})
        e["n"] += c
        e["mid"][t] += mid[t]

    words = {}
    for k, e in by_key.items():
        if k in STOP_NAMES:
            continue
        cap = k[0].upper() + k[1:]
        lower_mid, cap_mid = e["mid"].get(k, 0), e["mid"].get(cap, 0)
        if lower_mid or cap_mid:
            form = cap if cap_mid > 2 * lower_mid else k   # gap o'rtasida ham bosh harf bilan — atoqli ot
        else:
            form = k if k not in bad else cap            # faqat gap boshida uchragan: imlo lug'ati hal qiladi
        words[form] = e["n"]

    # Imlo lug'atidagi asos so'zlar (korpusda uchramaganlari ham) — kam chastota bilan
    have = {w.lower() for w in words}
    with open(dic, encoding="utf-8") as f:
        next(f)
        for line in f:
            w = normalize(line.split("/")[0].strip())
            if len(w) >= 3 and TOKEN.fullmatch(w) and w.lower() not in have:
                words[w] = 0
                have.add(w.lower())

    rows = []
    for w, n in words.items():
        nw = to_new_alphabet(w)
        if len(nw) < 2 or not re.fullmatch(r"[A-Za-zÖöĞğŞşÇç']+", nw):
            continue
        rows.append((nw, n))
    rows.sort(key=lambda r: (r[0].lower(), -r[1]))
    seen, final = set(), []
    for w, n in rows:
        if w.lower() in seen:
            continue
        seen.add(w.lower())
        final.append((w, n))

    with open(out, "w", encoding="utf-8") as f:
        for w, n in final:
            f.write(f"{w}\t{n}\n")
    in_corpus = sum(1 for _, n in final if n > 0)
    print(f"so'zlar: {len(final)} (korpusda uchragan: {in_corpus}, imlo lug'atidan: {len(final) - in_corpus})")
    print("eng ko'p ishlatiladigan 40 ta:", " ".join(w for w, _ in sorted(final, key=lambda r: -r[1])[:40]))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], *sys.argv[3:])
