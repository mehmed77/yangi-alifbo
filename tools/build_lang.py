#!/usr/bin/env python3
"""
Til paketini qayta quradi: lug'at (<til>_words.txt), keyingi so'z modeli (<til>_ngrams.txt),
qo'pol so'zlar xeshlari (<til>_blocklist.txt). Natija takrorlanadigan bo'lishi uchun har manba fayl
aniq versiya (commit) URL'i va SHA-256 bilan qayd qilingan; yuklangan fayl xeshi mos kelmasa — to'xtaydi.

  python3 tools/build_lang.py <til> [--out app/src/main/assets] [--cache tools/.cache]
  python3 tools/build_lang.py <til> --pin      # manbalarni yuklab, haqiqiy SHA-256 ni chiqaradi (SOURCES ni yangilash uchun)

Tillar: uz (o'zbek lotin), uzc (o'zbek kirill), ru, en. Manbalar va litsenziyalar — docs/LANGUAGE-DATA.md, D-024.
Talablar: Python 3.8+; uz uchun `hunspell` dasturi (Linux/WSL: apt install hunspell).
Internet faqat shu skriptga (kompyuterda) kerak — ilova o'zi hech qachon tarmoqqa chiqmaydi.
"""
import argparse
import hashlib
import os
import subprocess
import sys
import urllib.request

TOOLS = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(TOOLS)
GH = "https://raw.githubusercontent.com/"
WF = "rspeer/wordfreq/912caf64b657478d1dff1138efdc078947d54bb1"
LD = "LDNOOBW/List-of-Dirty-Naughty-Obscene-and-Otherwise-Bad-Words/5faf2ba42d7b1c0977169ec3611df25a3c08eb13"
OS = "https://object.pouta.csc.fi/OPUS-OpenSubtitles/v2024/mono/"

