#!/bin/sh
# Tarmoq/maxfiylik darvozasi (W-014): PE faylni statik tekshiradi, muammo bo'lsa yig'ish to'xtaydi.
#   sh tools/check_exe.sh [--profile convert] [--src <papka>] [--nsi <setup.nsi>] [--setup] <pe-fayl>   # 0 = toza, 1 = yopildi
# --profile convert (W-024, hujjat konvertori yangialifbo-convert.exe): DLL ro'yxati KICHIKROQ (ole32/OLEAUT32/ADVAPI32 yo'q),
#   satrlar oq ro'yxatiga faqat shu profilda 2 ta aniq nomlar fazosi URI; zlib statik bo'lib qolmasin (satr tekshiruvi).
#   Qolgan barcha tekshiruvlar asosiy exe bilan bir xil.
# 1) importlar: tarmoq DLL denylist; asosiy exe uchun allowlist (yangi DLL — QAT'IY 1, foydalanuvchi roziligi)
# 2) Delay Import Directory bo'sh  3) satrlar (ASCII + UTF-16LE; --setup da o'tkaziladi — NSIS stub o'z URL'iga ega)
# 4) manba grep (--src: C manbasi; --nsi: NSIS skripti — tarmoq/tashqi ishga tushirish)
# 5) DllCharacteristics: exe HIGH_ENTROPY_VA DYNAMIC_BASE NX_COMPAT, setup DYNAMIC_BASE NX_COMPAT
# Yumshatish yo'q: oq ro'yxatlarga faqat aniq nom/satr, sababi journal'da.
OBJDUMP=${OBJDUMP:-x86_64-w64-mingw32-objdump}
if [ -z "$STRINGS" ]; then
    if command -v x86_64-w64-mingw32-strings >/dev/null 2>&1; then STRINGS=x86_64-w64-mingw32-strings; else STRINGS=strings; fi
fi

# 0-bosqichdan oldingi build'ning aniq import ro'yxati (Docker baseline 2026-10-28, journal'da)
# + OLEAUT32.dll — BSTR tozalash (SysStringLen/SysFreeString), W-019 (foydalanuvchi roziligi 2026-10-29, QAT'IY 1)
ALLOW_DLLS="ADVAPI32.dll KERNEL32.dll msvcrt.dll ole32.dll OLEAUT32.dll SHELL32.dll USER32.dll"
DENY_DLLS="ws2_32 wsock32 wininet winhttp urlmon dnsapi iphlpapi mswsock netapi32 websocket webio"
# Satrlar oq ro'yxati — faqat aniq satr (res/app.manifest dpiAware/dpiAwareness xmlns)
ALLOW_STRINGS="http://schemas.microsoft.com/SMI/2005/WindowsSettings
http://schemas.microsoft.com/SMI/2016/WindowsSettings"
STR_RE='(ws2_32|wsock32|wininet|winhttp|urlmon|dnsapi|iphlpapi|mswsock|netapi32|websocket|webio)(\.dll)?|https?://|ftp://'
SRC_RE='LoadLibrary|GetProcAddress|CoGetClassObject|CoCreateInstanceEx|CoCreateInstanceFromApp|CoGetObject|MkParseDisplayName|BindMoniker|URLDownload|InternetOpen|WinHttp|WSAStartup|getaddrinfo|gethostbyname|\bsocket[[:space:]]*\(|ShellExecute|CreateProcess|WinExec|OpenClipboard|GetClipboardData|SetClipboardViewer|AddClipboardFormatListener|OutputDebugString|(^|[^A-Za-z])SetValue|IAccessibleEditableText|WM_SETTEXT|EM_SETTEXTEX|WM_PASTE|EM_##|(Send|Post)Message[A-Za-z]*[[:space:]]*\([^,]*,[[:space:]]*(0[xX]0*[cC]2|194)\b'
# W-019: rad etilgan yozish yo'llari (UIA qiymatni almashtirish, IAccessible2). "(^|[^A-Za-z])SetValue" —
# RegSetValueExW (HKCU\Run, main.c) tushmasin, lekin _SetValue / ->SetValue / SetValue( tushsin
# W-022: EM_REPLACESEL va SendMessageTimeout — faqat Win11 Notepad yo'li uchun: har biri manbada ko'pi bilan 1 marta va faqat
# aynan $src/main.c da (4-qismda alohida tekshiruv, pastki papkadagi main.c emas); ikkinchi marta yoki boshqa fayl — yopiladi.
# Aylanib o'tish shakllari ham yopiladi: WM_SETTEXT, EM_SETTEXTEX, WM_PASTE, makro yopishtirish (EM_##), xabar chaqiruvida
# raqamli 0xC2/194. Cheklov: tekshiruv leksik — chaqiruvdan tashqaridagi raqam (masalan #define orqali) ushlanmaydi
# (jadvallardagi 0xC2 yolg'on topilma bermasin); bu holat kod sharhida (privacy-guard) yopiladi.
# So'z izoh yoki satr ichida bo'lsa ham sanaladi — izohlarda bu nomlarni yozmang.
# NSIS: URL, tashqi dastur/sahifa ochish, yuklab olish plaginlari
NSI_RE='https?://|ftp://|ExecShell|NSISdl|inetc'
# W-024: hujjat konvertori profili (asosiy profil o'zgarmaydi)
CONV_DLLS="KERNEL32.dll msvcrt.dll SHELL32.dll USER32.dll"
CONV_STRINGS="http://schemas.openxmlformats.org/wordprocessingml/2006/main
http://schemas.openxmlformats.org/spreadsheetml/2006/main"
ZLIB_RE='Mark Adler|inflate 1\.|deflate 1\.'

