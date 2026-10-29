#!/bin/sh
# test_vectors format tekshiruvining o'zini sinash: har bir buzuq fayl exit 1 va aniq sabab bilan rad etilishi kerak.
# build.sh dan (windows/ ichida) build/test_vectors yig'ilgandan keyin chaqiriladi.
cd "$(dirname "$0")/.."
T=./build/test_vectors
D=tests/vectors_bad
ok=0; total=0

expect() {   # <fayl> <chiqishda bo'lishi shart bo'lgan satr>
    total=$((total + 1))
    out=$("$T" "$D/$1" 2>&1); rc=$?
    if [ $rc -eq 1 ] && printf '%s\n' "$out" | grep -qF -- "$2"; then
        ok=$((ok + 1))
    else
        echo "XATO: $1 — exit $rc, kutilgan [$2], chiqdi:"
        printf '%s\n' "$out" | head -5
    fi
}

expect bom.tsv      "FORMAT 1: BOM bor"
expect crlf.tsv     "CR bor"
expect maydon5.tsv  "maydonlar 5 ta"
expect escape_q.tsv "in: ruxsatsiz escape \\q"
expect live_b.tsv   "in: ruxsatsiz escape \\b"
expect want_q.tsv   "want = '?'"
expect takror.tsv   "takror kalit"
expect minimal.tsv  "QAMROV: jami 2 < 300"
expect 09-sha.tsv   "FORMAT 2: '# android:' SHA engine_uni.h dagidan farq qiladi"   # W-016

echo "test_vectors_bad: $ok/$total"
[ $ok -eq $total ]