# Har til: (fayl nomi keshda, URL, SHA-256, litsenziya). SHA-256 None — hali qayd qilinmagan (--pin bilan oling).
SOURCES = {
    "uz": [
        ("uz_UZ.dic", GH + "u2b3k/uz-hunspell/a27cccf4f7dd06734b0bc66d56ce759f9fc28b61/uz_UZ.dic",
         "6ff0ae0c80286b93e826e4c7586378bca53316e84daba9caffa39507d6d1bc0b", "GPL-3.0"),
        ("uz_UZ.aff", GH + "u2b3k/uz-hunspell/a27cccf4f7dd06734b0bc66d56ce759f9fc28b61/uz_UZ.aff",
         "511e80a3876772f8ed1764810b14ffed51bba552e8d541064279801520a04872", "GPL-3.0"),
        ("uzbek_corpus.txt", GH + "elmurod1202/Uzbek-Corpus-Sample/6286141e04196c627d00df156a4004d1f0dc8b46/uzbek_corpus.txt",
         "13f05d957f22937145b67b12dd20b48fb5e4a7d92e47846693cb036beef78c46", "CC BY 4.0"),
        ("UZ_positive.txt", GH + "elmurod1202/uzbek-sentiment-analysis/5c45615b4cad079b2408d4020d6e0912e528a752/Datasets/UZ_positive.txt",
         "5968efda0160a46b4a3c4adbe5d77ac61f1474e022d9742e7715f774d27ec204", "ochiq (GitHub)"),
        ("UZ_negative.txt", GH + "elmurod1202/uzbek-sentiment-analysis/5c45615b4cad079b2408d4020d6e0912e528a752/Datasets/UZ_negative.txt",
         "0e1a7bc9e04691434e3f41f3f9e9b815f229d5c8869b3531c9c953f23b547dad", "ochiq (GitHub)"),
        ("processed.csv", GH + "tahrirchi/uzlib/4fceb392b2269b8fba9b22584d90d6ae081689c6/data/processed.csv",
         "e384d83494a3e800f973f7b8c2c725f76d8fc6a8b92409e969fae7a391fa4bf7", "MIT"),
    ],
    # O'zbek kirill: asos — uz_UZ_Cyrl (imlo) + Leipzig kirill korpusi; lotin lug'atimiz faqat chastota uchun
    # (kirill → lotin bir ma'noli: ер → yer; teskarisi emas — ye → е/йе, ts → ц/тс)
    "uzc": [
        ("uz_UZ_Cyrl.dic", GH + "u2b3k/uz-hunspell/a27cccf4f7dd06734b0bc66d56ce759f9fc28b61/uz_UZ_Cyrl.dic",
         "516f086f9d2deb28890e13c733192cabeb39b694c18c1b484383d4a1dfbd11d0", "GPL-3.0"),
        ("uzb_community_2017.tar.gz", "https://downloads.wortschatz-leipzig.de/corpora/uzb_community_2017.tar.gz",
         "50983a4257238bfa0167e2ae2b3eeb849b9bed72dd59bf0278cd874b3704a6c7",
         "CC BY (Leipzig Corpora Collection; Goldhahn, Eckart, Quasthoff 2012)"),
    ],
    # Rus va ingliz: wordfreq (CC BY-SA 4.0), OPUS OpenSubtitles v2024 — fayl boshidagi 40 MB (Range; xesh shu qismniki),
    # Tatoeba (CC BY 2.0 FR; har hafta yangilanadi — xesh mos kelmasa --pin bilan yangilang), LDNOOBW (CC BY 4.0)
    "ru": [
        ("large_ru.msgpack.gz", GH + WF + "/wordfreq/data/large_ru.msgpack.gz",
         "0440613cc765c14a20fb9483225f2fec4d85e66672809076bcec9b29119f9b43", "CC BY-SA 4.0 (wordfreq, R. Speer)"),
        ("opensubtitles_v2024_40M.gz", OS + "ru.txt.gz",
         "1d2ecf575ff62c27eb6991ca7d9335841a4d5fe518559d3b32319c6ee8f9451e", "OPUS OpenSubtitles (opensubtitles.org)"),
        ("tatoeba.tsv.bz2", "https://downloads.tatoeba.org/exports/per_language/rus/rus_sentences.tsv.bz2",
         "4cc471dbea673819ffada4735a9eadb4cd360074f9feee2fd6481bc5c7081760", "CC BY 2.0 FR (Tatoeba)"),
        ("ldnoobw.txt", GH + LD + "/ru", "2598adabd2b761733d72a68d8ee4fcc1d2c38f2f85b6ff489985c6ce1d93bf75", "CC BY 4.0"),
    ],
    "en": [
        ("large_en.msgpack.gz", GH + WF + "/wordfreq/data/large_en.msgpack.gz",
         "dffae8066b78dce0a6667cf5f58e567054f902674667090a7ac8a8a44628b05c", "CC BY-SA 4.0 (wordfreq, R. Speer)"),
        ("opensubtitles_v2024_40M.gz", OS + "en.txt.gz",
         "64f978b603616e90fb4f815e59808c435a4c5d5d8d8b23c79e52b193394acde3", "OPUS OpenSubtitles (opensubtitles.org)"),
        ("tatoeba.tsv.bz2", "https://downloads.tatoeba.org/exports/per_language/eng/eng_sentences.tsv.bz2",
         "f634eaaf26623c2a2e170be2dae54b18388479311ae8619d04889df4e5d021f3", "CC BY 2.0 FR (Tatoeba)"),
        ("ldnoobw.txt", GH + LD + "/en", "af851ecef1d5f212caba17339b12ac39cc2fef7d78c74876f67237644fcee8bd", "CC BY 4.0"),
    ],
}
PREFIX_BYTES = {"opensubtitles_v2024_40M.gz": 41943040}   # katta fayldan faqat boshi (HTTP Range)


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def fetch(lang, cache, pin=False):
    """Manbalarni keshga yuklaydi (bor bo'lsa qayta yuklamaydi) va xeshini tekshiradi. {nom: yo'l} qaytaradi."""
    os.makedirs(cache, exist_ok=True)
    paths = {}
    for name, url, want, lic in SOURCES[lang]:
        path = os.path.join(cache, lang + "_" + name)
        if not os.path.exists(path):
            print("yuklanmoqda:", url)
            req = urllib.request.Request(url)
            if name in PREFIX_BYTES:
                req.add_header("Range", "bytes=0-%d" % (PREFIX_BYTES[name] - 1))
            with urllib.request.urlopen(req) as r, open(path + ".tmp", "wb") as f:
                for block in iter(lambda: r.read(1 << 20), b""):
                    f.write(block)
            os.replace(path + ".tmp", path)
        got = sha256(path)
        if pin:
            print(f'{name}: "{got}"  ({lic})')
        elif want is None:
            sys.exit(f"{name}: SHA-256 qayd qilinmagan — avval --pin bilan oling va SOURCES ga yozing")
        elif got != want:
            sys.exit(f"{name}: SHA-256 mos emas!\n  kutilgan {want}\n  yuklangan {got}\n(manba o'zgargan — tekshiring)")
        paths[name] = path
    return paths


