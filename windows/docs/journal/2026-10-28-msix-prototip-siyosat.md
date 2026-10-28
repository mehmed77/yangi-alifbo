# 2026-10-28 · MSIX prototipi (fayllar) va maxfiylik siyosati loyihasi
Bog'liq: [[STATE]] · [[DECISIONS]] · [[design/msix-prototype]] · [[design/consent-dialog]] · [[STORE-READINESS]]

- **So'rov (foydalanuvchi javoblari):** Store — MSIX, NSIS ham qoladi (W-004); avval hook + StartupTask MSIX ichida prototipda
  sinalsin, hook ishlamasa — to'xta. Siyosat — alohida public `yangi-alifbo-site` (W-005), uz + en loyiha, privacy-guard
  tekshirsin. Rozilik oynasi (W-006 → W-008). SDK lokal (W-007). Parallel Android sessiyasi qoidalari → `windows/CLAUDE.md` 7.
  7 bosqichli reja — xabarda yana yo'q edi (faqat belgi) — kutilmoqda.
- **Hajm:** MSIX prototipi — o'rta (kod o'zgarmaydi); siyosat — o'rta (hujjat); rozilik — katta (dizayn foydalanuvchiga
  ko'rsatildi va tasdiqlandi — W-008).
- **MSIX prototipi:** `packaging/msix/` — `AppxManifest.xml` (runFullTrust, `uap5:StartupTask`), `Assets/*.png` (on.ico'dan),
  `make-assets.sh`, `msix-dev.ps1` (Stage/Register/Status/Unregister), `test-fields.html`. Yo'l: imzosiz loose-file
  `Add-AppxPackage -Register` — Developer Mode kerak, SDK/sertifikat kerak emas.
  Tekshiruv (developer): build `37/37`, manifest XML to'g'ri, PNG 50/44/150, `-Action Stage` exit 0 (exe SHA256 mos),
  `-Action Status` exit 0. Register/Unregister ishga tushirilmadi — foydalanuvchi qadami (M0: NSIS versiyasini o'chirish,
  Developer Mode; Win11 25H2+: Sozlamalar → Tizim → Kengaytirilgan → For developers).
  Hook'ni avtomatik test qilib bo'lmaydi (injected input `LLKHF_INJECTED` o'tkaziladi) — M3–M6 qo'lda.
- **Siyosat:** `site/privacy/index.md` (uz), `en.md`, `site/README.md`. privacy-guard: asosiy da'volar kod bilan tasdiqlandi;
  JIDDIY 2 (aloqa yo'q — email kiritildi; MSIX xatti-harakati fakt sifatida — "[MSIX sinovidan keyin tasdiqlanadi]" belgisi),
  O'RTA 4 (APPDATA zaxira yo'li, Run standart yoqiq + `/autostart`, saqlash muddati — matnga kiritildi; rozilik qatori —
  W-006 kodi tugagach). Nashr — to'xtash nuqtasi (foydalanuvchi matnni ko'rgach, public repo yaratiladi).
- **Kod uchun ochiq:** uninstall `$INSTDIR\settings.ini` ni o'chirmaydi (`setup.nsi:110-112`, APPDATA zaxira yo'li holati).
- **Ochiq qolganlar:** prototip natijalari (foydalanuvchi); 7 bosqichli reja; site README public repoda almashtiriladi.
