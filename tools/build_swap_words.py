#!/usr/bin/env python3
"""
Noto'g'ri joylashuvda yozilgan so'z (1.6.0 F2, LayoutSwap): har til uchun eng ko'p ishlatiladigan so'zlarning kichik to'plami.
Faol til paketi xotirada yagona (D-026) — boshqa tildagi so'zni tanish uchun to'liq lug'at emas, shu ro'yxat yuklanadi
(ilovada 64-bit xesh massivi, ~120 KB). `ghbdtn` → привет, `ыфдщь` → salom.

Manba — faqat bizning lug'atlar (app/src/main/assets/<til>_words.txt: "so'z<TAB>chastota"), yangi yuklash yo'q; litsenziya
lug'atnikidan o'zgarmaydi (D-024). Foydalanuvchi matni ishlatilmaydi.

Qoidalar: chastota bo'yicha top 15 000 (uz — 22 000, pastda TOP), kamida 3 harf, faqat harf va apostrof (raqam, chiziqcha — yo'q); shu tilning
qo'pol so'zlar filtri (<til>_blocklist.txt xeshlari, Blocklist.isBlocked bilan bir xil) tushganlar chiqariladi — boshqa tilning
filtri ilovada xotirada bo'lmaydi. Kalit = Lang.<til>.canonical (kichik harf, ё → е, ' apostrof; uz — yangi alifbo).
Bir xil kalitli shakllardan (Toşkent / toşkent) chastotasi kattasi qoladi.

  python3 tools/build_swap_words.py app/src/main/assets/

Chiqish: swap_uz.txt, swap_uzc.txt, swap_ru.txt, swap_en.txt (UTF-8):
  # sarlavha (manba fayl + SHA-256)
  <umumiy prefiks uzunligi><qolgan qism><belgi>
Qatorlar kalit bo'yicha tartiblangan (Java String.compareTo); oldingi kalit bilan umumiy boshi takrorlanmaydi (front coding).
Belgi — oxirgi belgi: '0'..'9' — chastota darajasi (0 — eng ko'p ishlatiladigan 1500 so'z ...), 'A'..'J' — xuddi shu, lekin
lug'atdagi shakli bosh harf bilan (atoqli ot: Toşkent, Москва). Masalan: "0привет0" = привет (daraja 0), keyingi qator
"6ствие4" = приветствие (daraja 4).
"""
import hashlib
import os
import re
import sys

# uz — 22 000: agglyutinativ, 15 000 so'z Leipzig so'zlarining atigi 66% ini qamraydi (SwapEval: R 79.7% → 83.4%, docs/TESTING.md);
# fayl 124 KB (≤ 150), xotira 22 000 × 8 = 172 KB (< 200); APK siqilgan jami ≤ 220 KB
TOP = {"uz": 22000, "uzc": 15000, "ru": 15000, "en": 15000}
MIN_LETTERS = 3
LANGS = {"uz": "blocklist.txt", "uzc": "uzc_blocklist.txt", "ru": "ru_blocklist.txt", "en": "en_blocklist.txt"}
SALT = "ya1:"
APOS = "'`‘’ʻʼ"


def norm(w):
    """Suggester.norm: kichik harf, ё → е, apostrof turlari → '."""
    out = []
    for c in w:
        if c in APOS:
            out.append("'")
        elif c in "ёЁ":
            out.append("е")
        else:
            out.append(c.lower())
    return "".join(out)


def engine_convert(s):
    """Engine.convertText: chapdan o'ngga, juftlik bo'yicha (sh → ş, ch → ç, o' → ö, g' → ğ)."""
    out, i = [], 0
    while i < len(s):
        if i + 1 < len(s):
            a, b = s[i], s[i + 1]
            r = None
            if b in "hH":
                r = {"s": "ş", "c": "ç"}.get(a)
            elif b in APOS:
                r = {"o": "ö", "g": "ğ"}.get(a)
            if r:
                out.append(r)
                i += 2
                continue
        out.append(s[i])
        i += 1
    return "".join(out)


def canonical(lang, w):
    """Lang.canonical: uz — kichik harf + eski alifbo yangisiga; hammasi — Suggester.norm."""
    if lang == "uz":
        w = engine_convert(w.lower())
    return norm(w)


def trim_apos(w):
    a, b = 0, len(w)
    while a < b and norm(w[a]) == "'":
        a += 1
    while b > a and norm(w[b - 1]) == "'":
        b -= 1
    return w[a:b]


def h(w):
    return hashlib.sha1((SALT + w).encode("utf-8")).hexdigest()[:16]


def load_block(path):
    pre, ex = set(), set()
    for line in open(path, encoding="utf-8"):
        line = line.strip()
        if len(line) < 3:
            continue
        (pre if line[0] == "p" else ex if line[0] == "e" else set()).add(line[2:].strip())
    return pre, ex


def blocked(lang, w, block):
    pre, ex = block
    w = canonical(lang, trim_apos(w))
    if not w:
        return False
    if h(w) in ex:
        return True
    return any(h(w[:n]) in pre for n in range(3, len(w) + 1))


def sha256(path):
    with open(path, "rb") as f:
        return hashlib.sha256(f.read()).hexdigest()


WORD = re.compile(r"^[^\W\d_]+(?:['’ʼ][^\W\d_]+)*$")


def build(assets, lang):
    src = os.path.join(assets, f"{lang}_words.txt")
    block = load_block(os.path.join(assets, LANGS[lang]))
    rows = []
    for line in open(src, encoding="utf-8"):
        parts = line.rstrip("\n").split("\t")
        if len(parts) < 2:
            continue
        w, f = parts[0], int(parts[1] or 0)
        if not WORD.match(w) or sum(c.isalpha() for c in w) < MIN_LETTERS:
            continue
        rows.append((-f, w))
    rows.sort()
    seen, top, dropped = set(), [], 0
    for _, w in rows:
        k = canonical(lang, w)
        if k in seen:
            continue
        if blocked(lang, w, block):
            dropped += 1
            continue
        seen.add(k)
        top.append((k, w[0].isupper()))
        if len(top) >= TOP[lang]:
            break
    ranked = [(k, cap, i * 10 // len(top)) for i, (k, cap) in enumerate(top)]
    ranked.sort(key=lambda t: t[0])         # Python kod nuqtalari tartibi = Java UTF-16 (BMP harflari)
    out = os.path.join(assets, f"swap_{lang}.txt")
    prev = ""
    with open(out, "w", encoding="utf-8", newline="\n") as fo:
        fo.write(f"# LayoutSwap so'zlari — tools/build_swap_words.py; manba: {lang}_words.txt sha256={sha256(src)}; "
                 f"top {len(top)}, ≥ {MIN_LETTERS} harf, {LANGS[lang]} bo'yicha {dropped} ta qo'pol so'z chiqarilgan\n")
        fo.write("# format: <umumiy prefiks><qolgan qism><daraja 0-9 | A-J — bosh harfli>\n")
        for k, cap, tier in ranked:
            n = 0
            while n < min(len(k), len(prev)) and k[n] == prev[n]:
                n += 1
            fo.write(f"{n}{k[n:]}{chr((ord('A') if cap else ord('0')) + tier)}\n")
            prev = k
    print(f"{out}: {len(top)} so'z, {os.path.getsize(out) // 1024} KB, qo'pol so'z chiqarildi: {dropped}")


def main():
    if len(sys.argv) != 2:
        print(__doc__)
        sys.exit(1)
    for lang in LANGS:
        build(sys.argv[1], lang)


if __name__ == "__main__":
    main()
