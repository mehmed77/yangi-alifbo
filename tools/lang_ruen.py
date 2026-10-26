#!/usr/bin/env python3
"""
Rus va ingliz til paketlari (tools/build_lang.py ru|en chaqiradi). Manbalar va litsenziyalar — D-024.

  Lug'at:   wordfreq large_<til> (CC BY-SA 4.0) — eng ko'p ishlatiladigan TOP_WORDS so'z.
  N-gram:   OPUS OpenSubtitles v2024 (fayl boshidagi 40 MB, suhbat) + Tatoeba ×3 (kundalik gaplar) +
            tools/seed_<til>.txt ×SEED_WEIGHT (eng ko'p yoziladigan suhbat iboralari — o'zbekchadagi seed_phrases kabi).
            APK'ga faqat so'z juftlari/uchliklari sanog'i tushadi, gaplar emas.
  Qo'pol:   LDNOOBW (CC BY 4.0) + ru uchun tools/blocklist_ru_src.txt (o'zaklar) — faqat xesh.

Ko'rinish qoidalari: ru — ё/е bitta kalit (Suggester.norm), lug'atda ё shakli ("ещё"), ma'nosi farq qiladigan juftlardan
tashqari (все/всё); en — "I", "I'm", "I'll", "I've", "I'd" doim katta harf.
"""
import bz2
import collections
import gzip
import hashlib
import re
import struct
import sys
import zlib

SALT = "ya1:"
TOP_WORDS = 80000
OLD = __import__("os").environ.get("YA_NGRAM_OLD") == "1"   # 1.4.0 formati (8 davom, =N siz) — faqat oflayn baholash
TOP_NEXT = 8
TOP_NEXT_DENSE = 8 if OLD else 16   # eng chastotali DENSE_CONTEXTS kontekstda (kontekstli to'ldirish, 1.5.0 F3)
DENSE_CONTEXTS = 5000
# Tatoeba gap raqami shunga bo'linsa — n-gramga kirmaydi: o'qitishda ko'rilmagan matn (tests/PredictEval, 2%)
HOLDOUT = int(__import__("os").environ.get("YA_HOLDOUT", "50"))   # 0 — ajratilmaydi (1.4.0 ni qayta hosil qilish)
MIN_COUNT = 2
MAX_CONTEXTS = 30000
MAX_LEN = 24
PRUNE_EVERY = 300000     # shuncha gapdan keyin bir marta uchragan juftliklar tashlanadi (xotira)
# Suhbat iboralari og'irligi korpus hajmiga mos (3–4 mln gap): ×30 da ular sezilmasdi — "как" → ты/вы/я (film dialoglari),
# chatda esa "как дела" eng ko'p yoziladi. Har ibora ≈ 0,1% korpus massasi.
SEED_WEIGHT = 3000
APOS = "'`‘’ʻʼ"

LANGS = {
    "ru": {
        "word": re.compile(r"^[а-яё]+$"),
        "token": re.compile(r"[А-ЯЁа-яё]+"),
        "singles": set("авиккосуя"),
        # ё ma'noni o'zgartiradigan juftlar — е shakli qoladi (все ≠ всё)
        "keep_e": {"все", "всем", "чем", "жены", "сестры", "небо", "узнаем", "осел", "мел", "лежа", "совершенный"},
    },
    "en": {
        "word": re.compile(r"^[a-z]+(?:'[a-z]+)?$"),
        "token": re.compile(r"[A-Za-z]+(?:['’][A-Za-z]+)?"),
        "singles": set("ai"),
        "keep_e": set(),
    },
}
EN_CAPS = {"i": "I", "i'm": "I'm", "i'll": "I'll", "i've": "I've", "i'd": "I'd"}
SENT_SPLIT = re.compile(r"[.!?…\n]+")
CLAUSE_SPLIT = re.compile(r"[,;:()\[\]\"«»“”„—–]+|\s-\s")


def norm(w):
    """Suggester.norm: kichik harf, ё → е, apostrof turlari → '."""
    w = w.lower().replace("ё", "е")
    for a in APOS[1:]:
        w = w.replace(a, "'")
    return w


