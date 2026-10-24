#!/usr/bin/env python3
"""
Emoji panelining ro'yxatini yaratadi (app/src/main/assets/emoji.txt).

Manba: Unicode emoji-test.txt (https://unicode.org/Public/emoji/15.0/emoji-test.txt)
  - faqat "fully-qualified" emojilar
  - teri rangi variantlarisiz (U+1F3FB..U+1F3FF bo'lgan ketma-ketliklar tashlanadi)
  - "Component" guruhi (alohida teri rangi va soch) tashlanadi
  - emoji versiyasi 15.0 gacha (yangiroq fayl berilsa ham ortiqchasi kirmaydi)

Ishlatish:
  python3 build_emoji.py <emoji-test.txt> <chiqish emoji.txt>
Chiqish: "@toifa" qatori, keyingi qatorda shu toifaning emojilari bo'sh joy bilan ajratilgan (CLDR tartibida).
"""
import re
import sys

MAX_VERSION = (15, 0)

# Unicode guruhi -> ilovadagi toifa (tartib — tablar tartibi)
GROUPS = [
    ("Smileys & Emotion", "smayllar"),
    ("People & Body", "odamlar"),
    ("Animals & Nature", "tabiat"),
    ("Food & Drink", "ovqat"),
    ("Travel & Places", "sayohat"),
    ("Activities", "faoliyat"),
    ("Objects", "buyumlar"),
    ("Symbols", "belgilar"),
    ("Flags", "bayroqlar"),
]

SKIN_TONES = range(0x1F3FB, 0x1F400)
LINE = re.compile(r"^([0-9A-F ]+?)\s*;\s*([a-z-]+)\s*#\s*\S+\s+E(\d+)\.(\d+)\s")


def main(src, dst):
    names = dict(GROUPS)
    cats = {cat: [] for _, cat in GROUPS}
    seen = set()
    group = None
    with open(src, encoding="utf-8") as f:
        for line in f:
            if line.startswith("# group:"):
                group = names.get(line.split(":", 1)[1].strip())
                continue
            m = LINE.match(line)
            if not m or group is None or m.group(2) != "fully-qualified":
                continue
            if (int(m.group(3)), int(m.group(4))) > MAX_VERSION:
                continue
            cps = [int(x, 16) for x in m.group(1).split()]
            if any(cp in SKIN_TONES for cp in cps):
                continue
            e = "".join(chr(cp) for cp in cps)
            if e in seen:
                continue
            seen.add(e)
            cats[group].append(e)

    with open(dst, "w", encoding="utf-8", newline="\n") as out:
        out.write("# Yangi Alifbo emoji ro'yxati — tools/build_emoji.py (Unicode emoji-test.txt, E%d.%d gacha)\n" % MAX_VERSION)
        for _, cat in GROUPS:
            out.write("@" + cat + "\n")
            out.write(" ".join(cats[cat]) + "\n")
    total = sum(len(v) for v in cats.values())
    print("emoji: %d ta, %s" % (total, ", ".join("%s=%d" % (c, len(cats[c])) for _, c in GROUPS)))


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit("ishlatish: build_emoji.py <emoji-test.txt> <emoji.txt>")
    main(sys.argv[1], sys.argv[2])
