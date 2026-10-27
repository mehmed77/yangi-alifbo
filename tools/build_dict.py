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
  python3 build_dict.py --fix <eski uz_words.txt> <uz_UZ.dic> <chiqish.txt> <korpus1.txt> [korpus2 ...]
Chiqish: har qatorda "so'z<TAB>chastota", alifbo tartibida (kichik harf bo'yicha).

Tuzatishlar (2026-10-27, ikkala rejimda bir xil):
  - hunspell lug'atidagi `ь`+`ю/я/е/ё` transliteratsiya xatosi: undosh + "yy" + unli → bitta "y" (kompyyuter → kompyuter,
    intervyyu → intervyu); unlidan keyingi qo'sh "yy" (tayyor, sayyoh, muayyan) — o'zgarmaydi. Tuzatilgan lug'at nusxasi
    hunspell'ga beriladi — korpusdagi kompyuter, kompyuterim… endi "xato" deb tashlanmaydi.
  - tuslangan shakllari (-gan, -di, -ib …) lug'atda ko'p, lekin o'zi yo'q fe'llarning `-moq` shakli qo'shiladi
    (add_moq_verbs) — UzMorph/Suffixes fe'l zanjirlari "o'zak+moq lug'atda (f ≥ 1)" talab qiladi.
  - qo'lda ro'yxat (tools/extra_words_uz.txt): korpusda kam yoki hunspell tashlagan keng tarqalgan so'zlar.

--fix rejimi hunspell dasturisiz (Windows) ishlaydi: hunspell qarori eski uz_words.txt dan tiklanadi (lug'atdagi kalit — to'g'ri,
chastotasi 0 — korpus shakllari rad etilgan, bosh harfli shakl — kichik harflisi rad etilgan) va tuzatilgan "yy" o'zaklari
bilan boshlanuvchi korpus so'zlari to'g'ri deb qabul qilinadi. Tuzatishlar o'chirilsa (YA_NO_FIX=1) natija eski fayl bilan
aynan bir xil bo'lishi kerak — shu bilan tiklash to'g'riligi tekshiriladi.
"""
import collections
import io
import os
import re
import shutil
import subprocess
import sys
import tempfile

APOS = "'`‘’ʻʼ"
TOOLS = os.path.dirname(os.path.abspath(__file__))
UZMORPH = os.path.join(TOOLS, "..", "app", "src", "main", "java", "uz", "yangialifbo", "keyboard", "UzMorph.java")
EXTRA = os.path.join(TOOLS, "extra_words_uz.txt")
NO_FIX = os.environ.get("YA_NO_FIX") == "1"      # faqat tekshiruv uchun: --fix tiklashi eski faylni aynan qaytaradimi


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


# Kirill ь + ю/я/е/ё hunspell lug'atida "yy" bo'lib qolgan: undoshdan keyin bitta y (компьютер → kompyuter)
YY = re.compile(r"(?<=[bcdfghjklmnpqrstvxzBCDFGHJKLMNPQRSTVXZ])yy(?=[aeiouAEIOU])")


def fix_yy(w: str) -> str:
    return w if NO_FIX else YY.sub("y", w)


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


def count_corpora(corpora):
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
    return counts, mid, trusted


def dic_words(dic):
    """hunspell .dic dagi so'zlar ("yy" tuzatilgan), asl tartibda: (so'z, qatorning qolgan qismi)."""
    with open(dic, encoding="utf-8") as f:
        next(f)
        for line in f:
            head, sep, rest = line.rstrip("\n").partition("/")
            yield fix_yy(head.strip()), sep + rest


def hunspell_bad(dic, counts, trusted):
    """Imlo lug'ati bo'yicha tekshirish (hunspell) — tuzatilgan .dic nusxasi bilan."""
    uniq = sorted(set(counts) | {t.lower() for t in counts})
    tmpdir = tempfile.mkdtemp()
    try:
        base = os.path.join(tmpdir, "uz")
        shutil.copy(os.path.splitext(dic)[0] + ".aff", base + ".aff")
        lines = [w + rest for w, rest in dic_words(dic)]
        with open(base + ".dic", "w", encoding="utf-8") as f:
            f.write("%d\n%s\n" % (len(lines), "\n".join(lines)))
        tmp = os.path.join(tmpdir, "words.txt")
        with open(tmp, "w", encoding="utf-8") as tf:
            tf.write("\n".join(uniq))
        out = subprocess.run(["hunspell", "-d", base, "-l", "-i", "utf-8", tmp],
                             capture_output=True, text=True, encoding="utf-8").stdout
    finally:
        shutil.rmtree(tmpdir, ignore_errors=True)
    return set(out.split()) - trusted


def key_of(t):
    """Korpus so'zining lug'atdagi kaliti (yangi alifbo, kichik harf)."""
    return to_new_alphabet(t.lower()).lower()


def existing_bad(old_words, dic, counts, trusted):
    """--fix: hunspell qarorini eski lug'atdan tiklash (hunspell dasturisiz)."""
    form, freq = {}, {}
    with open(old_words, encoding="utf-8") as f:
        for line in f:
            w, n = line.rstrip("\n").split("\t")
            form[w.lower()] = w
            freq[w.lower()] = int(n)
    # "yy" tuzatilgan lug'at o'zaklari: ulardan boshlanuvchi korpus so'zlarini tuzatilgan hunspell qabul qilardi
    fixed = set()
    if not NO_FIX:
        with open(dic, encoding="utf-8") as f:
            next(f)
            for line in f:
                w = line.split("/")[0].strip()
                if YY.search(w):
                    k = key_of(normalize(YY.sub("y", w)))
                    if len(k) >= 5:
                        fixed.add(k)
    bad = set()
    for t in set(counts) | {t.lower() for t in counts}:
        if t in trusted:
            continue
        k = key_of(t)
        w = form.get(k)
        if w is None:
            if not any(k.startswith(s) for s in fixed):
                bad.add(t)
        elif freq[k] == 0:
            bad.add(t)                    # korpusda bor, lug'atda 0 — hunspell rad etgan
        elif w != w.lower() and t == t.lower():
            bad.add(t)                    # lug'atda bosh harf bilan — kichik harflisi rad etilgan
    return bad


