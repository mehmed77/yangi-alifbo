#!/usr/bin/env python3
"""
Harf modeli (1.5.0 F2 — ehtimoliy tegish): P(harf | so'zdagi oldingi 1–4 harf), "^" — so'z boshi.
TouchDecoder ikki tugma chegarasiga tushgan bosishni shu ehtimol bilan hal qiladi (Goodman 2002, Tantuğ 2010).

Manba — faqat bizning lug'at (app/src/main/assets/<til>_words.txt: "so'z<TAB>chastota"), yangi yuklash yo'q, litsenziya
lug'atnikidan o'zgarmaydi (uz — GPL-3.0 hunspell + korpus chastotasi). Og'irlik = korpus chastotasi (0 bo'lsa 1).
Foydalanuvchi matni hech qachon ishlatilmaydi — model APK ichida statik.

O'zbek lotin (uz): odamlar ko'pincha `sh`, `ch`, `o'`, `g'` deb yozadi (klaviatura ş ç ö ğ ga almashtiradi), shuning uchun har so'z
ikki ko'rinishda teng yarim og'irlik bilan sanaladi: yangi alifbo (töğri) va yozilish odati (to'g'ri → t o ' g ' r i).
Aks holda `s` dan keyingi `h` ehtimoli nol bo'lib, `sh` yozuvchining `h` bosishi `g`/`j` ga "tuzatilib" qolardi.

Hajm ≤ 80 KB: unigram, bigram va trigram (oldingi ≤ 2 harf) — to'liq; uzunroq kontekstlar (3–4 harf) — foydasi bo'yicha
(Stolcke 1998 ruhida: og'irlik × KL(kontekst ‖ qisqaroq kontekst) / bayt), byudjet tugaguncha. Kichik ulushlar yozilmaydi
(LetterModel ularni qisqaroq kontekstdan oladi).

  python3 tools/build_letter_lm.py <til>            # uz | uzc | ru | en (assets ichida o'qiydi va yozadi)
  python3 tools/build_letter_lm.py all

Chiqish: app/src/main/assets/<til>_letters.txt
  # manba: <til>_words.txt sha256=...
  kontekst<TAB>c:soni c:soni ...      (sonlar har kontekstda ~1000 ga (uzun kontekstda ~100 ga) keltirilgan)
Kontekstlar: "_" — unigram, "a" — bigram, "^" — so'z boshi, "ab" / "^a" — trigram, "abc", "^ab", "abcd", "^abc" — uzunroq.
"""
import hashlib
import math
import os
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(TOOLS, "..", "app", "src", "main", "assets")

# Lang.java dagi alphabet bilan bir xil (kichik harflar; ' — apostrof)
ALPHABET = {
    "uz": "abcdefghijklmnopqrstuvwxyzöğşç'",
    "uzc": "абвгдежзийклмнопрстуфхцчшъьэюяўқғҳ",
    "ru": "абвгдежзийклмнопрстуфхцчшщъыьэюя",
    "en": "abcdefghijklmnopqrstuvwxyz'",
}
MAX_BYTES = 80 * 1024
ORDER = 4              # eng uzun kontekst: oldingi 4 harf (LetterModel.ORDER bilan bir xil)
FULL = 2               # shu uzunlikkacha kontekstlar to'liq yoziladi
APOS = "`‘’ʻʼ"
GAMMA = 0.08           # LetterModel.GAMMA — foyda hisobida qisqaroq kontekst aralashmasi


def norm(w):
    """Suggester.norm bilan bir xil: apostrof turlari → ', ё → е, kichik harf."""
    out = []
    for ch in w:
        if ch in APOS:
            ch = "'"
        ch = ch.lower()
        if ch == "ё":
            ch = "е"
        out.append(ch)
    return "".join(out)


def typed_uz(w):
    """Yozilish odati: ş → sh, ç → ch, ö → o', ğ → g' (Engine teskarisi)."""
    return w.replace("ş", "sh").replace("ç", "ch").replace("ö", "o'").replace("ğ", "g'")


def count(lang):
    """tables[k] — k ta oldingi belgi konteksti ("^" ham belgi): 0 — unigram ("_"), 1 — bigram, ..., ORDER."""
    alpha = set(ALPHABET[lang])
    src = os.path.join(ASSETS, lang + "_words.txt")
    tables = [{} for _ in range(ORDER + 1)]
    with open(src, encoding="utf-8") as f:
        data = f.read()
    sha = hashlib.sha256(data.encode("utf-8")).hexdigest()
    for line in data.splitlines():
        tab = line.find("\t")
        if tab <= 0:
            continue
        w = norm(line[:tab])
        try:
            fr = int(line[tab + 1:].strip() or 0)
        except ValueError:
            fr = 0
        wgt = float(max(fr, 1))
        if lang == "uz":
            t = typed_uz(w)
            if t != w:
                count_word(w, wgt / 2, alpha, tables)
                count_word(t, wgt / 2, alpha, tables)
                continue
        count_word(w, wgt, alpha, tables)
    return sha, tables


