#!/usr/bin/env python3
"""
Umumiy o'zbekcha keyingi-so'z modeli (bigram + trigram), yangi alifboda.

Korpusdagi gaplardan "qaysi so'zdan keyin qaysi so'z keladi" statistikasi olinadi.
O'zbek tili agglyutinativ — model so'zlarni qo'shimchalari bilan to'liq shaklda o'rganadi
(masalan "kitob" -> "öqidim" emas, "kitobni" -> "öqidim"), shuning uchun bashoratlar grammatik jihatdan mos keladi.

  python3 build_ngrams.py <uz_words.txt> <chiqish.txt> <korpus1> [korpus2 ...]

Chiqish formati (har qator — bitta kontekst):
  "<s>\\tso'z:soni so'z:soni ..."          gap boshi
  "so'z1\\tso'z:soni ..."                  bigram (so'z1 dan keyin)
  "so'z1 so'z2\\tso'z:soni ..."            trigram
"""
import collections
import re
import sys

sys.path.insert(0, __import__("os").path.dirname(__file__))
from build_dict import normalize, to_new_alphabet, STOP_NAMES, parse_corpus_arg  # noqa: E402

TOP_NEXT = 8          # har kontekst uchun eng ko'p uchraydigan 8 ta keyingi so'z
MIN_BI = 2            # kamida 2 marta uchragan juftlik
MIN_TRI = 2
SENT_SPLIT = re.compile(r"[.!?…\n\"«»“”„—–]+")
CLAUSE_SPLIT = re.compile(r"[,;:()\[\]]+")
TOKEN = re.compile(r"[A-Za-zʻʼ']+")


def main(words_path, out, *corpora):
    valid = set()
    for line in open(words_path, encoding="utf-8"):
        valid.add(line.split("\t")[0].lower())
    stop = {to_new_alphabet(w) for w in STOP_NAMES}

    uni = collections.Counter()
    bi = collections.defaultdict(collections.Counter)
    tri = collections.defaultdict(collections.Counter)

    for arg in corpora:
        path, weight, trust = parse_corpus_arg(arg)
        for line in open(path, encoding="utf-8", errors="ignore"):
            for sent in SENT_SPLIT.split(line):
                first_clause = True
                for clause in CLAUSE_SPLIT.split(sent):
                    toks = []
                    for t in TOKEN.findall(normalize(clause)):
                        w = to_new_alphabet(t.strip("ʼ'")).lower()
                        toks.append(w if ((trust or w in valid) and w not in stop) else None)
                    if not toks:
                        continue
                    # Faqat gapning birinchi bo'lagi "<s>" bilan boshlanadi
                    seq = (["<s>"] if first_clause else [None]) + toks
                    first_clause = False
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

    lines = []
    for ctx, nxt in bi.items():
        top = [(w, c) for w, c in nxt.most_common(TOP_NEXT) if c >= MIN_BI]
        if top:
            lines.append(ctx + "\t" + " ".join(f"{w}:{c}" for w, c in top))
    nbi = len(lines)
    for ctx, nxt in tri.items():
        top = [(w, c) for w, c in nxt.most_common(TOP_NEXT) if c >= MIN_TRI]
        if top:
            lines.append(ctx + "\t" + " ".join(f"{w}:{c}" for w, c in top))
    lines.sort()
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print(f"bigram kontekstlar: {nbi}, trigram kontekstlar: {len(lines) - nbi}")
    for ctx in ["<s>", "men", "katta", "rahmat", "assalomu", "qanday", "bu", "tuğilgan", "hozir"]:
        if ctx in bi:
            print(f"  {ctx} ->", [w for w, _ in bi[ctx].most_common(6)])


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], *sys.argv[3:])
