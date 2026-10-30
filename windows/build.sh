#!/bin/sh
# Linuxda Windows uchun yig'ish (mingw-w64 + NSIS). Windows'da: MSYS2/MinGW bilan xuddi shu buyruqlar.
set -e
cd "$(dirname "$0")"
mkdir -p dist build
VERSION=$(sed -n 's/^!define APP_VERSION *"\([^"]*\)".*/\1/p' installer/setup.nsi)
SETUP=dist/YangiAlifbo-Setup-$VERSION.exe
# Darvoza yopilsa tekshirilmagan/yiqilgan artefakt dist/ da qolmaydi
drop() { rm -f dist/YangiAlifbo.exe dist/yangialifbo-convert.exe "$SETUP"; echo "yig'ish to'xtadi: dist/ artefaktlari o'chirildi"; exit 1; }
gcc -Wall -Wextra -O2 -o build/test_engine tests/test_engine.c src/engine.c && ./build/test_engine
gcc -Wall -Wextra -O2 -o build/test_consent tests/test_consent.c src/consent.c && ./build/test_consent
gcc -Wall -Wextra -O2 -o build/test_consent_edge tests/test_consent_edge.c src/consent.c && ./build/test_consent_edge
# Umumiy vektorlar (W-013): Docker'da shared/ ro mount qilingan bo'lishi kerak (TESTING.md)
gcc -Wall -Wextra -O2 -o build/test_vectors tests/test_vectors.c src/engine.c && ./build/test_vectors ../shared/vectors/convert.tsv
sh tests/test_vectors_bad.sh
# Butun matn yadrosi (W-015/W-016): API, Unicode xeshi, UTF-8, fuzz; tezlik darvozasi — 1 MiB < 200 ms
gcc -Wall -Wextra -O2 -o build/test_text tests/test_text.c src/engine.c
./build/test_text
gcc -Wall -Wextra -O2 -o build/test_text_edge tests/test_text_edge.c src/engine.c && ./build/test_text_edge
# Belgilangan matn (W-018): reja/segmentlar, xossa (convert.tsv + 10 000 tasodifiy), tugma satri, qaror, xabarlar
gcc -Wall -Wextra -O2 -o build/test_seltext tests/test_seltext.c src/seltext.c src/engine.c && ./build/test_seltext ../shared/vectors/convert.tsv
gcc -Wall -Wextra -O2 -o build/test_seltext_edge tests/test_seltext_edge.c src/seltext.c src/engine.c && ./build/test_seltext_edge
gcc -Wall -Wextra -O2 -o build/bench_text tests/bench_text.c src/engine.c
./build/bench_text ../shared/vectors/convert.tsv
# Hujjat konvertori sof qismi (W-023…W-026): inflate (RFC + zlib differensial), zip, xml, ooxml, txt, docconv
DOC="src/inflate.c src/zipio.c src/xmlscan.c src/ooxml.c src/textfile.c src/docconv.c src/engine.c"
for t in inflate zip xml ooxml textfile docconv; do
    gcc -Wall -Wextra -O2 -o build/test_$t tests/test_$t.c $DOC
    ./build/test_$t ../shared/vectors/convert.tsv tests/docs/src
done
# windows-tester adversarial to'plami (3a, 2-aylanish): ZIP bombalar, XML (takroriy atribut, xml:space), run chegaralari, TXT
gcc -Wall -Wextra -O2 -o build/test_doc_adversarial tests/test_doc_adversarial.c $DOC
./build/test_doc_adversarial
# Differensial va fuzz — FAQAT test binarida -lz va sanitizer; exe'ga kirmaydi (W-028; Docker: zlib1g-dev unzip)
gcc -O1 -g -fsanitize=address,undefined -fno-sanitize-recover=all -o build/fuzz_doc tests/fuzz_doc.c $DOC -lz
./build/fuzz_doc
# Namunalar (tests/docs/src → build/docs) + Linux drayveri: unzip -t, yozuvlarni bayt bo'yicha taqqoslash (M11)
gcc -Wall -Wextra -O2 -o build/mk_samples tests/docs/mk_samples.c -lz
./build/mk_samples tests/docs/src build/docs
gcc -Wall -Wextra -O2 -o build/yaconv tests/yaconv.c $DOC
sh tests/docs/check_samples.sh
gcc -Wall -Wextra -O2 -o build/bench_doc tests/bench_doc.c $DOC -lz
./build/bench_doc
# Windows xostida qo'lda o'lchash uchun (TESTING.md; exe/installer'ga kirmaydi)
x86_64-w64-mingw32-gcc -O2 -Wall -Wextra -o build/bench_text.exe tests/bench_text.c src/engine.c
x86_64-w64-mingw32-windres -c 65001 -I res res/app.rc -O coff -o build/app.res
x86_64-w64-mingw32-gcc -O2 -s -Wall -Wextra -municode -mwindows -static \
    -Wl,--dynamicbase,--nxcompat,--high-entropy-va \
    -o dist/YangiAlifbo.exe src/main.c src/engine.c src/consent.c src/seltext.c build/app.res \
    -lole32 -loleaut32 -luuid
echo "exe hajmi: $(wc -c < dist/YangiAlifbo.exe) B"
# Tarmoq/maxfiylik darvozasi (W-014): exe installer'ga kirishidan OLDIN; istalgan topilma yig'ishni to'xtatadi
sh tools/check_exe.sh --src src dist/YangiAlifbo.exe || drop
# Hujjat konvertori (W-024): alohida exe, -l YO'Q; DLL faqat KERNEL32 msvcrt SHELL32 USER32 (darvoza --profile convert)
x86_64-w64-mingw32-windres -c 65001 -I res res/convert.rc -O coff -o build/convert.res
x86_64-w64-mingw32-gcc -O2 -s -Wall -Wextra -municode -mwindows -static \
    -Wl,--dynamicbase,--nxcompat,--high-entropy-va \
    -o dist/yangialifbo-convert.exe src/convert.c src/docconv.c src/ooxml.c src/xmlscan.c src/zipio.c src/inflate.c \
    src/textfile.c src/engine.c build/convert.res
sz=$(wc -c < dist/yangialifbo-convert.exe); echo "convert exe hajmi: $sz B"; [ "$sz" -le 180000 ] || drop
sh tools/check_exe.sh --profile convert --src src dist/yangialifbo-convert.exe || drop
makensis -V2 -INPUTCHARSET UTF8 installer/setup.nsi
sh tools/check_exe.sh --setup --nsi installer/setup.nsi "$SETUP" || drop
sh tests/test_net_gate.sh || drop
ls -la dist