src=""; nsi=""; setup=0; pe=""; profile=main
while [ $# -gt 0 ]; do
    case "$1" in
        --src) src=$2; shift 2 ;;
        --nsi) nsi=$2; shift 2 ;;
        --setup) setup=1; shift ;;
        --profile) profile=$2; shift 2 ;;
        -*) echo "check_exe: noma'lum parametr $1"; exit 1 ;;
        *) [ -z "$pe" ] || { echo "check_exe: ortiqcha argument $1 (bitta PE fayl)"; exit 1; }
           pe=$1; shift ;;
    esac
done
[ -n "$pe" ] && [ -f "$pe" ] || { echo "foydalanish: check_exe.sh [--profile convert] [--src <papka>] [--nsi <setup.nsi>] [--setup] <pe-fayl>"; exit 1; }
case "$profile" in
    main) ;;
    convert) ALLOW_DLLS=$CONV_DLLS; ALLOW_STRINGS="$ALLOW_STRINGS
$CONV_STRINGS" ;;
    *) echo "check_exe: noma'lum profil $profile (main | convert)"; exit 1 ;;
esac
command -v "$OBJDUMP" >/dev/null 2>&1 || { echo "DARVOZA: $OBJDUMP topilmadi"; exit 1; }
command -v "$STRINGS" >/dev/null 2>&1 || { echo "DARVOZA: $STRINGS topilmadi"; exit 1; }

bad=0
gate() { echo "DARVOZA: $*"; bad=1; }
lower() { printf '%s' "$1" | tr 'A-Z' 'a-z'; }

dump=$("$OBJDUMP" -p "$pe" 2>&1) || { echo "DARVOZA: objdump o'qiy olmadi: $pe"; exit 1; }

# 1. Importlar
dlls=$(printf '%s\n' "$dump" | sed -n 's/^[[:space:]]*DLL Name:[[:space:]]*//p' | tr -d '\r')
ndll=0; nallow=0
for d in $dlls; do
    ndll=$((ndll + 1))
    base=$(lower "${d%.*}")
    for x in $DENY_DLLS; do [ "$base" = "$x" ] && gate "tarmoq DLL $d"; done
    if [ $setup -eq 0 ]; then
        ok=0
        for a in $ALLOW_DLLS; do [ "$(lower "$a")" = "$(lower "$d")" ] && ok=1; done
        if [ $ok -eq 1 ]; then nallow=$((nallow + 1)); else gate "yangi DLL $d — QAT'IY 1, foydalanuvchi roziligi"; fi
    fi
done
[ $ndll -gt 0 ] || gate "import jadvali o'qilmadi (DLL Name yo'q)"

# 2. Delay-import: "Entry d <manzil> <hajm> Delay Import Directory" — ikkalasi nol
delay=$(printf '%s\n' "$dump" | awk '/Delay Import Directory/ && $1 == "Entry" { print $3, $4; exit }')
if [ -z "$delay" ]; then
    gate "Delay Import Directory qatori topilmadi (objdump formati?)"
elif printf '%s\n' "$delay" | grep -q '[1-9a-fA-F]'; then
    gate "delay-import bor ($delay)"
fi

