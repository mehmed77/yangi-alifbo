#!/bin/sh
# shared/vectors/convert.tsv (W-013) va src/engine_uni.h (W-016) generatori: Android Engine.java + Transliterator.java
# (faqat o'qiladi), GenVectors.java va GenTables.java vaqtinchalik papkada kompilyatsiya qilinadi — .class fayllar repo ichiga tushmaydi.
#   sh windows/tools/vectors/gen.sh check [tsv]                          # 0 mos · 2 FARQ/"?" · 1 xato
#   sh windows/tools/vectors/gen.sh write <yangi.tsv> [tsv] [--allow-dirty]
#   sh windows/tools/vectors/gen.sh tables <yangi.h> [--allow-dirty]     # engine_uni.h (faqat JDK 21)
#   sh windows/tools/vectors/gen.sh tables-check                         # src/engine_uni.h bayt-bayt: 0 mos · 2 farq · 1 xato
#   sh windows/tools/vectors/gen.sh unidump <yangi.txt>                  # har BMP birlik "XXXX props lt" (diagnostika)
# Standart tsv — shared/vectors/convert.tsv. write/tables/unidump mavjud faylga yoki kirish fayliga yozmaydi (QAT'IY 4).
set -e

abs() { case "$1" in /*|[A-Za-z]:*) printf '%s\n' "$1" ;; *) printf '%s\n' "$PWD/$1" ;; esac; }

ROOT=$(cd "$(dirname "$0")/../../.." && pwd)
K=app/src/main/java/uz/yangialifbo/keyboard
ENG="$ROOT/$K/Engine.java"
TR="$ROOT/$K/Transliterator.java"
FARQ="$ROOT/windows/build/vectors/farq.txt"
UNI="$ROOT/windows/src/engine_uni.h"

cmd=$1; [ $# -gt 0 ] && shift
allow_dirty=0
args=""
for a in "$@"; do
    if [ "$a" = "--allow-dirty" ]; then allow_dirty=1; else args="$args
$(abs "$a")"; fi
done
# shellcheck disable=SC2086
set -f; IFS='
'; set -- $args; unset IFS; set +f

# Parallel Android sessiyasining commit qilinmagan o'zgarishi vektorlarga/jadvalga kirmasin
dirty_check() {
    if ! git -C "$ROOT" diff --quiet HEAD -- "$K/Engine.java" "$K/Transliterator.java"; then
        if [ $allow_dirty -eq 1 ]; then
            echo "OGOHLANTIRISH: Android manbasida commit qilinmagan o'zgarish (--allow-dirty) — sababini journal'ga yozing"
        else
            echo "XATO: Engine.java/Transliterator.java da commit qilinmagan o'zgarish — $cmd rad etildi (--allow-dirty faqat qo'lda)"
            exit 1
        fi
    fi
}

TSV=""
case "$cmd" in
    check) [ $# -le 1 ] || { echo "foydalanish: gen.sh check [tsv]"; exit 1; }
           TSV=${1:-$ROOT/shared/vectors/convert.tsv} ;;
    write) [ $# -ge 1 ] && [ $# -le 2 ] || { echo "foydalanish: gen.sh write <yangi.tsv> [tsv] [--allow-dirty]"; exit 1; }
           OUT=$1; TSV=${2:-$ROOT/shared/vectors/convert.tsv}
           if [ -e "$OUT" ]; then echo "XATO: $OUT mavjud — ustidan yozilmaydi (QAT'IY 4), yangi nom bering"; exit 1; fi
           dirty_check
           mkdir -p "$(dirname "$OUT")" ;;
    tables|unidump)
           [ $# -eq 1 ] || { echo "foydalanish: gen.sh $cmd <yangi fayl>"; exit 1; }
           OUT=$1
           if [ -e "$OUT" ]; then echo "XATO: $OUT mavjud — ustidan yozilmaydi (QAT'IY 4), yangi nom bering"; exit 1; fi
           [ "$cmd" = unidump ] || dirty_check ;;
    tables-check) [ $# -eq 0 ] || { echo "foydalanish: gen.sh tables-check"; exit 1; } ;;
    *) echo "foydalanish: gen.sh check [tsv] | write <yangi.tsv> [tsv] [--allow-dirty] | tables <yangi.h> [--allow-dirty]"
       echo "            | tables-check | unidump <yangi.txt>"; exit 1 ;;
esac
[ -z "$TSV" ] || [ -f "$TSV" ] || { echo "XATO: $TSV topilmadi"; exit 1; }

if [ -z "$JAVA_HOME" ] && [ -d "$HOME/.jdks/temurin-21.0.12.1" ]; then JAVA_HOME="$HOME/.jdks/temurin-21.0.12.1"; fi
JAVAC=javac; JAVA=java
if [ -n "$JAVA_HOME" ]; then JAVAC="$JAVA_HOME/bin/javac"; JAVA="$JAVA_HOME/bin/java"; fi

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
"$JAVAC" -nowarn -encoding UTF-8 -d "$TMP" "$ENG" "$TR" "$ROOT/windows/tools/vectors/GenVectors.java" \
    "$ROOT/windows/tools/vectors/GenTables.java"
P=uz.yangialifbo.keyboard
set +e
case "$cmd" in
    check) "$JAVA" -Dstdout.encoding=UTF-8 -cp "$TMP" $P.GenVectors check "$TSV" "$ENG" "$TR" ;;
    write) mkdir -p "$(dirname "$FARQ")"
           "$JAVA" -Dstdout.encoding=UTF-8 -cp "$TMP" $P.GenVectors write "$OUT" "$TSV" "$ENG" "$TR" "$FARQ" ;;
    tables) "$JAVA" -Dstdout.encoding=UTF-8 -cp "$TMP" $P.GenTables tables "$OUT" "$ENG" "$TR" ;;
    tables-check) "$JAVA" -Dstdout.encoding=UTF-8 -cp "$TMP" $P.GenTables check "$UNI" "$ENG" "$TR" ;;
    unidump) "$JAVA" -Dstdout.encoding=UTF-8 -cp "$TMP" $P.GenTables unidump "$OUT" ;;
esac
rc=$?
exit $rc
