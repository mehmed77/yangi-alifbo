#!/usr/bin/env python3
"""
Emoji QIDIRUVI jadvali (1.6.0 F3, EmojiSearch): assets/emoji_search_{uz,ru,en}.txt.

Takliflar qatori jadvalidan (emoji_kw_*, D-037) farqi: chastota cheklovi (COMMON_TOP/COMMON_SOFT) qo'llanmaydi — foydalanuvchi
o'zi qidiryapti, "olma", "iş", "cake" kabi kundalik so'zlar kerak; har kalitga 6 tagacha emoji. Saqlanadi: STOP ro'yxati
(CLDR kalitlari uchun), emoji_kw_extra_* dagi o'chirishlar (kör 🧑‍🦯, ölim, man 🔞 …), blocklist xeshi, 🖕 yo'q.
Qo'shimcha: tools/emoji_search_extra_<til>.txt — qo'lda tuzilgan kundalik so'zlar (birinchi turadi, STOP qo'llanmaydi).

  python3 tools/build_emoji_search.py <cldr_annotations_dir | -> app/src/main/assets/emoji.txt app/src/main/assets/

CLDR katalogi (SHA-256 — build_emoji_kw.SOURCES) berilsa: CLDR kalitlari chastota filtrisiz (build_emoji_kw.build, common={}).
"-" berilsa (CLDR keshi yo'q): asos — mavjud emoji_kw_<til>.txt (CLDR'ning chastota filtridan o'tgan qismi); sarlavhada qayd
qilinadi. Internet ishlatilmaydi.
"""
import os
import sys

TOOLS = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, TOOLS)
import build_emoji_kw as kw   # noqa: E402  (canonical, words, build, load_emoji, blocklist — bitta manba)

MAX_PER_KEY = 6
MAX_BYTES = 150 * 1024


def read_table(path):
    """emoji_kw_<til>.txt -> {kalit: [emoji]} (tartib saqlanadi)."""
    table = {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line or line.startswith("#") or "\t" not in line:
                continue
            k, v = line.split("\t", 1)
            table[k] = v.split()
    return table


def read_extra(lang, path, full):
    """[(kalit, own[], drop{} | None — butunlay o'chirish)] — emoji_kw_extra formati."""
    rows = []
    if not os.path.exists(path):
        return rows
    with open(path, encoding="utf-8") as f:
        for no, line in enumerate(f, 1):
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            parts = line.split()
            ws = kw.words(lang, parts[0])
            if len(ws) != 1 or ws[0] != kw.canonical(lang, parts[0]).strip("'"):
                sys.exit("%s:%d: kalit bitta so'z bo'lishi kerak: %r" % (path, no, parts[0]))
            if parts[1:] == ["-"]:
                rows.append((ws[0], [], None))
                continue
            own, drop = [], set()
            for e in parts[1:]:
                neg = e.startswith("-")
                fe = full.get(kw.bare(e[1:] if neg else e))
                if fe is None:
                    sys.exit("%s:%d: %s emoji.txt da yo'q" % (path, no, e))
                if neg:
                    drop.add(fe)
                elif fe not in own:
                    own.append(fe)
            if not own and not drop:
                sys.exit("%s:%d: emoji yo'q" % (path, no))
            rows.append((ws[0], own, drop))
    return rows


def apply(table, rows):
    for k, own, drop in rows:
        if drop is None:
            table.pop(k, None)
            continue
        rest = [e for e in own + [e for e in table.get(k, []) if e not in own] if e not in drop]
        if rest:
            table[k] = rest
        else:
            table.pop(k, None)


def main(argv):
    if len(argv) != 3:
        sys.exit("ishlatish: build_emoji_search.py <cldr_annotations_dir | -> <emoji.txt> <assets_dir>")
    cldr_dir, emoji_txt, assets = argv
    if cldr_dir != "-":
        kw.check(cldr_dir)
    order, full = kw.load_emoji(emoji_txt)
    for lang in kw.SOURCES:
        block = kw.load_blocklist(os.path.join(assets, kw.BLOCKLIST[lang]))
        kw_extra = os.path.join(TOOLS, "emoji_kw_extra_%s.txt" % lang)
        if cldr_dir != "-":
            table, _ = kw.build(lang, os.path.join(cldr_dir, lang + ".xml"), kw_extra, order, full, block, {})
            source = "Unicode CLDR %s common/annotations/%s.xml (%s, © Unicode, Inc.), sha256 %s, chastota filtrisiz" % (
                kw.TAG, lang, kw.LICENSE, kw.SOURCES[lang])
        else:
            table = read_table(os.path.join(assets, "emoji_kw_%s.txt" % lang))
            source = ("emoji_kw_%s.txt (Unicode CLDR %s, %s, © Unicode, Inc.; chastota filtridan o'tgan qism — CLDR keshi "
                      "berilmagan)" % (lang, kw.TAG, kw.LICENSE))
        table = {k: v for k, v in table.items() if k not in kw.STOP[lang]}
        # linguist o'chirishlari (kalit -, -emoji) — qidiruvda ham; keyin qidiruv qo'shimchalari (STOP ularga qo'llanmaydi)
        removals = [(k, [], d) for k, own, d in read_extra(lang, kw_extra, full) if d is None or d]
        apply(table, removals)
        extra = os.path.join(TOOLS, "emoji_search_extra_%s.txt" % lang)
        rows = read_extra(lang, extra, full)
        apply(table, rows)
        out = {}
        for k, es in table.items():
            es = [e for e in es if e not in kw.EXCLUDE]
            if not es or kw.blocked(k, *block):
                continue
            out[k] = es[:MAX_PER_KEY]
        header = ("# Emoji qidiruvi kalitlari — tools/build_emoji_search.py. Manba: %s; qo'shimcha: tools/emoji_search_extra_%s.txt"
                  % (source, lang))
        path = os.path.join(assets, "emoji_search_%s.txt" % lang)
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(header + "\n")
            for k in sorted(out, key=kw.utf16_key):
                f.write(k + "\t" + " ".join(out[k]) + "\n")
        size = os.path.getsize(path)
        if size > MAX_BYTES:
            sys.exit("%s: %d bayt > %d (hajm cheklovi)" % (path, size, MAX_BYTES))
        print("%s: %d kalit (qidiruv qo'shimchasi: %d), %d bayt -> %s" % (lang, len(out), len(rows), size, path))


if __name__ == "__main__":
    main(sys.argv[1:])
