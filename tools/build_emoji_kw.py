#!/usr/bin/env python3
"""
Emoji kalit so'zlari jadvalini yaratadi (takliflar qatoridagi emoji: "rahmat" -> 🙏, "yurak" -> ❤️).

Manba: Unicode CLDR common/annotations/{uz,ru,en}.xml — Unicode License v3 (erkin, atributsiya talab qilinadi:
SetupActivity "Manbalar" va docs/LANGUAGE-DATA.md). Faqat "annotations" (annotationsDerived emas).
Natija takrorlanadigan bo'lishi uchun reliz tegi va har faylning SHA-256 si qayd qilingan; mos kelmasa — to'xtaydi.
Qo'shimcha: tools/emoji_kw_extra_{uz,ru,en}.txt — o'zimiz tuzgan suhbat so'zlari (loyiha litsenziyasi), birinchi turadi.

  python3 tools/build_emoji_kw.py <cldr_annotations_dir> app/src/main/assets/emoji.txt app/src/main/assets/
  python3 tools/build_emoji_kw.py --fetch app/src/main/assets/emoji.txt app/src/main/assets/   # tools/.cache/cldr ga yuklaydi
  python3 tools/build_emoji_kw.py --pin                                                        # haqiqiy SHA-256 ni chiqaradi

Chiqish: emoji_kw_uz.txt, emoji_kw_ru.txt, emoji_kw_en.txt — "kalit<TAB>e1 e2 e3", kalit bo'yicha tartiblangan
(Java String.compareTo = UTF-16 kod birliklari tartibi). Ўзбекча (uzc) uz faylini ishlatadi (kirill so'z lotinga o'giriladi).
Kalit = Lang.<til>.canonical(so'z) bilan bir xil ko'rinish (kichik harf, ' apostrof, ё -> е, o'zbekchada yangi alifbo).
Internet faqat shu skriptga (kompyuterda) kerak — ilova o'zi hech qachon tarmoqqa chiqmaydi.
"""
import hashlib
import html
import os
import re
import sys
import urllib.request

TOOLS = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, TOOLS)
from build_dict import normalize, to_new_alphabet   # eski -> yangi alifbo (lug'at bilan bir xil qoida)

TAG = "release-48"
BASE = "https://raw.githubusercontent.com/unicode-org/cldr/" + TAG + "/common/annotations/"
# Til: SHA-256 (None — hali qayd qilinmagan, --pin bilan oling)
SOURCES = {
    "uz": "df3b04a540f41b4067e9bcff365817259838569237df6a20803592402df32463",
    "ru": "325bc6bb96aff4a5a9124a9087313669b0e88da920b84e261d61a402ea9405a8",
    "en": "8511aadd046fdba2f0ffe590266ced8bbf48175ad139b2675d85d7141057b235",
}
LICENSE = "Unicode License v3"
BLOCKLIST = {"uz": "blocklist.txt", "ru": "ru_blocklist.txt", "en": "en_blocklist.txt"}

MAX_PER_KEY = 3       # har kalitga ko'pi bilan shuncha emoji
MAX_SPREAD = 20       # shundan ko'p emojiga tegishli kalit — umumiy so'z (yuz, qöl, odam), tashlanadi
MAX_BYTES = 150 * 1024
COMMON_TOP = 300      # lug'atning eng chastotali shuncha so'zi — faqat qo'lda tuzilgan ro'yxatdan emoji oladi
COMMON_SOFT = 3000    # keyingi chastotali so'zlar — CLDR emojisi faqat so'z emojining o'z nomi (tts) bo'lsa (olov 🔥, baliq 🐟)
WORDS = {"uz": "uz_words.txt", "ru": "ru_words.txt", "en": "en_words.txt"}

# Taklif qilinmaydigan emojilar (nomaqbul ishora)
EXCLUDE = {"🖕", "🫦"}   # 🫦 — CLDR uni asabiy/taşvişli ga ham beradi (noo'rin)

# Umumiy so'zlar: emoji taklifi ularga chiqmasin (yozuvni bezovta qiladi). Yangi alifboda / kanonik ko'rinishda.
STOP = {
    "uz": set("""va bu ha yöq bir uçun bilan ham men sen u biz siz ular da ga ni ning dan emas bor edi ekan
        katta kiçik yangi eski oq qora rang belgi odam yuz qöl erkak ayol kişi tomon yoki lekin endi yana
        nima kim qanday qaysi shu öşa hamma har hech juda eng ikki uç tört beş ön yuqori past ust ost orqa
        old içida tugma son harf öng çap yarim tönka ahmoq""".split()),
    "ru": set("""и в не на с что а по к но у из за от о это как же для до мы ты он она они вы да нет или
        бы ли так вот все всё еще ещё уже тоже только был была было были есть будет мне меня тебя его ее её
        их нас вас знак человек мужчина женщина лицо рука большой маленький белый черный чёрный цвет
        кнопка буква цифра левый правый верх низ""".split()),
    "en": set("""the a an and or of to in on at for with by from is are was be it this that as not no yes
        but so if up down out off over man woman person people face hand sign symbol button letter
        number white black large small big little left right top bottom""".split()),
}

