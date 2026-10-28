#!/bin/sh
# shared/vectors/convert.tsv generatori (W-013): Android Engine.java + Transliterator.java (faqat o'qiladi) va
# GenVectors.java vaqtinchalik papkada kompilyatsiya qilinadi — .class fayllar repo ichiga tushmaydi.
#   sh windows/tools/vectors/gen.sh check [tsv]                          # 0 mos · 2 FARQ/"?" · 1 xato
#   sh windows/tools/vectors/gen.sh write <yangi.tsv> [tsv] [--allow-dirty]
# Standart tsv — shared/vectors/convert.tsv. write mavjud faylga yoki kirish fayliga yozmaydi (QAT'IY 4).
set -e

abs() { case "$1" in /*|[A-Za-z]:*) printf '%s\n' "$1" ;; *) printf '%s\n' "$PWD/$1" ;; esac; }

ROOT=$(cd "$(dirname "$0")/../../.." && pwd)
K=app/src/main/java/uz/yangialifbo/keyboard
ENG="$ROOT/$K/Engine.java"
TR="$ROOT/$K/Transliterator.java"
FARQ="$ROOT/windows/build/vectors/farq.txt"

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

case "$cmd" in
    check) [ $# -le 1 ] || { echo "foydalanish: gen.sh check [tsv]"; exit 1; }
           TSV=${1:-$ROOT/shared/vectors/convert.tsv} ;;
    write) [ $# -ge 1 ] && [ $# -le 2 ] || { echo "foydalanish: gen.sh write <yangi.tsv> [tsv] [--allow-dirty]"; exit 1; }
           OUT=$1; TSV=${2:-$ROOT/shared/vectors/convert.tsv}
           if [ -e "$OUT" ]; then echo "XATO: $OUT mavjud — ustidan yozilmaydi (QAT'IY 4), yangi nom bering"; exit 1; fi
           # Parallel Android sessiyasining commit qilinmagan o'zgarishi vektorlarga kirmasin
           if ! git -C "$ROOT" diff --quiet HEAD -- "$K/Engine.java" "$K/Transliterator.java"; then
               if [ $allow_dirty -eq 1 ]; then
                   echo "OGOHLANTIRISH: Android manbasida commit qilinmagan o'zgarish (--allow-dirty) — sababini journal'ga yozing"
               else
                   echo "XATO: Engine.java/Transliterator.java da commit qilinmagan o'zgarish — write rad etildi (--allow-dirty faqat qo'lda)"
                   exit 1
               fi
           fi
           mkdir -p "$(dirname "$OUT")" ;;
    *) echo "foydalanish: gen.sh check [tsv] | gen.sh write <yangi.tsv> [tsv] [--allow-dirty]"; exit 1 ;;
esac
[ -f "$TSV" ] || { echo "XATO: $TSV topilmadi"; exit 1; }

if [ -z "$JAVA_HOME" ] && [ -d "$HOME/.jdks/temurin-21.0.12.1" ]; then JAVA_HOME="$HOME/.jdks/temurin-21.0.12.1"; fi
JAVAC=javac; JAVA=java
if [ -n "$JAVA_HOME" ]; then JAVAC="$JAVA_HOME/bin/javac"; JAVA="$JAVA_HOME/bin/java"; fi

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
"$JAVAC" -nowarn -encoding UTF-8 -d "$TMP" "$ENG" "$TR" "$ROOT/windows/tools/vectors/GenVectors.java"
set +e
if [ "$cmd" = check ]; then
    "$JAVA" -Dstdout.encoding=UTF-8 -cp "$TMP" uz.yangialifbo.keyboard.GenVectors check "$TSV" "$ENG" "$TR"
else
    mkdir -p "$(dirname "$FARQ")"
    "$JAVA" -Dstdout.encoding=UTF-8 -cp "$TMP" uz.yangialifbo.keyboard.GenVectors write "$OUT" "$TSV" "$ENG" "$TR" "$FARQ"
fi
rc=$?
exit $rc
