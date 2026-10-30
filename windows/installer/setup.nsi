; Yangi Alifbo — o'rnatuvchi (NSIS 3)
; Administrator huquqi talab qilinmaydi: foydalanuvchi papkasiga o'rnatiladi.
; Ommaviy (jim) o'rnatish:  YangiAlifbo-Setup.exe /S   (foydalanuvchi birinchi ishga tushishda rozilik oynasini ko'radi)
; Tashkilot nomidan oldindan rozilik: /S /CONSENT=1

Unicode true
!include "MUI2.nsh"
!include "WinMessages.nsh"
!include "FileFunc.nsh"

!define APP_NAME    "Yangi Alifbo"
!define APP_KEY     "YangiAlifbo"
!define APP_EXE     "YangiAlifbo.exe"
!define CONV_EXE    "yangialifbo-convert.exe"        ; hujjat konvertori (W-024)
!define CONV_LNK    "Yangi Alifbo — hujjat öğiriş"   ; Start menyu yorlig'i
!define SENDTO_LNK  "Yangi alifboga öğiriş"          ; Explorer: Yuboriş (Send to) — registrsiz
!define APP_VERSION "1.0.0"
!define PUBLISHER   "Yangi Alifbo"   ; <- ishlab chiqaruvchi nomini shu yerda o'zgartiring
!define UNINST_KEY  "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_KEY}"
!define RUN_KEY     "Software\Microsoft\Windows\CurrentVersion\Run"
!define CMD_EXIT    104
!define CONSENT_VERSION 2           ; src/consent.h dagi CONSENT_VERSION bilan bir xil

Var PreConsent                      ; /CONSENT=<qiymat> — tashkilot oldindan rozilik bergan

Name "${APP_NAME}"
OutFile "..\dist\YangiAlifbo-Setup-${APP_VERSION}.exe"
InstallDir "$LOCALAPPDATA\Programs\${APP_KEY}"
RequestExecutionLevel user
SetCompressor /SOLID lzma
BrandingText "${APP_NAME} ${APP_VERSION} — bepul dastur"
VIProductVersion "1.0.0.0"
VIAddVersionKey /LANG=1033 "ProductName" "${APP_NAME}"
VIAddVersionKey /LANG=1033 "FileDescription" "${APP_NAME} o'rnatuvchisi"
VIAddVersionKey /LANG=1033 "FileVersion" "${APP_VERSION}"
VIAddVersionKey /LANG=1033 "CompanyName" "${PUBLISHER}"
VIAddVersionKey /LANG=1033 "LegalCopyright" "Bepul dastur"

!define MUI_ICON   "..\res\on.ico"
!define MUI_UNICON "..\res\off.ico"
!define MUI_ABORTWARNING

!define MUI_WELCOMEPAGE_TITLE "Yangi alifbo — odatdagidek yozing"
!define MUI_WELCOMEPAGE_TEXT "Dastur fonda işlaydi va siz yozgan harflarni özi almaştiradi:$\r$\n$\r$\n      sh  →  ş          ch  →  ç$\r$\n      o'  →  ö          g'  →  ğ$\r$\n$\r$\nHeç qanday yangi qoida yodlaş şart emas. Bosh harflar ham özgaradi (Sh → Ş, O' → Ö).$\r$\n$\r$\nInglizça söz kerak bölsa (show, check) — harf almaşgandan keyin darhol Backspace bosing.$\r$\n$\r$\nCtrl+Alt+U — yoqiş / öçiriş.$\r$\n$\r$\nButun hujjatni (.docx, .txt) öğiriş — «Yangi Alifbo — hujjat öğiriş» (Start menyusi yoki Explorer'da «Yuboriş»): natija yonidagi yangi faylga yoziladi, asl fayl özgarmaydi.$\r$\n$\r$\nBelgilangan matnni Ctrl+Shift+Y (standart) bilan yangi alifboga öğiriş mumkin: matn faqat şu tugma bosilganda öqiladi va saqlanmaydi.$\r$\n$\r$\nYozganingiz saqlanmaydi va internetga yuborilmaydi. Parol maydoni ba'zan aniqlanmaydi — parol yozişdan oldin Ctrl+Alt+U bilan öçiring. Birinçi işga tuşganda dastur ruxsat söraydi."
!insertmacro MUI_PAGE_WELCOME

!define MUI_COMPONENTSPAGE_NODESC
!define MUI_PAGE_HEADER_TEXT "Sozlamalar"
!define MUI_PAGE_HEADER_SUBTEXT "Kerakli bandlarni belgilang"
!define MUI_COMPONENTSPAGE_TEXT_TOP "Odatda hammasini şu holatda qoldirish tavsiya etiladi."
!define MUI_COMPONENTSPAGE_TEXT_COMPLIST "Tanlang:"
!insertmacro MUI_PAGE_COMPONENTS

!insertmacro MUI_PAGE_INSTFILES