def assemble(counts, mid, bad, dic):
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
    for w, _ in dic_words(dic):
        w = normalize(w)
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
    return final


# ---- -moq fe'llar -------------------------------------------------------------------------------------------------
VOWELS = "aeiouö"
# Fe'l ekanini ko'rsatuvchi shakllar (o'zak + qo'shimcha), o'zak oxiri bo'yicha. -gan (k → -kan, q → -qan) va -di — majburiy.
EV_CONS = ("di ib iş may madi maydi adi ayapti sa moqda moqçi dim ding dik aman asiz ing mang mas ilgan indi").split()
EV_VOW = ("di b ş may madi maydi ydi yapti sa moqda moqçi dim ding dik man siz ng mang mas ylik").split()
EV_GAN = ("", "i", "ini", "man", "lar", "da")      # -gan, -gani, -ganini …
MOQ_MIN_SUM = 20      # dalil shakllari chastotasi yig'indisi (ROADMAP: ≥ 50 — 124 fe'l; 20 — qo'lda ko'rilgan, yolg'on yo'q)
MOQ_MIN_FORMS = 4     # kamida shuncha xil shakl (-gan va -di ham kiradi)
MOQ_SHARE = 200       # qo'shilgan -moq chastotasi = yig'indi / 200 (mavjud -moq larning mediani ~1/150), kamida 1


def short_verbs():
    """UzMorph.SHORT_VERB — ikki harfli fe'l o'zaklari (bitta manba, Python'da takrorlanmaydi)."""
    src = io.open(UZMORPH, encoding="utf-8").read()
    return set(re.search(r'SHORT_VERB\s*=\s*set\("([^"]*)"\)', src).group(1).split())


def gan_form(s):
    return s + ("kan" if s[-1] == "k" else "qan" if s[-1] == "q" else "gan")


