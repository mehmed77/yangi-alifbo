#!/bin/sh
# M20, M21 (W-028): LibreOffice — alohida Docker imaji (ubuntu:24.04 + libreoffice-writer libreoffice-calc --no-install-recommends),
# build.sh ga kirmaydi; windows-tester har bosqichda ishga tushiradi (TESTING.md). Avval build.sh (build/docs, build/docs_out, build/yaconv).
#   sh tests/docs/lo_check.sh [docs papka] [natijalar papka] [yaconv]
# M20: har natija .docx → PDF (chiqish kodi 0, > 1 KB) va qayta saqlash (.docx) chiqish kodi 0.
# M21: txt(natija) == yaconv --txt(txt(asl)) — farq qatorlari 0; istisnolar quyida nomi va sababi bilan.
D=${1:-build/docs}
O=${2:-build/docs_out}
Y=${3:-build/yaconv}
W=build/lo_tmp
rm -rf "$W"
mkdir -p "$W/pdf" "$W/docx" "$W/txt_a" "$W/txt_b"
command -v soffice >/dev/null 2>&1 || { echo "lo_check: soffice yo'q (LibreOffice imaji kerak)"; exit 1; }
LO="soffice --headless --norestore -env:UserInstallation=file:///tmp/lo"
# M21 istisnolari (2026-10-30, LibreOffice 24.2.7.2 da o'lchangan):
#   textbox_ac    — LO txt eksporti matn oynasini (inline obyekt) tashlab yuboradi: "Gas|obyekt|h" → "Gash" → yaconv "Gaş";
#                   bizda obyekt joy egallovchi — "s" va "h" birikmaydi (dizayn §4, M8 f25). Oyna matni M8 f24 da tekshiriladi.
#   track_changes — LO txt eksporti o'chirilgan tahrir (w:del/w:moveFrom) matnini ham chiqaradi; u dizayn bo'yicha tegilmaydi
#                   (W-025, M8 f20/f21) — "chiqish", "ko'cha", "X" farqi kutilgan.
EXC=" textbox_ac:2 track_changes:6 "   # namuna:aynan kutilgan farq qatorlari soni (boshqa son — XATO)
ok=0; total=0
for out in "$O"/*_yangi.docx; do
    [ -f "$out" ] || continue
    b=$(basename "$out" _yangi.docx)
    src="$D/$b.docx"
    total=$((total + 1))
    good=1
    $LO --convert-to pdf --outdir "$W/pdf" "$out" >/dev/null 2>&1 || { echo "XATO $b: PDF ga o'girish (chiqish kodi)"; good=0; }
    pdf="$W/pdf/${b}_yangi.pdf"
    [ -f "$pdf" ] && [ "$(wc -c < "$pdf")" -gt 1024 ] || { echo "XATO $b: PDF yo'q yoki ≤ 1 KB"; good=0; }
    $LO --convert-to docx --outdir "$W/docx" "$out" >/dev/null 2>&1 && [ -s "$W/docx/${b}_yangi.docx" ] || { echo "XATO $b: qayta saqlash (.docx)"; good=0; }
    $LO --convert-to "txt:Text (encoded):UTF8" --outdir "$W/txt_a" "$src" >/dev/null 2>&1
    $LO --convert-to "txt:Text (encoded):UTF8" --outdir "$W/txt_b" "$out" >/dev/null 2>&1
    ta="$W/txt_a/$b.txt"; tb="$W/txt_b/${b}_yangi.txt"
    if [ -f "$ta" ] && [ -f "$tb" ]; then
        "$Y" --txt "$ta" "$W/txt_a/$b.want" >/dev/null 2>&1
        [ -f "$W/txt_a/$b.want" ] || cp "$ta" "$W/txt_a/$b.want"          # o'zgarishsiz (rc 3) — kutilgan = asl
        nd=$(diff "$W/txt_a/$b.want" "$tb" | grep -c '^[<>]')
        case "$EXC" in
            *" $b:"*) want=${EXC#*" $b:"}; want=${want%% *}
                if [ "$nd" -eq "$want" ]; then echo "  $b: M21 istisno (farq qatorlari $nd = kutilgan $want)"
                else echo "XATO $b: M21 istisno farqi $nd (kutilgan aynan $want)"; good=0; fi ;;
            *) if [ "$nd" -ne 0 ]; then echo "XATO $b: M21 farq qatorlari $nd"; diff "$W/txt_a/$b.want" "$tb" | head -6; good=0; fi ;;
        esac
    else echo "XATO $b: txt eksporti"; good=0; fi
    [ $good -eq 1 ] && ok=$((ok + 1)) && echo "  $b: PDF $(wc -c < "$pdf") B · qayta saqlash OK · M21 OK"
done
[ $total -gt 0 ] || { echo "lo_check: natija yo'q ($O)"; exit 1; }
echo "lo_check: $ok/$total o'tdi"
[ $ok -eq $total ]