!define MUI_FINISHPAGE_TITLE "Tayyor!"
!define MUI_FINISHPAGE_TEXT "${APP_NAME} örnatildi. Birinçi işga tuşganda dastur nima qilişini tuşuntiradi va ruxsat söraydi. Işlayotganini Ş belgisi bildiradi: ekranning past öng burçagida (^ ostida yaşirin bölişi mumkin)."
!define MUI_FINISHPAGE_RUN "$INSTDIR\${APP_EXE}"
!define MUI_FINISHPAGE_RUN_TEXT "Hozir işga tuşirilsin"
!insertmacro MUI_PAGE_FINISH

!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES

!insertmacro MUI_LANGUAGE "Uzbek"

Function .onInit
  ${GetParameters} $R0
  ClearErrors
  ${GetOptions} $R0 "/CONSENT=" $PreConsent
FunctionEnd

; Ishlab turgan nusxani yopish (yangilashda fayl band bo'lmasligi uchun)
!macro CLOSE_APP
  FindWindow $0 "${APP_KEY}Wnd"
  StrCmp $0 0 +3
    SendMessage $0 ${WM_COMMAND} ${CMD_EXIT} 0
    Sleep 700
!macroend

Section "Dastur (majburiy)" SecMain
  SectionIn RO
  !insertmacro CLOSE_APP
  SetOutPath "$INSTDIR"
  File "..\dist\${APP_EXE}"
  File "..\dist\${CONV_EXE}"
  WriteUninstaller "$INSTDIR\Uninstall.exe"

  CreateShortCut "$SMPROGRAMS\${APP_NAME}.lnk" "$INSTDIR\${APP_EXE}"
  CreateShortCut "$SMPROGRAMS\${CONV_LNK}.lnk" "$INSTDIR\${CONV_EXE}"

  WriteRegStr HKCU "${UNINST_KEY}" "DisplayName" "${APP_NAME}"
  WriteRegStr HKCU "${UNINST_KEY}" "DisplayVersion" "${APP_VERSION}"
  WriteRegStr HKCU "${UNINST_KEY}" "Publisher" "${PUBLISHER}"
  WriteRegStr HKCU "${UNINST_KEY}" "DisplayIcon" "$INSTDIR\${APP_EXE}"
  WriteRegStr HKCU "${UNINST_KEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNINST_KEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
  WriteRegStr HKCU "${UNINST_KEY}" "QuietUninstallString" '"$INSTDIR\Uninstall.exe" /S'
  WriteRegDWORD HKCU "${UNINST_KEY}" "NoModify" 1
  WriteRegDWORD HKCU "${UNINST_KEY}" "NoRepair" 1
  WriteRegDWORD HKCU "${UNINST_KEY}" "EstimatedSize" 320

  ; /CONSENT=1 — exe rozilik oynasini ko'rsatmaydi (tashkilot xodimlarni oldindan xabardor qilgan)
  StrCmp $PreConsent "1" 0 no_preconsent
    CreateDirectory "$APPDATA\${APP_KEY}"
    WriteINIStr "$APPDATA\${APP_KEY}\settings.ini" "main" "Consent" "${CONSENT_VERSION}"
  no_preconsent:
SectionEnd

Section "Kompyuter yoqilganda avtomatik işga tuşsin (tavsiya etiladi)" SecAuto
  WriteRegStr HKCU "${RUN_KEY}" "${APP_KEY}" '"$INSTDIR\${APP_EXE}" /autostart'
SectionEnd

; W-024: hujjatni Explorer'dan öğiriş — "Yuboriş" (Send to) menyusiga yorliq (registrsiz, faqat şu foydalanuvçi)
Section "Explorer: Yuboriş → Yangi alifboga öğiriş" SecSendTo
  CreateShortCut "$SENDTO\${SENDTO_LNK}.lnk" "$INSTDIR\${CONV_EXE}"
SectionEnd

Section /o "Iş stolida yorliq yaratilsin" SecDesk
  CreateShortCut "$DESKTOP\${APP_NAME}.lnk" "$INSTDIR\${APP_EXE}"
SectionEnd

; Jim o'rnatishda (/S) — darhol ishga tushiramiz
Function .onInstSuccess
  IfSilent 0 +2
    Exec '"$INSTDIR\${APP_EXE}" /autostart'
FunctionEnd

Section "Uninstall"
  !insertmacro CLOSE_APP
  DeleteRegValue HKCU "${RUN_KEY}" "${APP_KEY}"
  DeleteRegKey HKCU "${UNINST_KEY}"
  Delete "$SMPROGRAMS\${APP_NAME}.lnk"
  Delete "$DESKTOP\${APP_NAME}.lnk"
  Delete "$SMPROGRAMS\${CONV_LNK}.lnk"
  Delete "$SENDTO\${SENDTO_LNK}.lnk"
  Delete "$INSTDIR\${APP_EXE}"
  Delete "$INSTDIR\${CONV_EXE}"
  Delete "$INSTDIR\Uninstall.exe"
  Delete "$INSTDIR\settings.ini"   ; APPDATA topilmasa main.c settings_path uni exe yoniga yozadi
  RMDir "$INSTDIR"
  ; Foydalanuvchi sozlamalari
  Delete "$APPDATA\${APP_KEY}\settings.ini"
  RMDir "$APPDATA\${APP_KEY}"
SectionEnd