def add_moq_verbs(final, log=None):
    """Tuslangan shakllari lug'atda bo'lgan fe'llarga o'zak+moq qo'shadi (bor, lekin 0 bo'lsa — chastota beradi).

    Qoida: -gan (k/q dan keyin -kan/-qan) va -di shakllari bor, kamida MOQ_MIN_FORMS xil dalil shakli (chastota > 0),
    yig'indisi ≥ MOQ_MIN_SUM; o'zak ≥ 3 harf yoki UzMorph.SHORT_VERB. Inkor (ol+ma+gan → "olma") va -ar sifatdoshi
    (böl+ar+kan, -gan yo'q) olinmaydi. Chastota = yig'indi // MOQ_SHARE, kamida 1 (UzMorph f ≥ 1 talab qiladi).
    """
    if NO_FIX:
        return final, []
    short = short_verbs()
    freq = {}
    for w, n in final:
        freq[w.lower()] = n
    stems = set()
    for k in freq:
        if len(k) > 3 and k[-3:] in ("gan", "kan", "qan"):
            stems.add(k[:-3])
    added = {}
    for s in stems:
        if (len(s) < 3 and s not in short) or freq.get(s + "moq", -1) > 0 or freq.get(gan_form(s), 0) <= 0:
            continue
        if s.endswith("ma") and (freq.get(gan_form(s[:-2]), 0) > 0 or s[:-2] + "moq" in freq):
            continue                                     # inkor shakli: olmagan = ol + ma + gan, istamagan = ista + ma + gan
        ev = {}
        for x in (EV_VOW if s[-1] in VOWELS else EV_CONS):
            if freq.get(s + x, 0) > 0:
                ev[s + x] = freq[s + x]
        for x in EV_GAN:
            if freq.get(gan_form(s) + x, 0) > 0:
                ev[gan_form(s) + x] = freq[gan_form(s) + x]
        if s + "di" not in ev or len(ev) < MOQ_MIN_FORMS:
            continue
        total = sum(ev.values())
        if total >= MOQ_MIN_SUM:
            added[s + "moq"] = max(1, total // MOQ_SHARE)
    out, raised = [], []
    for w, n in final:
        if w.lower() in added:
            raised.append(w)
            n = added.pop(w.lower())
        out.append((w, n))
    new = sorted(added)
    out.extend(added.items())
    out.sort(key=lambda r: (r[0].lower(), -r[1]))
    if log is not None:
        log.extend(new)
    print(f"-moq fe'llar: {len(new)} qo'shildi, {len(raised)} tasining chastotasi 0 → ≥ 1")
    return out, new


def yy_case(final, dic):
    """"yy" tuzatilgan imlo lug'ati so'zi: bosh harf korpusdagi gap boshidan emas, lug'at yozuvidan (linguist 2026-10-27:
    Fortepyano → fortepyano, reykyavik → Reykyavik)."""
    if NO_FIX:
        return final
    form = {}
    with open(dic, encoding="utf-8") as f:
        next(f)
        for line in f:
            w = line.split("/")[0].strip()
            if YY.search(w):
                nw = to_new_alphabet(normalize(YY.sub("y", w)))
                form[nw.lower()] = nw
    return [(form.get(w.lower(), w), n) for w, n in final]


def add_extra(final):
    """tools/extra_words_uz.txt: "so'z<TAB>chastota" — lug'atda yo'q bo'lsa qo'shiladi, bor bo'lsa chastota ko'tariladi."""
    if NO_FIX or not os.path.exists(EXTRA):
        return final
    extra = {}
    with open(EXTRA, encoding="utf-8") as f:
        for line in f:
            line = line.split("#", 1)[0].strip()
            if line:
                w, n = line.split()
                extra[w.lower()] = (w, int(n))
    out = []
    for w, n in final:
        e = extra.pop(w.lower(), None)
        out.append((e[0], max(n, e[1])) if e else (w, n))
    out.extend(extra.values())
    out.sort(key=lambda r: (r[0].lower(), -r[1]))
    return out


def write(out, final):
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        for w, n in final:
            f.write(f"{w}\t{n}\n")
    in_corpus = sum(1 for _, n in final if n > 0)
    print(f"so'zlar: {len(final)} (korpusda uchragan: {in_corpus}, imlo lug'atidan: {len(final) - in_corpus})")
    print("eng ko'p ishlatiladigan 40 ta:", " ".join(w for w, _ in sorted(final, key=lambda r: -r[1])[:40]))


def main(dic, out, *corpora, old_words=None):
    counts, mid, trusted = count_corpora(corpora)
    bad = existing_bad(old_words, dic, counts, trusted) if old_words else hunspell_bad(dic, counts, trusted)
    final = assemble(counts, mid, bad, dic)
    if old_words:
        # tiklangan hunspell qarori katta harfli variantlarda (AFRIKA) ±1–2 farq qilishi mumkin — eski kalitlar eski
        # chastotasini saqlaydi; yangi kalitlar (kompyuter…) korpusdan sanaladi
        prev = {}
        with open(old_words, encoding="utf-8") as f:
            for line in f:
                w, n = line.rstrip("\n").split("\t")
                prev[w] = int(n)
        final = [(w, prev.get(w, n)) for w, n in final]
    final = yy_case(final, dic)
    final = add_extra(final)
    final, _ = add_moq_verbs(final)
    write(out, final)


if __name__ == "__main__":
    if sys.argv[1] == "--fix":
        main(sys.argv[3], sys.argv[4], *sys.argv[5:], old_words=sys.argv[2])
    else:
        main(sys.argv[1], sys.argv[2], *sys.argv[3:])
