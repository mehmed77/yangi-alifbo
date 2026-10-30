#!/bin/sh
# M11: namunalar (build/docs/*.docx, mk_samples) → build/yaconv → `unzip -t` + yozuvlarni bayt bo'yicha taqqoslash.
#   o'zgarmagan yozuv: usul, CRC, o'lchamlar, DOS vaqti, siqilgan baytlar (FNV xeshi) aynan; bayroqlar = asl & 0x0800
#   o'zgargan yozuv: usul 0 (stored), bit 3 = 0; yozuvlar tartibi va nomlari aynan; ZIP64 yo'q (o'lchamlar < 4 GiB)
#   nochange → natija fayli yaratilmaydi; strict/dtd → rad. Chegaralar: ZC_PART_MAX ≥ 10 × eng katta qism, ZC_ENTRIES_MAX ≥ 10 × yozuvlar.
cd "$(dirname "$0")/../.." || exit 1
Y=build/yaconv
D=build/docs
O=build/docs_out
T=build/docs_tmp
rm -rf "$O" "$T"
mkdir -p "$O" "$T"
command -v unzip >/dev/null 2>&1 || { echo "check_samples: unzip yo'q (W-028: test muhitiga o'rnating)"; exit 1; }
ok=0; total=0; maxpart=0; maxn=0
for f in "$D"/*.docx; do
    [ -f "$f" ] || continue
    b=$(basename "$f" .docx)
    s=${b%%-*}
    total=$((total + 1))
    out="$O/${b}_yangi.docx"
    "$Y" "$f" "$out" > "$T/yc.txt"
    rc=$?
    case "$s" in
        strict|dtd)
            if [ $rc -eq 1 ] && [ ! -e "$out" ]; then ok=$((ok + 1)); else echo "XATO $b: rad kutilgan, rc $rc"; fi
            continue ;;
        nochange)
            if [ $rc -eq 3 ] && [ ! -e "$out" ]; then ok=$((ok + 1)); else echo "XATO $b: o'zgarishsiz — fayl yaratilmasligi kerak (rc $rc)"; fi
            continue ;;
    esac
    if [ $rc -ne 0 ]; then echo "XATO $b: yaconv rc $rc: $(cat "$T/yc.txt")"; continue; fi
    if ! unzip -tq "$out" 2>&1 | grep -q "No errors detected"; then echo "XATO $b: unzip -t"; unzip -t "$out" | tail -3; continue; fi
    "$Y" --dump-entries "$f" > "$T/a.txt" && "$Y" --dump-entries "$out" > "$T/b.txt" || { echo "XATO $b: dump"; continue; }
    res=$(awk -F '\t' 'NR == FNR { n1++; nm[n1] = $1; me[n1] = $2; cr[n1] = $3; cs[n1] = $4; us[n1] = $5; ti[n1] = $6; da[n1] = $7; fl[n1] = $8; h[n1] = $9; next }
        { n2++
          if ($1 != nm[n2]) { print "nom/tartib " n2 ": " $1; bad = 1; next }
          if ($5 + 0 > maxu) maxu = $5 + 0
          if ($4 + 0 >= 4294967295 || $5 + 0 >= 4294967295) { print "ZIP64 " $1; bad = 1 }
          if (int($8 / 8) % 2) { print "bit 3 " $1; bad = 1 }
          if ($3 == cr[n2]) {
              f0 = int(fl[n2] / 2048) % 2 * 2048
              if ($2 != me[n2] || $4 != cs[n2] || $5 != us[n2] || $6 != ti[n2] || $7 != da[n2] || $9 != h[n2] || $8 + 0 != f0) { print "o'\''zgarmagan yozuv farq qildi: " $1; bad = 1 }
          } else {
              ch++
              if ($2 != 0) { print "o'\''zgargan yozuv stored emas: " $1; bad = 1 }
              if ($6 != ti[n2] || $7 != da[n2]) { print "DOS vaqti o'\''zgardi: " $1; bad = 1 }
          }
        }
        END { if (n1 != n2) { print "yozuvlar soni " n1 " != " n2; bad = 1 } if (!ch) { print "o'\''zgargan yozuv yo'\''q"; bad = 1 }
              printf "%s %d %d %d\n", bad ? "BAD" : "OK", ch, n2, maxu }' "$T/a.txt" "$T/b.txt")
    st=$(printf '%s\n' "$res" | tail -1)
    case "$st" in
        OK*) ok=$((ok + 1))
             set -- $st
             [ "$4" -gt "$maxpart" ] && maxpart=$4
             [ "$3" -gt "$maxn" ] && maxn=$3
             echo "  $b: $2 qism o'zgardi / $3 yozuv · $(cat "$T/yc.txt")" ;;
        *) echo "XATO $b:"; printf '%s\n' "$res" | head -5 ;;
    esac
done
# Chegaralar kalibrlash (research TEKSHIRILMAGAN 7): ZC_PART_MAX 64 MiB, ZC_ENTRIES_MAX 10 000
lim=1
[ $((maxpart * 10)) -le $((64 * 1048576)) ] || { echo "XATO: ZC_PART_MAX < 10 × eng katta qism ($maxpart)"; lim=0; }
[ $((maxn * 10)) -le 10000 ] || { echo "XATO: ZC_ENTRIES_MAX < 10 × yozuvlar ($maxn)"; lim=0; }
echo "  chegaralar: eng katta qism $maxpart B (ZC_PART_MAX 67 108 864), yozuvlar ≤ $maxn (ZC_ENTRIES_MAX 10 000)"
[ $total -gt 0 ] || { echo "check_samples: namuna yo'q"; exit 1; }
echo "check_samples: $ok/$total o'tdi"
[ $ok -eq $total ] && [ $lim -eq 1 ]