def run(*args):
    print("+", " ".join(args))
    subprocess.run([sys.executable] + list(args), check=True)


def build_uz(src, out):
    """O'zbek lotin: tools/build_all.sh bilan bir xil (korpuslar + hunspell, seed_phrases ×30)."""
    hun = os.path.join(os.path.dirname(src["uz_UZ.dic"]), "uz_UZ")
    if not os.path.exists(hun + ".dic"):
        # build_dict.py hunspell lug'atini "<nom>.dic/.aff" ko'rinishida kutadi
        for ext in (".dic", ".aff"):
            os.replace(src["uz_UZ" + ext], hun + ext)
    corpora = [src["uzbek_corpus.txt"], src["UZ_positive.txt"], src["UZ_negative.txt"], src["processed.csv"],
               os.path.join(TOOLS, "seed_phrases.txt") + "*30"]
    words = os.path.join(out, "uz_words.txt")
    run(os.path.join(TOOLS, "build_dict.py"), hun + ".dic", words, *corpora)
    run(os.path.join(TOOLS, "build_ngrams.py"), words, os.path.join(out, "uz_ngrams.txt"), *corpora)
    run(os.path.join(TOOLS, "build_blocklist.py"), os.path.join(TOOLS, "blocklist_src.txt"),
        os.path.join(out, "blocklist.txt"), words)


def build_uzc(src, out):
    """O'zbek kirill: hunspell + Leipzig kirill korpusi; chastota va iboralar — tayyor lotin paketidan (avval `uz` quriladi)."""
    sys.path.insert(0, TOOLS)
    import lang_uzc
    assets = os.path.join(ROOT, "app", "src", "main", "assets")
    lang_uzc.build(src["uz_UZ_Cyrl.dic"], src["uzb_community_2017.tar.gz"], os.path.join(assets, "uz_words.txt"),
                   os.path.join(assets, "uz_ngrams.txt"), os.path.join(TOOLS, "blocklist_src.txt"), out)


def build_ruen(lang):
    def build(src, out):
        sys.path.insert(0, TOOLS)
        import lang_ruen
        extra = os.path.join(TOOLS, "blocklist_ru_src.txt") if lang == "ru" else None
        lang_ruen.build(lang, src["large_%s.msgpack.gz" % lang], src["opensubtitles_v2024_40M.gz"],
                        src["tatoeba.tsv.bz2"], src["ldnoobw.txt"], extra, os.path.join(TOOLS, "seed_%s.txt" % lang), out)
    return build


BUILDERS = {"uz": build_uz, "uzc": build_uzc, "ru": build_ruen("ru"), "en": build_ruen("en")}


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("lang", choices=sorted(SOURCES))
    ap.add_argument("--out", default=os.path.join(ROOT, "app", "src", "main", "assets"))
    ap.add_argument("--cache", default=os.path.join(TOOLS, ".cache"))
    ap.add_argument("--pin", action="store_true", help="faqat yuklab, SHA-256 ni chiqarish")
    a = ap.parse_args()
    if not SOURCES[a.lang] or a.lang not in BUILDERS:
        sys.exit(f"{a.lang}: qurish hali tayyor emas (1.1.0 rejasi — docs/LANGUAGE-DATA.md)")
    src = fetch(a.lang, a.cache, a.pin)
    if a.pin:
        return
    os.makedirs(a.out, exist_ok=True)
    BUILDERS[a.lang](src, a.out)
    print("tayyor:", a.out)


if __name__ == "__main__":
    main()