ANNOT = re.compile(r'<annotation cp="([^"]+)"( type="tts")?>([^<]*)</annotation>')
SPLIT = re.compile(r"[^\w']+")


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def fetch(cache, pin=False):
    """CLDR fayllarini keshga yuklaydi (bor bo'lsa qayta yuklamaydi) va xeshini tekshiradi."""
    os.makedirs(cache, exist_ok=True)
    for lang, want in SOURCES.items():
        path = os.path.join(cache, lang + ".xml")
        if not os.path.exists(path):
            print("yuklanmoqda:", BASE + lang + ".xml")
            with urllib.request.urlopen(BASE + lang + ".xml") as r, open(path + ".tmp", "wb") as f:
                f.write(r.read())
            os.replace(path + ".tmp", path)
        if pin:
            print('%s: "%s"' % (lang, sha256(path)))
    return cache


def check(cldr_dir):
    for lang, want in SOURCES.items():
        got = sha256(os.path.join(cldr_dir, lang + ".xml"))
        if want is None:
            sys.exit("%s.xml: SHA-256 qayd qilinmagan — avval --pin bilan oling va SOURCES ga yozing" % lang)
        if got != want:
            sys.exit("%s.xml: SHA-256 mos emas!\n  kutilgan %s\n  topilgan %s\n(manba o'zgargan — tekshiring)" % (lang, want, got))


def canonical(lang, w):
    """Java Lang.canonical bilan bir xil: kichik harf, apostroflar -> ', ё -> е; o'zbekchada eski alifbo -> yangi."""
    w = w.lower()
    if lang == "uz":
        w = to_new_alphabet(normalize(w))
    w = re.sub(r"[`‘’ʻʼ]", "'", w).replace("ё", "е")
    return w


def words(lang, text):
    """Kalit so'z (yoki ko'p so'zli ibora) -> alohida so'zlar (canonical). < 2 harf va raqamli — yo'q."""
    out = []
    for raw in SPLIT.split(canonical(lang, text)):
        w = raw.strip("'")
        if len(w) < 2 or any(ch.isdigit() or ch == "_" for ch in w):
            continue
        out.append(w)
    return out


def bare(e):
    return e.replace("️", "")