def count_word(w, wgt, alpha, tables):
    """So'z harflari: kontekst = oldingi 1–ORDER belgi ("^" — so'z boshi). Alifbodan tashqari belgi so'zni bo'ladi."""
    hist = "^"
    for c in w:
        if c not in alpha:
            hist = "^"
            continue
        _add(tables[0], "_", c, wgt)
        for k in range(1, ORDER + 1):
            if len(hist) >= k:
                _add(tables[k], hist[-k:], c, wgt)
        hist = (hist + c)[-ORDER:]


def _add(table, ctx, c, wgt):
    d = table.setdefault(ctx, {})
    d[c] = d.get(c, 0.0) + wgt


def scaled(d, scale, min_n):
    tot = sum(d.values())
    out = []
    for c, v in d.items():
        n = int(round(v * scale / tot))
        if n >= min_n:
            out.append((c, n))
    out.sort(key=lambda x: (-x[1], x[0]))
    return out


def line_of(ctx, items):
    return ctx + "\t" + " ".join("%s:%d" % (c, n) for c, n in items)


def dist(items):
    s = float(sum(n for _, n in items))
    return {c: n / s for c, n in items}


def mix(q, lower):
    """LetterModel bilan bir xil: p = (1−γ)·q + γ·p_quyi."""
    keys = set(q) | set(lower)
    return {c: (1 - GAMMA) * q.get(c, 0.0) + GAMMA * lower.get(c, 0.0) for c in keys}


def build(lang):
    sha, tables = count(lang)
    head = ("# manba: %s_words.txt sha256=%s (tools/build_letter_lm.py; uz — yangi alifbo + sh/ch/o'/g' odati, teng yarim)"
            % (lang, sha))
    lines = [head]
    model = {}                          # kontekst → LetterModel ko'radigan taqsimot (foyda hisobi uchun)
    _, uni_items = None, scaled(tables[0]["_"], 1000, 1)
    lines.append(line_of("_", uni_items))
    model["_"] = dist(uni_items)

    def lower_of(ctx):
        for k in range(len(ctx) - 1, 0, -1):
            if ctx[-k:] in model:
                return model[ctx[-k:]]
        return model["_"]

    for k in range(1, FULL + 1):        # bigram, trigram — to'liq
        for ctx in sorted(tables[k]):
            items = scaled(tables[k][ctx], 1000, 1)
            if items:
                lines.append(line_of(ctx, items))
                model[ctx] = mix(dist(items), lower_of(ctx))
    size = sum(len(l.encode("utf-8")) + 1 for l in lines)

    # Uzun kontekstlar: qisqasidan boshlab (uzuni qisqasiga tayanadi), foyda/bayt bo'yicha
    added = {}
    for k in range(FULL + 1, ORDER + 1):
        cand = []
        for ctx, d in tables[k].items():
            items = scaled(d, 100, 2)
            if not items:
                continue
            q = mix(dist(items), lower_of(ctx))
            low = lower_of(ctx)
            kl = sum(p * math.log(p / max(low.get(c, 0.0), 1e-6)) for c, p in q.items() if p > 0)
            l = line_of(ctx, items)
            gain = sum(d.values()) * kl / (len(l.encode("utf-8")) + 1)
            cand.append((gain, ctx, l, q))
        cand.sort(key=lambda x: -x[0])
        # byudjet: 4-harfli kontekstlarga ham joy qolsin — har daraja qolgan joyning yarmi (oxirgisi — hammasi)
        budget = (MAX_BYTES - size) // (2 if k < ORDER else 1)
        used = 0
        n = 0
        for gain, ctx, l, q in cand:
            b = len(l.encode("utf-8")) + 1
            if used + b > budget:
                continue
            lines.append(l)
            model[ctx] = q
            used += b
            n += 1
        size += used
        added[k] = (n, len(cand))
    text = "\n".join(lines) + "\n"
    assert len(text.encode("utf-8")) <= MAX_BYTES
    out = os.path.join(ASSETS, lang + "_letters.txt")
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    print("%s_letters.txt: %d bayt, %d kontekst; uzun: %s" % (lang, len(text.encode("utf-8")), len(lines) - 1,
          ", ".join("%d-harf %d/%d" % (k, a, b) for k, (a, b) in sorted(added.items()))))


if __name__ == "__main__":
    if len(sys.argv) != 2 or (sys.argv[1] not in ALPHABET and sys.argv[1] != "all"):
        sys.exit(__doc__)
    for l in (ALPHABET if sys.argv[1] == "all" else [sys.argv[1]]):
        build(l)