# ---------- msgpack (wordfreq ma'lumot formati) — kichik dekoder, tashqi kutubxonasiz ----------
def unpack(b, i=0):
    t = b[i]
    if t <= 0x7f: return t, i + 1
    if 0x80 <= t <= 0x8f: return _map(b, i + 1, t & 0x0f)
    if 0x90 <= t <= 0x9f: return _arr(b, i + 1, t & 0x0f)
    if 0xa0 <= t <= 0xbf: n = t & 0x1f; return b[i + 1:i + 1 + n].decode("utf-8"), i + 1 + n
    if t == 0xc0: return None, i + 1
    if t == 0xc2: return False, i + 1
    if t == 0xc3: return True, i + 1
    if t == 0xcc: return b[i + 1], i + 2
    if t == 0xcd: return struct.unpack(">H", b[i + 1:i + 3])[0], i + 3
    if t == 0xce: return struct.unpack(">I", b[i + 1:i + 5])[0], i + 5
    if t == 0xcb: return struct.unpack(">d", b[i + 1:i + 9])[0], i + 9
    if t == 0xd9: n = b[i + 1]; return b[i + 2:i + 2 + n].decode("utf-8"), i + 2 + n
    if t == 0xda: n = struct.unpack(">H", b[i + 1:i + 3])[0]; return b[i + 3:i + 3 + n].decode("utf-8"), i + 3 + n
    if t == 0xdc: return _arr(b, i + 3, struct.unpack(">H", b[i + 1:i + 3])[0])
    if t == 0xdd: return _arr(b, i + 5, struct.unpack(">I", b[i + 1:i + 5])[0])
    if t == 0xde: return _map(b, i + 3, struct.unpack(">H", b[i + 1:i + 3])[0])
    if t >= 0xe0: return t - 256, i + 1
    raise ValueError("msgpack: noma'lum tur %x" % t)


def _arr(b, i, n):
    out = []
    for _ in range(n):
        v, i = unpack(b, i)
        out.append(v)
    return out, i


def _map(b, i, n):
    out = {}
    for _ in range(n):
        k, i = unpack(b, i)
        v, i = unpack(b, i)
        out[k] = v
    return out, i


def wordfreq_words(path):
    """cBpack: [sarlavha, bucket0, bucket1, ...] — i-bucketdagi so'zlar chastotasi ≈ 10^(-i/100)."""
    data, _ = unpack(gzip.open(path, "rb").read())
    for i, bucket in enumerate(data[1:]):
        f = max(1, int(round(1e9 * 10 ** (-i / 100.0))))
        for w in bucket:
            yield w, f


# ---------- lug'at ----------
def build_words(lang, wf_path):
    cfg = LANGS[lang]
    groups = collections.OrderedDict()           # norm kalit → {shakl: chastota}
    for w, f in wordfreq_words(wf_path):
        w = w.replace("’", "'")
        if not cfg["word"].match(w) or len(w) > MAX_LEN:
            continue
        if len(w) == 1 and w not in cfg["singles"]:
            continue
        k = norm(w)
        if k not in groups and len(groups) >= TOP_WORDS:
            break                                 # chastota bo'yicha tartiblangan — qolgani kamroq
        g = groups.setdefault(k, {})
        g[w] = g.get(w, 0) + f
    if lang == "en":
        drop_typos(groups)
    rows = []
    for k, forms in list(groups.items())[:TOP_WORDS]:
        total = sum(forms.values())
        # ё shakli — manbada ulushi ≥ 20% bo'lsa (ещё — ko'pchilik ё siz yozadi); всём/чём — keep_e
        yo = [w for w in forms if "ё" in w]
        yo_share = sum(forms[w] for w in yo) / float(total) if yo else 0
        form = max(yo, key=forms.get) if yo and yo_share >= 0.2 and k not in cfg["keep_e"] else max(forms, key=forms.get)
        if lang == "en":
            form = EN_CAPS.get(form, form)
        rows.append((k, form, total))
    rows.sort(key=lambda r: r[0])
    return rows


TYPO_RATIO = 100         # "teh"/"wierd" — to'g'risidan shuncha baravar kam: lug'atdagi internet xatosi, tuzatilishi kerak
# Apostrofi tushib qolgan qisqartmalar — chastotasidan qat'i nazar (im → I'm, youre → you're); "ill", "id", "well" — haqiqiy so'z
CONTRACTION_TYPOS = {"im", "ive", "youre", "youve", "theyre", "theyve", "weve", "isnt", "arent", "wasnt", "werent",
                     "doesnt", "didnt", "dont", "cant", "couldnt", "wouldnt", "shouldnt", "wont", "thats", "whats",
                     "hes", "theres", "heres", "lets", "aint", "hasnt", "havent", "hadnt", "youll", "theyll", "itll"}
APOS_RATIO = 5           # "dont" — "don't" dan shuncha baravar kam: apostrofi tushib qolgan


def drop_typos(groups):
    """wordfreq (Twitter, Reddit) dagi ko'p uchraydigan xato yozuvlar lug'atga kirmasin — aks holda ular tuzatilmaydi."""
    freq = {k: sum(v.values()) for k, v in groups.items()}
    dropped = []
    for k, f in freq.items():
        bad = False
        for i in range(len(k) - 1):                      # qo'shni harflar o'rni almashgan
            if k[i] != k[i + 1]:
                t = k[:i] + k[i + 1] + k[i] + k[i + 2:]
                if freq.get(t, 0) >= TYPO_RATIO * f:
                    bad = True
        if k in CONTRACTION_TYPOS:
            bad = True
        if "'" not in k:
            for i in range(1, len(k)):                   # apostrof tushib qolgan
                if freq.get(k[:i] + "'" + k[i:], 0) >= APOS_RATIO * f:
                    bad = True
        if bad:
            dropped.append(k)
    for k in dropped:
        del groups[k]
    print(f"en: lug'atdagi xato yozuvlar olib tashlandi ({len(dropped)}): {' '.join(sorted(dropped)[:60])}")