def load_emoji(path):
    """emoji.txt: tartib (indeks) va FE0F'siz ko'rinish -> to'liq (fully-qualified) emoji."""
    order, full = {}, {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            if line.startswith("#") or line.startswith("@"):
                continue
            for e in line.split():
                order.setdefault(e, len(order))
                full.setdefault(bare(e), e)
    return order, full


def load_blocklist(path):
    exact, prefix = set(), set()
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if len(line) < 3:
                continue
            (prefix if line[0] == "p" else exact).add(line[2:].strip())
    return exact, prefix


def blocked(w, exact, prefix):
    """Blocklist.isBlocked bilan bir xil (tuzlangan SHA-1 boshi; prefiks — kamida 3 harf)."""
    h = lambda s: hashlib.sha1(("ya1:" + s).encode("utf-8")).hexdigest()[:16]
    if h(w) in exact:
        return True
    return any(h(w[:n]) in prefix for n in range(3, len(w) + 1))


def load_common(path, lang, n=COMMON_SOFT):
    """Lug'atdagi eng ko'p ishlatiladigan n ta so'z (canonical) -> o'rni (0 — eng ko'p). Ularga CLDR emojisi cheklanadi."""
    rows = []
    with open(path, encoding="utf-8") as f:
        for line in f:
            w, _, freq = line.rstrip("\n").partition("\t")
            if freq.isdigit():
                rows.append((-int(freq), canonical(lang, w)))
    rows.sort()
    common = {}
    for i, (_, w) in enumerate(rows[:n]):
        common.setdefault(w, i)
    return common


def build(lang, xml, extra, order, full, block, common):
    """{kalit: [emoji, ...]} — tartib: extra -> tts nomi kalitga teng -> tts nomida bor -> emoji.txt tartibi."""
    cldr = {}            # kalit -> {emoji: rank}
    alone = set()        # yolg'iz kalit so'z yoki tts nomining o'zi bo'lgan so'zlar
    with open(xml, encoding="utf-8") as f:
        text = f.read()
    for cp, tts, body in ANNOT.findall(text):
        e = full.get(bare(html.unescape(cp)))
        if e is None or e in EXCLUDE:
            continue                     # faqat emoji.txt dagilar (Unicode 15, D-017)
        body = html.unescape(body)
        parts = [body] if tts else body.split("|")
        for part in parts:
            ws = words(lang, part)
            for w in ws:
                # 1 — tts nomining o'zi; 2 — tts nomidagi so'z ("bir stakan sut" -> sut: 🥛, 🐄 emas);
                # 3 — yolg'iz kalit so'z; 4 — ko'p so'zli kalit iboradagi so'z
                if tts:
                    rank = 1 if len(ws) == 1 else 2
                else:
                    rank = 3 if len(ws) == 1 else 4
                if len(ws) == 1:
                    alone.add(w)
                d = cldr.setdefault(w, {})
                d[e] = min(d.get(e, 9), rank)
    table = {}
    for w, d in cldr.items():
        if len(d) > MAX_SPREAD or w in STOP[lang]:
            continue
        place = common.get(w)
        if place is not None and (place < COMMON_TOP or 1 not in d.values()):
            continue                     # tez-tez yoziladigan so'z: faqat aniq nom (tts) bo'lsa — yozuvni bezovta qilmasin
        # Faqat ko'p so'zli iboralar ichida uchragan so'z ("qolgan", "holda", "sifatida") — tasodifiy, tashlanadi
        if w not in alone:
            continue
        table[w] = sorted(d, key=lambda e: (d[e], order[e]))
    # Qo'lda tuzilgan ro'yxat — birinchi o'rinda (umumiylik va stop-ro'yxat qo'llanmaydi).
    #   "kalit e1 e2"  — e1, e2 birinchi turadi (CLDR emojilari ulardan keyin)
    #   "kalit -"      — kalit butunlay o'chadi (umumiy so'z yoki CLDR imlo xatosi)
    #   "kalit -e1"    — shu emoji kalitdan olib tashlanadi (bir qatorda qo'shish bilan birga ham: "yoğ 🧈 -🐖")
    n_extra = 0
    if os.path.exists(extra):
        with open(extra, encoding="utf-8") as f:
            for no, line in enumerate(f, 1):
                line = line.strip()
                if not line or line.startswith("#"):
                    continue
                parts = line.split()
                ws = words(lang, parts[0])
                if len(ws) != 1 or ws[0] != canonical(lang, parts[0]).strip("'"):
                    sys.exit("%s:%d: kalit bitta so'z bo'lishi kerak: %r" % (extra, no, parts[0]))
                k = ws[0]
                n_extra += 1
                if parts[1:] == ["-"]:
                    table.pop(k, None)
                    continue
                own, drop = [], set()
                for e in parts[1:]:
                    neg = e.startswith("-")
                    fe = full.get(bare(e[1:] if neg else e))
                    if fe is None:
                        sys.exit("%s:%d: %s emoji.txt da yo'q" % (extra, no, e))
                    if neg:
                        drop.add(fe)
                    elif fe not in own:
                        own.append(fe)
                if not own and not drop:
                    sys.exit("%s:%d: emoji yo'q" % (extra, no))
                rest = [e for e in own + [e for e in table.get(k, []) if e not in own] if e not in drop]
                if rest:
                    table[k] = rest
                else:
                    table.pop(k, None)
    out = {}
    for w, es in table.items():
        if blocked(w, *block):
            continue                     # qo'pol so'z ochiq matnda APK'ga tushmasin
        out[w] = es[:MAX_PER_KEY]
    return out, n_extra


def utf16_key(s):
    return s.encode("utf-16-be")         # Java String.compareTo tartibi


def write(path, table, header):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(header + "\n")
        for k in sorted(table, key=utf16_key):
            f.write(k + "\t" + " ".join(table[k]) + "\n")
    size = os.path.getsize(path)
    if size > MAX_BYTES:
        sys.exit("%s: %d bayt > %d (hajm cheklovi)" % (path, size, MAX_BYTES))
    return size


def main(argv):
    if argv[:1] == ["--pin"]:
        fetch(os.path.join(TOOLS, ".cache", "cldr"), pin=True)
        return
    if len(argv) != 3:
        sys.exit("ishlatish: build_emoji_kw.py <cldr_annotations_dir | --fetch> <emoji.txt> <assets_dir>")
    cldr_dir = fetch(os.path.join(TOOLS, ".cache", "cldr")) if argv[0] == "--fetch" else argv[0]
    check(cldr_dir)
    order, full = load_emoji(argv[1])
    assets = argv[2]
    for lang in SOURCES:
        block = load_blocklist(os.path.join(assets, BLOCKLIST[lang]))
        table, n_extra = build(lang, os.path.join(cldr_dir, lang + ".xml"),
                               os.path.join(TOOLS, "emoji_kw_extra_%s.txt" % lang), order, full, block,
                               load_common(os.path.join(assets, WORDS[lang]), lang))
        header = ("# Emoji kalit so'zlari — tools/build_emoji_kw.py. Manba: Unicode CLDR %s common/annotations/%s.xml "
                  "(%s, © Unicode, Inc.), sha256 %s; qo'shimcha: tools/emoji_kw_extra_%s.txt"
                  % (TAG, lang, LICENSE, SOURCES[lang], lang))
        path = os.path.join(assets, "emoji_kw_%s.txt" % lang)
        size = write(path, table, header)
        print("%s: %d kalit (qo'lda: %d), %d bayt -> %s" % (lang, len(table), n_extra, size, path))


if __name__ == "__main__":
    main(sys.argv[1:])
