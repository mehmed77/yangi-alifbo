#!/usr/bin/env python3
"""
Qo'pol so'zlar ro'yxatidan (tools/blocklist_src.txt) APK uchun xesh fayl yaratadi.
APK ichida so'zlarning o'zi emas, faqat SHA-1 xeshining boshlanishi saqlanadi.

  python3 build_blocklist.py blocklist_src.txt ../app/src/main/assets/blocklist.txt [uz_words.txt]

Uchinchi argument berilsa — lug'atdagi qaysi so'zlar bloklanishini ko'rsatadi (noto'g'ri bloklashni tekshirish uchun).
"""
import hashlib
import re
import sys

SALT = "ya1:"


def to_new(w: str) -> str:
    w = w.lower()
    w = re.sub(r"([og])['`‘’ʻʼ]", lambda m: {"o": "ö", "g": "ğ"}[m.group(1)], w)
    w = w.replace("sh", "ş").replace("ch", "ç")
    return re.sub(r"['`‘’ʻʼ]", "'", w)


def h(w: str) -> str:
    return hashlib.sha1((SALT + w).encode("utf-8")).hexdigest()[:16]


def main(src, out, dict_path=None):
    rules = []
    for line in open(src, encoding="utf-8"):
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        kind, word = line.split(None, 1)
        rules.append((kind, to_new(word)))
    with open(out, "w", encoding="utf-8") as f:
        for kind, w in sorted(set(rules)):
            f.write(f"{kind} {h(w)}\n")
    print(f"{len(set(rules))} ta qoida yozildi -> {out}")

    if dict_path:
        prefixes = {w for k, w in rules if k == "p"}
        exact = {w for k, w in rules if k == "e"}
        hits = []
        for line in open(dict_path, encoding="utf-8"):
            w = line.split("\t")[0].lower()
            if w in exact or any(w.startswith(p) for p in prefixes):
                hits.append(w)
        print(f"lug'atdan bloklanadigan so'zlar ({len(hits)}):", " ".join(hits))


if __name__ == "__main__":
    main(*sys.argv[1:4])