# 3. Satrlar (faqat asosiy exe)
nstr=0
if [ $setup -eq 0 ]; then
    # Fail-closed: strings xato bersa yoki ASCII chiqishi bo'sh bo'lsa (har PE'da satr bor) — darvoza yopiladi
    sa=$("$STRINGS" -a "$pe" 2>/dev/null) || gate "strings -a xato bilan tugadi"
    sl=$("$STRINGS" -a -el "$pe" 2>/dev/null) || gate "strings -a -el xato bilan tugadi"
    [ -n "$sa" ] || gate "strings -a chiqishi bo'sh"
    hits=$(printf '%s\n%s\n' "$sa" "$sl" |
        ALLOW_STRINGS="$ALLOW_STRINGS" awk 'BEGIN { n = split(ENVIRON["ALLOW_STRINGS"], al, "\n") }
            { for (k = 1; k <= n; k++) while ((i = index($0, al[k])) > 0) $0 = substr($0, 1, i - 1) substr($0, i + length(al[k])); print }' |
        grep -iaE "$STR_RE")
    if [ -n "$hits" ]; then
        nstr=$(printf '%s\n' "$hits" | wc -l | tr -d ' ')
        printf '%s\n' "$hits" | head -10 | while IFS= read -r h; do echo "DARVOZA: satr $(printf '%s' "$h" | cut -c1-120)"; done
        bad=1
    fi
    if [ "$profile" = convert ]; then   # zlib statik link bo'lib qolmasin (W-028: zlib faqat test binarlarida)
        zh=$(printf '%s\n%s\n' "$sa" "$sl" | grep -aE "$ZLIB_RE")
        if [ -n "$zh" ]; then
            printf '%s\n' "$zh" | head -3 | while IFS= read -r h; do echo "DARVOZA: zlib satri $(printf '%s' "$h" | cut -c1-80)"; done
            nstr=$((nstr + $(printf '%s\n' "$zh" | wc -l | tr -d ' '))); bad=1
        fi
    fi
fi

# 4. Manba
nsrc="—"
if [ -n "$src" ]; then
    [ -d "$src" ] || { echo "DARVOZA: manba papkasi yo'q: $src"; exit 1; }
    s1=$(grep -rnE "$SRC_RE" "$src")
    s2=$(grep -rn 'CoCreateInstance' "$src" | grep -v 'CoCreateInstanceEx' | grep -v 'MY_CLSID_CUIAutomation')
    nsrc=0
    srcd=${src%/}
    for tok in EM_REPLACESEL SendMessageTimeout; do   # W-022: ko'pi bilan 1 marta, faqat aynan $srcd/main.c da
        em=$(grep -rno "$tok" "$srcd")
        [ -n "$em" ] || continue
        emn=$(printf '%s\n' "$em" | wc -l | tr -d ' ')
        emo=$(printf '%s\n' "$em" | awk -F: -v m="$srcd/main.c" '$1 != m')
        if [ "$emn" -gt 1 ] || [ -n "$emo" ]; then
            printf '%s\n' "$em" | while IFS= read -r h; do echo "DARVOZA: manba $tok (W-022: faqat $srcd/main.c, 1 marta) $h"; done
            nsrc=$((nsrc + emn)); bad=1
        fi
    done
    if [ -n "$s1$s2" ]; then
        printf '%s\n%s\n' "$s1" "$s2" | grep -v '^$' | while IFS= read -r h; do echo "DARVOZA: manba $h"; done
        nsrc=$((nsrc + $(printf '%s\n%s\n' "$s1" "$s2" | grep -vc '^$')))
        bad=1
    fi
fi
nnsi="—"
if [ -n "$nsi" ]; then
    [ -f "$nsi" ] || { echo "DARVOZA: NSIS skripti yo'q: $nsi"; exit 1; }
    s3=$(grep -niE "$NSI_RE" "$nsi")
    nnsi=0
    if [ -n "$s3" ]; then
        printf '%s\n' "$s3" | while IFS= read -r h; do echo "DARVOZA: nsi $nsi:$h"; done
        nnsi=$(printf '%s\n' "$s3" | grep -vc '^$')
        bad=1
    fi
fi

# 5. ASLR/DEP
flags=$(printf '%s\n' "$dump" | awk '/^DllCharacteristics/ { on = 1; next } on && /^[ \t]+[A-Z_]+[ \t]*$/ { print $1; next } on { exit }')
if [ $setup -eq 1 ]; then need="DYNAMIC_BASE NX_COMPAT"; else need="HIGH_ENTROPY_VA DYNAMIC_BASE NX_COMPAT"; fi
nf=0; nneed=0
for f in $need; do
    nneed=$((nneed + 1))
    if printf '%s\n' "$flags" | grep -qx "$f"; then nf=$((nf + 1)); else gate "$f yo'q (DllCharacteristics)"; fi
done

if [ $bad -ne 0 ]; then echo "darvoza YOPILDI: $pe"; exit 1; fi
if [ $setup -eq 1 ]; then
    echo "darvoza OK: $pe (DLL $ndll · tarmoq 0 · delay 0 · satr o'tkazildi (--setup) · nsi $nnsi · ASLR/DEP $nf/$nneed)"
else
    [ "$profile" = main ] && pr="" || pr="profil $profile · "
    echo "darvoza OK: $pe (${pr}DLL $nallow/$ndll ruxsatli · delay 0 · satr $nstr · manba $nsrc · ASLR/DEP $nf/$nneed)"
fi
