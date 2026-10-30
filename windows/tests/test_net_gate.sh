#!/bin/sh
# Darvozaning o'zini sinash (W-014): sun'iy "yomon" exe'lar build/net_probe/ ga yig'iladi (dist/ ga emas — installer
# faqat dist/YangiAlifbo.exe ni oladi), har biri check_exe.sh da yopilishi, haqiqiy exe esa o'tishi kerak.
cd "$(dirname "$0")/.."
CC=${CC_WIN:-x86_64-w64-mingw32-gcc}
P=build/net_probe
mkdir -p $P
set -e
$CC -O2 -s -o $P/probe_import.exe tests/net_probe/probe_import.c -lws2_32
$CC -O2 -s -o $P/probe_loadlib.exe tests/net_probe/probe_loadlib.c
$CC -O2 -s -o $P/probe_url.exe tests/net_probe/probe_url.c
$CC -O2 -s -o $P/probe_clean.exe tests/net_probe/probe_clean.c -Wl,--disable-nxcompat,--disable-dynamicbase,--disable-high-entropy-va
# W-019: OLEAUT32 ruxsatli (G10), boshqa yangi DLL — yo'q (G11)
$CC -O2 -s -Wl,--dynamicbase,--nxcompat,--high-entropy-va -o $P/probe_oleaut.exe tests/net_probe/probe_oleaut.c -loleaut32
$CC -O2 -s -Wl,--dynamicbase,--nxcompat,--high-entropy-va -o $P/probe_newdll.exe tests/net_probe/probe_newdll.c -lversion
# W-024: hujjat konvertori profili (--profile convert)
for p in conv_ole conv_url conv_zlib conv_ns; do
    l=""; [ $p = conv_ole ] && l=-lole32
    $CC -O2 -s -Wl,--dynamicbase,--nxcompat,--high-entropy-va -o $P/probe_$p.exe tests/net_probe/probe_$p.c $l
done
set +e

ok=0; total=0
expect() {   # <nom> <kutilgan exit> <"satr1|satr2|…" — chiqishda hammasi bo'lsin> <check_exe argumentlari…>
    name=$1; want=$2; pats=$3; shift 3
    total=$((total + 1))
    out=$(sh tools/check_exe.sh "$@" 2>&1); rc=$?
    good=1
    [ $rc -eq "$want" ] || good=0
    old=$IFS; IFS='|'
    for p in $pats; do printf '%s\n' "$out" | grep -qF -- "$p" || good=0; done
    IFS=$old
    if [ $good -eq 1 ]; then ok=$((ok + 1)); else
        echo "XATO $name: exit $rc (kutilgan $want), kutilgan [$pats], chiqdi:"
        printf '%s\n' "$out" | head -8
    fi
}

expect G1 1 "tarmoq DLL WS2_32"                      $P/probe_import.exe
expect G2 1 "DARVOZA: satr|winhttp|DARVOZA: manba"   --src tests/net_probe $P/probe_loadlib.exe
expect G3 1 "DARVOZA: satr|https://example.com"      $P/probe_url.exe
expect G4 1 "NX_COMPAT yo'q"                         $P/probe_clean.exe
expect G5 0 "darvoza OK"                             --src src dist/YangiAlifbo.exe
# G6/G7 — faqat manba grep (yig'ilmaydi): moniker COM, bufer kuzatuvchisi; NSIS ExecShell + URL
expect G6 1 "CoGetObject|AddClipboardFormatListener" --src tests/net_probe/src_only dist/YangiAlifbo.exe
expect G7 1 "DARVOZA: nsi|ExecShell"                 --setup --nsi tests/net_probe/src_only/probe.nsi dist/YangiAlifbo.exe
# G8 — ikkinchi PE argumenti jim e'tiborsiz qolmaydi (glob ikki fayl bersa)
expect G8 1 "ortiqcha argument"                      dist/YangiAlifbo.exe $P/probe_url.exe
# G9–G12 (W-019): rad etilgan yozish yo'llari manbada; OLEAUT32 o'tadi; boshqa yangi DLL yopadi; RegSetValueEx tushmaydi
expect G9 1 "_SetValue|EM_REPLACESEL|IAccessibleEditableText" --src tests/net_probe/src_only dist/YangiAlifbo.exe
expect G10 0 "darvoza OK|DLL 3/3 ruxsatli"           $P/probe_oleaut.exe
expect G11 1 "yangi DLL VERSION.dll"                 $P/probe_newdll.exe
expect G12 0 "darvoza OK|manba 0"                    --src tests/net_probe/src_ok dist/YangiAlifbo.exe
# G13–G14 (W-022): EM_REPLACESEL — main.c da ikki marta yopadi, bitta marta (Notepad yo'li) o'tadi; boshqa fayl — G9
expect G13 1 "EM_REPLACESEL (W-022|main.c:6"         --src tests/net_probe/src_em2 dist/YangiAlifbo.exe
expect G14 0 "darvoza OK|manba 0"                    --src tests/net_probe/src_em1 dist/YangiAlifbo.exe
# G15–G18 (W-022, 2-aylanish): aylanib o'tish shakllari; SendMessageTimeout ikki marta / boshqa faylda; pastki papkadagi main.c
expect G15 1 "WM_SETTEXT|EM_SETTEXTEX|WM_PASTE|EM_##|0xC2|194" --src tests/net_probe/src_bypass dist/YangiAlifbo.exe
expect G16 1 "SendMessageTimeout (W-022|main.c:7"   --src tests/net_probe/src_smt2 dist/YangiAlifbo.exe
expect G17 1 "SendMessageTimeout (W-022|notepad.c:6" --src tests/net_probe/src_smt_other dist/YangiAlifbo.exe
expect G18 1 "EM_REPLACESEL (W-022|sub/main.c:5"    --src tests/net_probe/src_em_sub dist/YangiAlifbo.exe

# G19–G26 (W-024): --profile convert — kichikroq DLL ro'yxati, faqat 2 ta nomlar fazosi URI, zlib satri; asosiy profil o'zgarmagan
expect G19 1 "yangi DLL ole32.dll"                   --profile convert $P/probe_conv_ole.exe
expect G20 1 "DARVOZA: satr|example.org"             --profile convert $P/probe_conv_url.exe
expect G21 1 "zlib satri|Mark Adler"                 --profile convert $P/probe_conv_zlib.exe
expect G22 0 "darvoza OK|profil convert"             --profile convert $P/probe_conv_ns.exe
expect G23 1 "DARVOZA: satr|openxmlformats"          $P/probe_conv_ns.exe
expect G24 0 "darvoza OK|profil convert|DLL 4/4 ruxsatli|manba 0" --profile convert --src src dist/yangialifbo-convert.exe
expect G25 1 "yangi DLL ole32.dll|yangi DLL ADVAPI32.dll" --profile convert dist/YangiAlifbo.exe
expect G26 1 "noma'lum profil"                       --profile boshqa dist/YangiAlifbo.exe

echo "test_net_gate: $ok/$total o'tdi"
[ $ok -eq $total ]