# ---------- gaplar ----------
def opensubtitles(path):
    """Fayl boshi (Range bilan olingan qism) — oxirgi to'liq bo'lmagan qator tashlanadi."""
    d = zlib.decompressobj(31)
    rest = ""
    with open(path, "rb") as f:
        while True:
            chunk = f.read(1 << 20)
            if not chunk:
                break
            try:
                text = d.decompress(chunk).decode("utf-8", "ignore")
            except zlib.error:
                break
            lines = (rest + text).split("\n")
            rest = lines.pop()
            for line in lines:
                yield line.lstrip("- ").strip()


def tatoeba(path):
    with bz2.open(path, "rt", encoding="utf-8") as f:
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) >= 3:
                # baholash uchun ajratilgan gap (HOLDOUT): atoqli ot sanog'iga kiradi, n-gramga — yo'q
                if HOLDOUT and parts[0].isdigit() and int(parts[0]) % HOLDOUT == 0:
                    yield (parts[2], True)
                else:
                    yield parts[2]


def lines(path):
    for line in open(path, encoding="utf-8"):
        yield line.strip()


# Tatoeba gaplarining ko'pi "Tom" va "Mary" haqida — bu ismlar bashoratga chiqmasin ("thank tom")
TATOEBA_NAMES = {"tom", "mary", "john", "том", "мэри", "мария"}


def count_ngrams(lang, vocab, sources):
    cfg = LANGS[lang]
    bi = collections.Counter()
    tri = collections.Counter()
    upper, lower_ = collections.Counter(), collections.Counter()
    n = 0
    for name, gen, weight in sources:
        drop = TATOEBA_NAMES if name == "Tatoeba" else ()
        m = 0
        for sent in gen:
            m += 1
            n += 1
            hold = isinstance(sent, tuple)
            if hold:
                sent = sent[0]
            for part in SENT_SPLIT.split(sent):
                first = True
                for clause in CLAUSE_SPLIT.split(part):
                    toks = [norm(t) for t in cfg["token"].findall(clause)]
                    if not toks:
                        continue
                    # Har bo'lak boshi (verguldan keyin ham) — gap boshi: klaviatura verguldan keyin shu ro'yxatni beradi
                    seq = ["<s>"] + [t if t in vocab and t not in drop else None for t in toks]
                    # Atoqli otlar: gap boshidan boshqa joyda bosh harf bilan yozilish ulushi (Moskva, London)
                    for j, t in enumerate(cfg["token"].findall(clause)):
                        if j == 0 and first:
                            continue
                        k = norm(t)
                        if k in vocab:
                            (upper if t[:1].isupper() else lower_)[k] += 1
                    first = False
                    if hold:
                        continue
                    for a, b in zip(seq, seq[1:]):
                        if a and b:
                            bi[a + "\t" + b] += weight
                    for a, b, c in zip(seq, seq[1:], seq[2:]):
                        if a and b and c:
                            tri[a + " " + b + "\t" + c] += weight
            if n % PRUNE_EVERY == 0:
                for table in (bi, tri):
                    for k in [k for k, v in table.items() if v < 2]:
                        del table[k]
        print(f"  {name}: {m} gap (og'irlik ×{weight})")
    return bi, tri, upper, lower_


def write_ngrams(path, vocab, bi, tri):
    nxt = collections.defaultdict(collections.Counter)
    totals = collections.Counter()      # =N — kontekst jami soni (stupid backoff maxraji), bir martaliklar ham
    for table in (bi, tri):
        for k, c in table.items():
            ctx, w = k.split("\t")
            totals[ctx] += c
            if c >= MIN_COUNT:
                nxt[ctx][w] += c
    dense = set(sorted(nxt, key=lambda k: (-totals[k], k))[:DENSE_CONTEXTS])
    ctxs = []
    for ctx, c in nxt.items():
        keep = TOP_NEXT_DENSE if ctx in dense else TOP_NEXT
        best = [(w, n) for w, n in c.most_common(keep) if w in vocab]
        if best:
            # tanlov (MAX_CONTEXTS) 1.4.0 dagidek — birinchi 8 davom bo'yicha
            top8 = [(w, n) for w, n in c.most_common(TOP_NEXT) if w in vocab]
            ctxs.append((sum(n for _, n in top8), ctx, best))
    ctxs.sort(key=lambda r: -r[0])
    ctxs = sorted(ctxs[:MAX_CONTEXTS], key=lambda r: r[1])
    with open(path, "w", encoding="utf-8", newline="\n") as fo:
        for _, ctx, best in ctxs:
            head = "" if OLD else f"={totals[ctx]} "
            fo.write(ctx + "\t" + head + " ".join(f"{w}:{c}" for w, c in best) + "\n")
    return len(ctxs)


