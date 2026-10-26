#!/usr/bin/env python3
"""
O'zbek kirill til paketi (tools/build_lang.py uzc chaqiradi).

Asos — kirill manbalar: uz_UZ_Cyrl hunspell o'zaklari va Leipzig uzb_community_2017 korpusining kirill gaplari.
Lotin lug'atimiz (uz_words.txt) faqat CHASTOTA va TEKSHIRUV uchun: kirill so'z lotinga o'giriladi (bu yo'nalish
bir ma'noli — Transliterator.java bilan bir xil qoidalar), lotin lug'atdagi chastotasi qo'shiladi.
Lotindan kirillga o'girish lug'at uchun ishlatilmaydi (ye → е/йе, ts → ц/тс, yo → ё/йо — bir ma'noli emas).
Faqat qo'pol so'zlar ro'yxatida barcha mumkin variantlar xeshlanadi (ortiqcha bloklash — xavfsiz tomonda).

Chiqish: uzc_words.txt, uzc_ngrams.txt, uzc_blocklist.txt (formatlar — o'zbek lotin bilan bir xil).
"""
import collections
import hashlib
import re
import tarfile

SALT = "ya1:"
TOP_WORDS = 130000      # lug'atdagi so'zlar soni (o'zbek lotin ~124k)
OLD = __import__("os").environ.get("YA_NGRAM_OLD") == "1"   # 1.4.0 formati (8 davom, =N siz) — faqat oflayn baholash
TOP_NEXT = 8            # har kontekst uchun keyingi so'zlar
TOP_NEXT_DENSE = 8 if OLD else 16   # eng chastotali DENSE_CONTEXTS kontekstda (kontekstli to'ldirish, 1.5.0 F3)
DENSE_CONTEXTS = 5000
# Leipzig gap raqami shunga bo'linsa — n-gramga kirmaydi: o'qitishda ko'rilmagan matn (tests/PredictEval, ~4%)
HOLDOUT = int(__import__("os").environ.get("YA_HOLDOUT", "25"))   # 0 — ajratilmaydi (1.4.0 ni qayta hosil qilish)
MIN_BI = 2
MIN_TRI = 2
MAX_CONTEXTS = 30000    # xotira byudjeti (o'zbek lotin ~26k kontekst ~15 MB)
LATIN_WEIGHT = 3
LATIN_FREQ_WEIGHT = 5    # lug'at chastotasida lotin (suhbat, sharhlar) ulushi — kirill korpus yangiliklar, chat so'zlari pastda edi
MISSPELL_RATIO = 10      # х/ҳ, у/ў, к/қ, г/ғ adashtirilgan shakl (хам, кандай) — to'g'risi shuncha baravar ko'p bo'lsa tashlanadi
MISSPELL = {"х": "ҳ", "ҳ": "х", "у": "ў", "ў": "у", "к": "қ", "қ": "к", "г": "ғ", "ғ": "г"}
TEMPLATE = re.compile(r"озодлик", re.IGNORECASE)   # "Озодлик радиоси" shablon gaplari — bashoratga chiqmasin         # lotin iboralari (suhbat, sharhlar, seed_phrases) — kirill korpus asosan yangiliklar

UZC = "абвгдеёжзийклмнопрстуфхцчшъьэюяўқғҳ"
MAX_LEN = 24            # PersonalWords.MAX_LEN — yopishib qolgan uzun "so'zlar" kirmaydi
RUSSIAN_ONLY = set("щы")                     # 1956 dan beri o'zbek kirill alifbosida yo'q
APOS = "'`‘’ʻʼ"
WORD = re.compile(r"[А-ЯЁЎҚҒҲа-яёўқғҳ]+(?:['ʼ’ъ][А-ЯЁЎҚҒҲа-яёўқғҳ]+)*")
SENT_SPLIT = re.compile(r"[.!?…\n\"«»“”„—–]+")
CLAUSE_SPLIT = re.compile(r"[,;:()\[\]]+")

