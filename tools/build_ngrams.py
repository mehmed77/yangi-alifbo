#!/usr/bin/env python3
"""
Umumiy o'zbekcha keyingi-so'z modeli (bigram + trigram), yangi alifboda.

Korpusdagi gaplardan "qaysi so'zdan keyin qaysi so'z keladi" statistikasi olinadi.
O'zbek tili agglyutinativ — model so'zlarni qo'shimchalari bilan to'liq shaklda o'rganadi
(masalan "kitob" -> "öqidim" emas, "kitobni" -> "öqidim"), shuning uchun bashoratlar grammatik jihatdan mos keladi.

  python3 build_ngrams.py <uz_words.txt> <chiqish.txt> <korpus1> [korpus2 ...]

Chiqish formati (har qator — bitta kontekst):
  "<s>\\t=N so'z:soni so'z:soni ..."       gap boshi
  "so'z1\\t=N so'z:soni ..."               bigram (so'z1 dan keyin)
  "so'z1 so'z2\\t=N so'z:soni ..."         trigram
  =N — kontekstning jami soni (saqlanmagan davomlar ham): stupid backoff maxraji (ContextRanker, 1.5.0).
  Eski ilova ":" siz tokenni o'tkazib yuboradi — format orqaga mos.
Eng ko'p uchraydigan DENSE_CONTEXTS kontekstda 16 tagacha davom (qolganlarida 8).
YA_NGRAM_OLD=1 — 1.4.0 formati (8 davom, =N siz) — faqat oflayn baholash uchun (tests/PredictEval).
1.8.0 (linguist T4): har gap bo'lagi (vergul, nuqtali vergul…) "<s>" bilan boshlanadi va oldingi bo'lakning oxirgi so'zi →
keyingi bo'lakning birinchi so'zi bigrami sanaladi (trigramsiz): "Assalomu alaykum, qalaysiz?" → alaykum → qalaysiz.
uzlib .csv — build_dict.corpus_lines (faqat to'g'ri javob, shablonsiz); STOP_NAMES — build_dict.stop_name (T2).
"""
import collections
import re
import sys

sys.path.insert(0, __import__("os").path.dirname(__file__))
from build_dict import normalize, to_new_alphabet, stop_name, parse_corpus_arg, corpus_lines  # noqa: E402

OLD = __import__("os").environ.get("YA_NGRAM_OLD") == "1"
TOP_NEXT = 8          # har kontekst uchun eng ko'p uchraydigan 8 ta keyingi so'z
TOP_NEXT_DENSE = 8 if OLD else 16   # chastotali kontekstlarda — 16 (kontekstli to'ldirish, ROADMAP 1.5.0 F3)
DENSE_CONTEXTS = 5000
MIN_BI = 2            # kamida 2 marta uchragan juftlik
MIN_TRI = 2
SENT_SPLIT = re.compile(r"[.!?…\n\"«»“”„—–]+")
CLAUSE_SPLIT = re.compile(r"[,;:()\[\]]+")
TOKEN = re.compile(r"[A-Za-zʻʼ']+")


def main(words_path, out, *corpora):
    valid = set()
    for line in open(words_path, encoding="utf-8"):
        valid.add(line.split("\t")[0].lower())

    uni = collections.Counter()
    bi = collections.defaultdict(collections.Counter)
    tri = collections.defaultdict(collections.Counter)

    for arg in corpora:
        path, weight, trust = parse_corpus_arg(arg)
        for line in corpus_lines(path):
            for sent in SENT_SPLIT.split(line):
                first_clause = True
                last = None             # oldingi bo'lakning oxirgi so'zi (1.8.0, T4)
                pos = 0                 # so'zning gapdagi o'rni (STOP_NAMES: gap o'rtasida kichik harf bilan — oddiy so'z)
                for clause in CLAUSE_SPLIT.split(sent):
                    toks = []
                    for t in TOKEN.findall(normalize(clause)):
                        t = t.strip("ʼ'")
                        w = to_new_alphabet(t).lower()
                        toks.append(w if ((trust or w in valid) and not stop_name(t, pos)) else None)
                        pos += 1
                    if not toks:
                        continue
                    # Har bo'lak "<s>" bilan boshlanadi (uzc/ru/en bilan bir xil; ilova verguldan keyin gap boshi
                    # ro'yxatini beradi). Gapning ichida vergul bigramni uzmaydi: oldingi bo'lakning oxirgi so'zi →
                    # shu bo'lakning birinchi so'zi (trigramsiz) — "Assalomu alaykum, qalaysiz?" → alaykum → qalaysiz (T4)
                    if not OLD and last is not None and toks[0] is not None:
                        bi[last][toks[0]] += weight
                    seq = (["<s>"] if first_clause or not OLD else [None]) + toks
                    first_clause = False
                    last = toks[-1]
                    for i in range(1, len(seq)):
                        w = seq[i]
                        if w is None:
                            continue
                        uni[w] += weight
                        a = seq[i - 1]
                        if a is not None:
                            bi[a][w] += weight
                            if i >= 2 and seq[i - 2] is not None:
                                tri[seq[i - 2] + " " + a][w] += weight

    # Kontekst jami soni (=N) — barcha davomlar (MIN_BI dan kamlari ham); eng chastotalilari 16 davom oladi
    totals = {}
    for table in (bi, tri):
        for ctx, nxt in table.items():
            totals[ctx] = sum(nxt.values())
    dense = set(sorted(totals, key=lambda k: (-totals[k], k))[:DENSE_CONTEXTS])

    def row(ctx, nxt, minc):
        top = [(w, c) for w, c in nxt.most_common(TOP_NEXT_DENSE if ctx in dense else TOP_NEXT) if c >= minc]
        if not top:
            return None
        head = "" if OLD else f"={totals[ctx]} "
        return ctx + "\t" + head + " ".join(f"{w}:{c}" for w, c in top)

    lines = []
    for ctx, nxt in bi.items():
        r = row(ctx, nxt, MIN_BI)
        if r:
            lines.append(r)
    nbi = len(lines)
    for ctx, nxt in tri.items():
        r = row(ctx, nxt, MIN_TRI)
        if r:
            lines.append(r)
    lines.sort()
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    print(f"bigram kontekstlar: {nbi}, trigram kontekstlar: {len(lines) - nbi}")
    for ctx in ["<s>", "men", "katta", "rahmat", "assalomu", "qanday", "bu", "tuğilgan", "hozir"]:
        if ctx in bi:
            print(f"  {ctx} ->", [w for w, _ in bi[ctx].most_common(6)])


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], *sys.argv[3:])