# ---------- qo'pol so'zlar ----------
EN_SUFFIX = ["", "s", "es", "ed", "ing", "er", "ers", "y"]
# LDNOOBW dagi so'kinish bo'lmagan so'zlar — taklif qilinaveradi (qo'lda ko'rib chiqilgan)
ALLOW = {
    "ru": {"хрен", "голый", "бугор", "мент", "офигеть", "фига"},
    # qo'shimcha qo'shilganda hosil bo'lgan oddiy so'zlar (spic → spices, butt → butter), tibbiy atamalar, ismlar
    "en": {"butter", "butters", "buttes", "butted", "butting", "cocker", "cocked", "cocking", "cocky", "dicker", "dicky",
           "cummings", "escort", "escorts", "escorted", "escorting", "snatch", "snatched", "snatcher", "snatchers",
           "snatches", "snatching", "spiced", "spicer", "spices", "spicing", "spicy", "suck", "sucks", "sucked", "sucker",
           "suckers", "sucking", "sucky", "skeeter", "twinkie", "twinkies", "monger", "mongers", "sexes", "sexual",
           "sexually", "sexuality", "intercourse", "genitals", "nipple", "nipples", "domination", "eunuch", "eunuchs",
           "hardcore", "swinger", "swingers", "undressing", "vibratory", "scat", "xx", "santorum", "fecal", "anus",
           "rectum", "vagina", "vaginas", "vulva", "penis", "penises", "clitoris", "semen", "ejaculation", "playboy",
           "playboys", "spunky", "booby", "poofy"},
}


def blocklist(lang, ldnoobw, extra_src):
    rules = set()
    for line in open(ldnoobw, encoding="utf-8"):
        w = norm(line.strip())
        if not w or " " in w or "-" in w:
            continue                          # iboralar — so'z bo'yicha filtrda ma'nosiz
        if lang == "en":
            for s in EN_SUFFIX:
                rules.add(("e", w + s))
        else:
            rules.add(("e", w))
    if extra_src:
        for line in open(extra_src, encoding="utf-8"):
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            kind, w = line.split(None, 1)
            rules.add((kind, norm(w)))
    return {(k, w) for k, w in rules if w not in ALLOW[lang]}


def build(lang, wf, os_path, tat_path, ldnoobw, extra_src, seed, out):
    sys.stdout.reconfigure(encoding="utf-8")
    rows = build_words(lang, wf)
    vocab = {k for k, _, _ in rows}

    bi, tri, upper, lower_ = count_ngrams(lang, vocab, [("OpenSubtitles", opensubtitles(os_path), 1),
                                         ("Tatoeba", tatoeba(tat_path), 3),
                                         ("seed", lines(seed), SEED_WEIGHT)])
    print(f"{lang}_ngrams.txt: {write_ngrams(f'{out}/{lang}_ngrams.txt', vocab, bi, tri)} kontekst")

    # Lug'at: gap o'rtasida ≥ 80% bosh harf bilan (kamida 20 marta) — atoqli ot, bosh harf bilan (Москва, London)
    caps = 0
    with open(f"{out}/{lang}_words.txt", "w", encoding="utf-8", newline="\n") as fo:
        for k, form, f in rows:
            u, l = upper[k], lower_[k]
            if u + l >= 20 and u >= 0.8 * (u + l) and form[:1].islower():
                form = form[:1].upper() + form[1:]
                caps += 1
            fo.write(f"{form}\t{f}\n")
    print(f"{lang}_words.txt: {len(rows)} so'z ({caps} ta atoqli ot bosh harf bilan)")

    rules = blocklist(lang, ldnoobw, extra_src)
    with open(f"{out}/{lang}_blocklist.txt", "w", encoding="utf-8", newline="\n") as fo:
        for kind, w in sorted(rules):
            fo.write(f"{kind} {hashlib.sha1((SALT + w).encode('utf-8')).hexdigest()[:16]}\n")
    prefixes = {w for k, w in rules if k == "p"}
    exact = {w for k, w in rules if k == "e"}
    hits = [k for k in sorted(vocab) if k in exact or any(k.startswith(p) for p in prefixes)]
    print(f"{lang}_blocklist.txt: {len(rules)} qoida; lug'atdan bloklanadi ({len(hits)}): {' '.join(hits)}")