# ---------- kirill → yangi lotin (Transliterator.java bilan bir xil) ----------
LAT = dict(zip(UZC.replace("е", "").replace("ц", ""),
               ["a", "b", "v", "g", "d", "yo", "j", "z", "i", "y", "k", "l", "m", "n", "o", "p", "r", "s", "t", "u",
                "f", "x", "ç", "ş", "'", "", "e", "yu", "ya", "ö", "q", "ğ", "h"]))
VOWELS = set("аеёиоуўэюяыaeiouö")


def to_latin(w):
    """Kichik harfli kirill so'z → yangi lotin (chastota qidirish uchun)."""
    out = []
    for i, c in enumerate(w):
        prev = w[i - 1] if i > 0 else ""
        if c == "е":
            out.append("ye" if (not prev or prev in VOWELS or prev in "ъь'") else "e")
        elif c == "ц":
            out.append("ts" if prev in VOWELS else "s")
        elif c == "ҳ" and prev == "с":
            out.append("'h")
        elif c in LAT:
            out.append(LAT[c])
        else:
            out.append(c)
    return "".join(out)


def lower(w):
    """Kichik harf, apostrof turlari → ' (ё saqlanadi)."""
    w = w.lower()
    for a in APOS[1:]:
        w = w.replace(a, "'")
    return w


def norm(w):
    """Suggester.norm: kichik harf, ё → е, apostrof turlari → '."""
    w = w.lower().replace("ё", "е")
    for a in APOS[1:]:
        w = w.replace(a, "'")
    return w


# ---------- lotin → kirill variantlari (faqat qo'pol so'zlar uchun) ----------
L2C = {"a": ["а"], "b": ["б"], "d": ["д"], "f": ["ф"], "g": ["г"], "h": ["ҳ", "х"], "i": ["и"], "j": ["ж"], "k": ["к"],
       "l": ["л"], "m": ["м"], "n": ["н"], "o": ["о"], "p": ["п"], "q": ["қ"], "r": ["р"], "s": ["с"], "t": ["т"],
       "u": ["у"], "v": ["в"], "x": ["х"], "y": ["й"], "z": ["з"], "ş": ["ш"], "ç": ["ч"], "ö": ["ў"], "ğ": ["ғ"],
       "'": ["ъ", ""], "c": ["с", "к"], "w": ["в"]}
DIGRAPH = {"ye": ["е", "йе"], "yo": ["ё", "йо"], "yu": ["ю", "йу"], "ya": ["я", "йа"], "ts": ["ц", "тс"]}


def to_cyrillic_variants(w, limit=32):
    res = [""]
    i = 0
    while i < len(w):
        two = w[i:i + 2]
        if two in DIGRAPH:
            opts, step = DIGRAPH[two], 2
        elif w[i] == "e":
            opts, step = (["э", "е"] if i == 0 else ["е", "э"]), 1
        else:
            opts, step = L2C.get(w[i], [w[i]]), 1
        res = [r + o for r in res for o in opts][:limit]
        i += step
    return set(res)


# ---------- korpus ----------
def corpus_sentences(tar_path):
    """Leipzig arxividagi *-sentences.txt qatorlari (raqam<TAB>gap) → (raqam, gap); raqam yo'q bo'lsa -1."""
    with tarfile.open(tar_path, "r:gz") as t:
        for m in t.getmembers():
            if m.name.endswith("-sentences.txt"):
                f = t.extractfile(m)
                for raw in f:
                    line = raw.decode("utf-8", "replace").rstrip("\n")
                    tab = line.find("\t")
                    num = line[:tab] if tab >= 0 else ""
                    yield (int(num) if num.isdigit() else -1), (line[tab + 1:] if tab >= 0 else line)


def load_latin(words_path):
    lat = {}
    for line in open(words_path, encoding="utf-8"):
        w, _, f = line.rstrip("\n").partition("\t")
        lat[w.lower()] = int(f or 0)
    return lat


def load_stems(dic_path):
    stems = set()
    for line in open(dic_path, encoding="utf-8"):
        w = line.split("/")[0].strip().lower()
        if w and all(c in UZC or c in "-'" for c in w) and not (set(w) & RUSSIAN_ONLY):
            stems.add(w.replace("-", ""))
    stems.discard("")
    return stems


def uzbek_word(w, stems, lat):
    """Kichik harfli kirill so'z o'zbekchami: o'zak, o'zak+qo'shimcha (≥4 harfli o'zak) yoki lotin lug'atida bor."""
    if set(w) & RUSSIAN_ONLY or any(c not in UZC for c in w):
        return False
    if w in stems or to_latin(w) in lat:
        return True
    for k in range(len(w) - 1, 3, -1):
        if w[:k] in stems:
            return True
    return False


def build(dic, tar, latin_words, latin_ngrams, blocklist_src, out):
    __import__('sys').stdout.reconfigure(encoding='utf-8')
    stems = load_stems(dic)
    lat = load_latin(latin_words)
    print(f"hunspell kirill o'zaklari: {len(stems)}, lotin lug'at: {len(lat)}")

    counts = collections.Counter()           # norm ko'rinishi bo'yicha
    forms = collections.defaultdict(collections.Counter)   # gap o'rtasidagi yozilishi (bosh harf)
    bi = collections.defaultdict(collections.Counter)
    tri = collections.defaultdict(collections.Counter)
    known_cache = {}
    kept = total = 0
    held = 0
    for num, sent in corpus_sentences(tar):
        total += 1
        if TEMPLATE.search(sent):
            continue
        # Baholash uchun ajratilgan gap: so'z sanog'iga kiradi (lug'at 1.4.0 dagidek), n-gramga — yo'q
        hold = HOLDOUT > 0 and num >= 0 and num % HOLDOUT == 0
        held += hold
        for part in SENT_SPLIT.split(sent):
            for clause in CLAUSE_SPLIT.split(part):
                toks = WORD.findall(clause)
                if len(toks) < 1:
                    continue
                keys = []            # kichik harf (ё saqlanadi) — so'z sanog'i va lotinga o'girish uchun
                for t in toks:
                    k = lower(t)
                    if k not in known_cache:
                        known_cache[k] = uzbek_word(k, stems, lat)
                    keys.append(k)
                good = sum(1 for k in keys if known_cache[k])
                # Rus yoki aralash bo'lak — o'tkazib yuboriladi (kamida 70% o'zbekcha so'z)
                if good < 0.7 * len(keys):
                    continue
                kept += 1
                for j, (t, k) in enumerate(zip(toks, keys)):
                    if not known_cache[k]:
                        continue
                    counts[k] += 1
                    if j > 0:
                        forms[k][t] += 1
                if hold:
                    continue
                # n-gram kalitlari — norm (Predictor ham lang.canonical = norm bilan qidiradi)
                nk = [norm(k) if known_cache[k] else None for k in keys]
                # Har bo'lak boshi (verguldan keyin ham) — gap boshi: klaviatura verguldan keyin shu ro'yxatni beradi
                seq = ["<s>"] + nk
                for a, b in zip(seq, seq[1:]):
                    if a and b:
                        bi[a][b] += 1
                for a, b, c in zip(seq, seq[1:], seq[2:]):
                    if a and b and c:
                        tri[a + " " + b][c] += 1
    print(f"korpus: {total} gap (n-gramdan ajratilgan: {held}), o'zbekcha bo'laklar: {kept}, so'z shakllari: {len(counts)}")

    # ---- lug'at: korpus soni + lotin chastotasi; hunspell o'zaklari korpusda bo'lmasa ham.
    # Lotin ko'rinishi bir xil kirill shakllar (мен/мэн, лекин/леькин, ёрдам/йордам) — bitta guruh: lotin chastotasini
    # faqat korpusda eng ko'p uchragani (yoki hunspell o'zagi) oladi; qolganlari — o'zak bo'lmasa va kam uchrasa — tashlanadi.
    groups = collections.defaultdict(list)
    for k in set(counts) | stems:
        if len(k) <= MAX_LEN:
            groups[to_latin(k)].append(k)
    freq = {}
    dropped = 0
    for latin, ks in groups.items():
        ks.sort(key=lambda k: (-(counts.get(k, 0)), k not in stems, k))
        top_count = counts.get(ks[0], 0)
        for i, k in enumerate(ks):
            c = counts.get(k, 0)
            if i == 0:
                freq[k] = c + LATIN_FREQ_WEIGHT * lat.get(latin, 0)
            elif k in stems or c >= 0.2 * top_count:
                freq[k] = c                      # haqiqiy muqobil yozilish (ёз/йоз emas) — faqat o'z sanog'i
            else:
                dropped += 1                     # xato yozilish (кэлди, леькин) — lug'atga kirmaydi
    print(f"lotin ko'rinishi bir xil xato shakllar tashlandi: {dropped}")
    # х/ҳ, у/ў, к/қ, г/ғ adashtirilgan shakllar (хам → ҳам): lug'atdan chiqadi, n-gramda to'g'ri shaklga qo'shiladi
    fix = {}
    for k, f in freq.items():
        best, bf = None, MISSPELL_RATIO * max(f, 1)
        idx = [i for i, ch in enumerate(k) if ch in MISSPELL]
        cands = set()
        for i in idx:
            cands.add(k[:i] + MISSPELL[k[i]] + k[i + 1:])
        if idx:
            cands.add("".join(MISSPELL.get(ch, ch) if ch in "хукг" else ch for ch in k))
        for v in cands:
            if freq.get(v, 0) >= bf:
                best, bf = v, freq[v]
        # hunspell so'zi (хам — "qo'pol odam") faqat juda katta farqda (≥ 2× chegara) — aks holda haqiqiy so'z
        if best and (k not in stems or freq[best] >= 2 * MISSPELL_RATIO * max(f, 1)):
            fix[k] = best
    for k, v in fix.items():
        del freq[k]
    print(f"х/ҳ, у/ў, к/қ, г/ғ adashtirilgan shakllar tashlandi ({len(fix)}): {' '.join(sorted(fix)[:30])}")
    top = sorted(freq.items(), key=lambda kv: (-kv[1], kv[0]))[:TOP_WORDS]
    rows = []
    for k, f in top:
        form = k
        fc = forms.get(k)
        if fc:
            # Gap o'rtasida 85%+ bosh harf bilan — atoqli ot; ko'rinishi korpusdagidek (АҚШ, БМТ — butunlay katta)
            capital = sum(n for t, n in fc.items() if t[:1].isupper())
            if capital >= 0.85 * sum(fc.values()):
                form = max((t for t in fc if t[:1].isupper()), key=lambda t: fc[t])
        rows.append((norm(k), form, f, k))
    rows.sort(key=lambda r: (r[0], -r[2]))
    with open(out + "/uzc_words.txt", "w", encoding="utf-8", newline="\n") as fo:
        seen = {}            # norm kalit → kichik harfli shakl (ёз va ез — bittasi, chastotasi kattasi)
        for nk, form, f, k in rows:
            if nk in seen:
                continue
            seen[nk] = k
            fo.write(f"{form}\t{f}\n")
    print(f"uzc_words.txt: {len(seen)} so'z")
    vocab = set(seen)

    # ---- n-gram: kirill korpus + lotin n-gramlari (faqat bir ma'noli mos keladigan so'zlar orqali)
    # adashtirilgan shakllar n-gramda to'g'risiga
    nfix = {norm(k): norm(v) for k, v in fix.items()}
    if nfix:
        for table in (bi, tri):
            for ctx in list(table):
                parts = ctx.split(" ")
                nctx = " ".join(nfix.get(w, w) for w in parts)
                cnt = table.pop(ctx)
                merged = table.setdefault(nctx, collections.Counter())
                for w, c in cnt.items():
                    merged[nfix.get(w, w)] += c
    rev = collections.defaultdict(set)
    for nk, k in seen.items():
        rev[to_latin(k)].add(nk)
    unique = {l: next(iter(c)) for l, c in rev.items() if len(c) == 1}
    added = 0
    for line in open(latin_ngrams, encoding="utf-8"):
        ctx, _, items = line.rstrip("\n").partition("\t")
        cw = ctx.split(" ")
        mapped = [w if w == "<s>" else unique.get(w) for w in cw]
        if None in mapped:
            continue
        target = bi if len(mapped) == 1 else tri
        key = " ".join(mapped)
        for it in items.split(" "):
            w, _, c = it.rpartition(":")
            cy = unique.get(w)
            if cy and c.isdigit():
                target[key][cy] += int(c) * LATIN_WEIGHT
                added += 1
    print(f"lotin n-gramlaridan qo'shildi: {added}")
    # Atoqli ot → atoqli ot (ism → familiya) bashorat qilinmaydi: korpus yangiliklardan, oddiy fuqarolar ham tilga olingan
    proper = {nk for nk, form, f, k in rows if form[:1].isupper()}
    # Kontekst jami soni (=N, stupid backoff maxraji) — barcha davomlar, saqlanmaganlari ham
    totals = {ctx: sum(nxt.values()) for table in (bi, tri) for ctx, nxt in table.items()}
    dense = set(sorted(totals, key=lambda k: (-totals[k], k))[:DENSE_CONTEXTS])
    ctxs = []
    for table, minc in ((bi, MIN_BI), (tri, MIN_TRI)):
        for ctx, nxt in table.items():
            last = ctx.split(" ")[-1]
            keep = TOP_NEXT_DENSE if ctx in dense else TOP_NEXT
            best = [(w, c) for w, c in nxt.most_common(keep + 4)
                    if c >= minc and w in vocab and not (last in proper and w in proper)][:keep]
            if best:
                # tanlov (MAX_CONTEXTS) 1.4.0 dagidek — birinchi 8 davom bo'yicha
                ctxs.append((sum(c for _, c in best[:TOP_NEXT]), ctx, best))
    ctxs.sort(key=lambda r: -r[0])
    ctxs = ctxs[:MAX_CONTEXTS]
    ctxs.sort(key=lambda r: r[1])
    with open(out + "/uzc_ngrams.txt", "w", encoding="utf-8", newline="\n") as fo:
        for _, ctx, best in ctxs:
            head = "" if OLD else f"={totals[ctx]} "
            fo.write(ctx + "\t" + head + " ".join(f"{w}:{c}" for w, c in best) + "\n")
    print(f"uzc_ngrams.txt: {len(ctxs)} kontekst")

    # ---- qo'pol so'zlar: lotin manba ro'yxati → barcha kirill variantlari (xesh)
    sys_path = __import__("os").path.dirname(__file__)
    __import__("sys").path.insert(0, sys_path)
    from build_blocklist import to_new
    rules = set()
    for line in open(blocklist_src, encoding="utf-8"):
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        kind, word = line.split(None, 1)
        for v in to_cyrillic_variants(to_new(word)):
            v = norm(v)
            if len(v) >= (3 if kind == "p" else 1):
                rules.add((kind, v))
    with open(out + "/uzc_blocklist.txt", "w", encoding="utf-8", newline="\n") as fo:
        for kind, w in sorted(rules):
            fo.write(f"{kind} {hashlib.sha1((SALT + w).encode('utf-8')).hexdigest()[:16]}\n")
    prefixes = {w for k, w in rules if k == "p"}
    exact = {w for k, w in rules if k == "e"}
    hits = [k for k in vocab if k in exact or any(k.startswith(p) for p in prefixes)]
    print(f"uzc_blocklist.txt: {len(rules)} qoida; lug'atdan bloklanadi: {len(hits)} — {' '.join(sorted(hits)[:40])}")
