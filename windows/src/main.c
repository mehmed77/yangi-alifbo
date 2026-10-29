/*
 * Yangi Alifbo — Windows uchun jonli yozish dasturi.
 *
 * Fonda ishlaydi, foydalanuvchi odatdagidek yozadi:
 *   sh -> ş   ch -> ç   o' -> ö   g' -> ğ   (bosh harflar ham)
 * Konvertatsiyadan keyin darhol Backspace — asl harflar qaytadi (inglizcha "show" uchun).
 * Ctrl+Alt+U — yoqish/o'chirish.
 * Ctrl+Shift+Y (settings.ini ConvertHotkey) — belgilangan matnni yangi alifboga o'girish (2-bosqich, W-018):
 * faqat shu tugma bosilganda, parol/elevated/istisno tekshiruvlaridan keyin UIA TextPattern bilan o'qiladi.
 *
 * Xavfsizlik: parol deb belgilangan maydonlarda (ES_PASSWORD, UIA IsPassword), administrator
 * huquqidagi oynalarda va istisno qilingan dasturlarda konvertatsiya qilmaydi.
 * Rozilik (W-006)siz hook o'rnatilmaydi: birinchi ishga tushishda "Roziman" bosilishi kerak.
 */
#define WIN32_LEAN_AND_MEAN
#ifndef UNICODE
#define UNICODE
#endif
#ifndef _UNICODE
#define _UNICODE
#endif
#define COBJMACROS
#include <windows.h>
#include <shellapi.h>
#include <ole2.h>
#include <uiautomation.h>
#include <wchar.h>
#include "engine.h"
#include "consent.h"
#include "seltext.h"
#include "resource.h"

#define APP_NAME      L"Yangi Alifbo"
#define APP_KEY       L"YangiAlifbo"
#define INJECT_MAGIC  ((ULONG_PTR)0x59414C46)   /* "YALF" — o'zimiz yuborgan tugmalar belgisi */
#define WM_TRAY       (WM_APP + 1)
#define HOTKEY_TOGGLE 1
#define TIMER_REHOOK  1
#define HOTKEY_CONVERT 2
#define WM_CONV_DONE  (WM_APP + 2)        /* worker → UI oqimi: wp = natija kodi, lp = MAKELPARAM(yozilgan, jami) */

/* seltext.h dagi modifikator bitlari Win32 qiymatlari bilan bir xil bo'lishi shart */
#if MOD_ALT != SEL_MOD_ALT
#error "SEL_MOD_ALT != MOD_ALT"
#endif
#if MOD_CONTROL != SEL_MOD_CTRL
#error "SEL_MOD_CTRL != MOD_CONTROL"
#endif
#if MOD_SHIFT != SEL_MOD_SHIFT
#error "SEL_MOD_SHIFT != MOD_SHIFT"
#endif

/* Tartib o'zgarmasin: installer CMD_EXIT = 104 ni yuboradi (setup.nsi); yangilari faqat oxiriga */
enum { CMD_TOGGLE = 100, CMD_UNDO, CMD_AUTOSTART, CMD_RULES, CMD_EXIT, CMD_REVOKE };

/* ---------- Holat ---------- */
static HINSTANCE g_inst;
static HWND      g_wnd;
static HHOOK     g_kbHook, g_msHook;
static Engine    g_engine;
static int       g_enabled = 1;
static int       g_passwordGuard = 1;
static DWORD     g_swallowUpVk;          /* yutilgan tugmaning "qo'yib yuborish" hodisasini ham yutamiz */
static HWND      g_lastFg;
static int       g_fgBlocked;            /* joriy oynada ishlamaslik kerakmi */
static volatile LONG g_inPassword;       /* fokus parol maydonidami (UIA kuzatuvchisi) */
static HANDLE    g_focusEvent, g_quitEvent;
static UINT      g_taskbarCreated;
static HICON     g_icoOn, g_icoOff;
static wchar_t   g_iniPath[MAX_PATH];
static wchar_t   g_exclude[1024];        /* "a.exe;b.exe" — kichik harflarda */
static int       g_consented;            /* "Roziman" bosilgan yoki Consent >= CONSENT_VERSION (faqat UI oqimi) */
static HWND      g_consentDlg;           /* rozilik oynasi ochiq bo'lsa */
static int       g_closing;              /* oyna tashqaridan yopildi (installer CMD_EXIT) — rad emas */
static HANDLE    g_watcher;              /* focus_watcher oqimi (faqat rozilikdan keyin) */

/* Belgilangan matnni o'girish (W-018, W-020) */
static SelHotkey g_convHk;               /* joriy tugma (BAD bo'lsa — standart) */
static int       g_convState;            /* 0 öçiq · 1 işlaydi · 2 band · 3 noto'g'ri satr (standart işlaydi) */
static HANDLE    g_convThread, g_convJob;
static volatile LONG g_convBusy, g_convCancel;
/* UI oqimi yozadi, SetEvent dan keyin faqat worker o'qiydi (g_convBusy bitta ishni kafolatlaydi) */
static struct { HWND fg; DWORD pid; int excel, notepad; unsigned vk; } g_job;
static int       g_convHkHeld;           /* tugma (g_job.vk) hali bosilgan — avtomatik takrori bekor qilmaydi (faqat UI oqimi) */

/* ---------- Sozlamalar ---------- */
static void settings_path(void)
{
    wchar_t dir[MAX_PATH];
    DWORD n = GetEnvironmentVariableW(L"APPDATA", dir, MAX_PATH);
    if (!n || n >= MAX_PATH) { GetModuleFileNameW(NULL, dir, MAX_PATH); wchar_t *s = wcsrchr(dir, L'\\'); if (s) *s = 0; }
    else { wcscat(dir, L"\\" APP_KEY); CreateDirectoryW(dir, NULL); }
    swprintf(g_iniPath, MAX_PATH, L"%ls\\settings.ini", dir);
}

static void settings_load(void)
{
    g_enabled              = GetPrivateProfileIntW(L"main", L"Enabled", 1, g_iniPath);
    g_engine.backspace_undo = GetPrivateProfileIntW(L"main", L"BackspaceUndo", 1, g_iniPath);
    g_passwordGuard        = GetPrivateProfileIntW(L"main", L"PasswordGuard", 1, g_iniPath);
    GetPrivateProfileStringW(L"main", L"ExcludeApps", L"mstsc.exe;vmconnect.exe",
                             g_exclude, 1024, g_iniPath);
    CharLowerW(g_exclude);

    /* ConvertHotkey (W-020): "\x01" = kalit yo'q → standart; 0/off/öçiq/bo'sh → öçiq; noto'g'ri → standart + ogohlantirish.
       128 birlik bufer — 64+ belgili satr kesilmasdan o'qilsin va parse uni rad etsin */
    static const wchar_t def[] = L"" SEL_HK_DEFAULT;
    wchar_t hk[128];
    SelHotkey dh = {0, 0}, h = {0, 0};
    sel_hotkey_parse((const u16char *)def, wcslen(def), &dh);
    GetPrivateProfileStringW(L"main", L"ConvertHotkey", L"\x01", hk, 128, g_iniPath);
    int missing = hk[0] == 1 && !hk[1];
    int r = missing ? SEL_HK_OK : sel_hotkey_parse((const u16char *)hk, wcslen(hk), &h);
    if (missing) h = dh;
    g_convHk = r == SEL_HK_OK ? h : dh;
    g_convState = r == SEL_HK_OK ? 1 : r == SEL_HK_OFF ? 0 : 3;
}

static void settings_save(void)
{
    WritePrivateProfileStringW(L"main", L"Enabled", g_enabled ? L"1" : L"0", g_iniPath);
    WritePrivateProfileStringW(L"main", L"BackspaceUndo", g_engine.backspace_undo ? L"1" : L"0", g_iniPath);
    WritePrivateProfileStringW(L"main", L"PasswordGuard", g_passwordGuard ? L"1" : L"0", g_iniPath);
    wchar_t ex[1024];
    GetPrivateProfileStringW(L"main", L"ExcludeApps", L"", ex, 1024, g_iniPath);
    if (!ex[0]) WritePrivateProfileStringW(L"main", L"ExcludeApps", g_exclude, g_iniPath);
    /* ConvertHotkey: yo'q bo'lsa standart yoziladi; bor bo'lsa (bo'sh = öçiq ham) tegilmaydi */
    GetPrivateProfileStringW(L"main", L"ConvertHotkey", L"\x01", ex, 1024, g_iniPath);
    if (ex[0] == 1 && !ex[1]) WritePrivateProfileStringW(L"main", L"ConvertHotkey", L"" SEL_HK_DEFAULT, g_iniPath);
}

/* ---------- Avtomatik ishga tushish (HKCU\...\Run) ---------- */
#define RUN_KEY L"Software\\Microsoft\\Windows\\CurrentVersion\\Run"

static int autostart_get(void)
{
    HKEY k; DWORD type, size = 0;
    if (RegOpenKeyExW(HKEY_CURRENT_USER, RUN_KEY, 0, KEY_READ, &k) != ERROR_SUCCESS) return 0;
    LONG r = RegQueryValueExW(k, APP_KEY, NULL, &type, NULL, &size);
    RegCloseKey(k);
    return r == ERROR_SUCCESS;
}

static void autostart_set(int on)
{
    HKEY k;
    if (RegOpenKeyExW(HKEY_CURRENT_USER, RUN_KEY, 0, KEY_SET_VALUE, &k) != ERROR_SUCCESS) return;
    if (on) {
        wchar_t exe[MAX_PATH], cmd[MAX_PATH + 32];
        GetModuleFileNameW(NULL, exe, MAX_PATH);
        swprintf(cmd, MAX_PATH + 32, L"\"%ls\" /autostart", exe);
        RegSetValueExW(k, APP_KEY, 0, REG_SZ, (const BYTE *)cmd, (DWORD)((wcslen(cmd) + 1) * sizeof(wchar_t)));
    } else {
        RegDeleteValueW(k, APP_KEY);
    }
    RegCloseKey(k);
}

/* ---------- Joriy oynani tekshirish ---------- */
static int process_blocked(DWORD pid)
{
    static int selfElevated = -1;
    HANDLE h = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, FALSE, pid);
    if (!h) return 1;   /* ochib bo'lmaydigan (tizim) jarayon — tegmaymiz */

    int blocked = 0;

    /* 1) Istisno ro'yxati */
    wchar_t path[MAX_PATH]; DWORD sz = MAX_PATH;
    if (g_exclude[0] && QueryFullProcessImageNameW(h, 0, path, &sz)) {
        wchar_t *name = wcsrchr(path, L'\\'); name = name ? name + 1 : path;
        CharLowerW(name);
        size_t nl = wcslen(name);
        const wchar_t *p = g_exclude;
        while (*p) {
            const wchar_t *e = wcschr(p, L';'); size_t l = e ? (size_t)(e - p) : wcslen(p);
            while (l && p[0] == L' ') { p++; l--; }
            if (l == nl && wcsncmp(p, name, l) == 0) { blocked = 1; break; }
            if (!e) break;
            p = e + 1;
        }
    }

    /* 2) Administrator huquqidagi oyna: Windows bizga u yerga yozishga ruxsat bermaydi,
          shuning uchun tugmani yutib yubormaslik uchun umuman tegmaymiz. */
    if (!blocked) {
        if (selfElevated < 0) {
            HANDLE t; TOKEN_ELEVATION te; DWORD n;
            selfElevated = 0;
            if (OpenProcessToken(GetCurrentProcess(), TOKEN_QUERY, &t)) {
                if (GetTokenInformation(t, TokenElevation, &te, sizeof te, &n)) selfElevated = te.TokenIsElevated != 0;
                CloseHandle(t);
            }
        }
        if (!selfElevated) {
            HANDLE t; TOKEN_ELEVATION te; DWORD n;
            if (OpenProcessToken(h, TOKEN_QUERY, &t)) {
                if (GetTokenInformation(t, TokenElevation, &te, sizeof te, &n) && te.TokenIsElevated) blocked = 1;
                CloseHandle(t);
            } else {
                blocked = 1;
            }
        }
    }
    CloseHandle(h);
    return blocked;
}

static void check_foreground(void)
{
    HWND fg = GetForegroundWindow();
    if (fg == g_lastFg) return;
    g_lastFg = fg;
    engine_reset(&g_engine);
    DWORD pid = 0;
    GetWindowThreadProcessId(fg, &pid);
    g_fgBlocked = !fg || process_blocked(pid);
    if (g_focusEvent) SetEvent(g_focusEvent);
}

/* Klassik Win32 parol maydoni (ES_PASSWORD) — tez tekshiruv */
static int win32_password_focused(void)
{
    GUITHREADINFO gi; gi.cbSize = sizeof gi;
    if (!GetGUIThreadInfo(GetWindowThreadProcessId(GetForegroundWindow(), NULL), &gi) || !gi.hwndFocus) return 0;
    return (GetWindowLongW(gi.hwndFocus, GWL_STYLE) & ES_PASSWORD) != 0;
}

/* ---------- Parol maydonini kuzatuvchi (UI Automation, alohida oqim) ----------
   Faqat fokus o'zgarganda (sichqoncha bosilishi, Tab, Enter, oyna almashishi) tekshiradi,
   shuning uchun doimiy yuklama yo'q. Brauzerlardagi parol maydonlarini ham (parol deb belgilangan bo'lsa) taniydi. */
static const CLSID MY_CLSID_CUIAutomation = {0xff48dba4, 0x60ef, 0x4201, {0xaa, 0x87, 0x54, 0x10, 0x3e, 0xef, 0x59, 0x4e}};
static const IID   MY_IID_IUIAutomation   = {0x30cbe57d, 0xd9d0, 0x452a, {0xab, 0x13, 0x7a, 0xc5, 0xac, 0x48, 0x25, 0xee}};

static void uia_check(IUIAutomation *uia)
{
    IUIAutomationElement *el = NULL;
    BOOL pw = FALSE;
    if (uia && SUCCEEDED(IUIAutomation_GetFocusedElement(uia, &el)) && el) {
        IUIAutomationElement_get_CurrentIsPassword(el, &pw);
        IUIAutomationElement_Release(el);
    }
    InterlockedExchange(&g_inPassword, pw ? 1 : 0);
}

static DWORD WINAPI focus_watcher(LPVOID unused)
{
    (void)unused;
    IUIAutomation *uia = NULL;
    CoInitializeEx(NULL, COINIT_MULTITHREADED);
    CoCreateInstance(&MY_CLSID_CUIAutomation, NULL, CLSCTX_INPROC_SERVER, &MY_IID_IUIAutomation, (void **)&uia);
    HANDLE waits[2] = { g_quitEvent, g_focusEvent };
    for (;;) {
        DWORD r = WaitForMultipleObjects(2, waits, FALSE, INFINITE);
        if (r != WAIT_OBJECT_0 + 1) break;
        Sleep(40);                         /* fokus joyiga o'rnashsin */
        uia_check(uia);
        /* Sahifa yuklanib fokus keyinroq ko'chishi mumkin — yana bir marta */
        r = WaitForMultipleObjects(2, waits, FALSE, 300);
        if (r == WAIT_OBJECT_0) break;
        if (r == WAIT_TIMEOUT) uia_check(uia);
        else SetEvent(g_focusEvent);       /* yangi signal — qayta aylanamiz */
    }
    if (uia) IUIAutomation_Release(uia);
    CoUninitialize();
    return 0;
}

/* ---------- Tugmalarni yuborish ---------- */
static void send_action(const Action *a)
{
    INPUT in[12];
    int n = 0;
    ZeroMemory(in, sizeof in);
    for (int i = 0; i < a->backspaces && n < 10; i++) {
        in[n].type = INPUT_KEYBOARD; in[n].ki.wVk = VK_BACK; in[n].ki.dwExtraInfo = INJECT_MAGIC; n++;
        in[n].type = INPUT_KEYBOARD; in[n].ki.wVk = VK_BACK; in[n].ki.dwFlags = KEYEVENTF_KEYUP; in[n].ki.dwExtraInfo = INJECT_MAGIC; n++;
    }
    for (int i = 0; i < a->outlen; i++) {
        in[n].type = INPUT_KEYBOARD; in[n].ki.wScan = (WORD)a->out[i]; in[n].ki.dwFlags = KEYEVENTF_UNICODE; in[n].ki.dwExtraInfo = INJECT_MAGIC; n++;
        in[n].type = INPUT_KEYBOARD; in[n].ki.wScan = (WORD)a->out[i]; in[n].ki.dwFlags = KEYEVENTF_UNICODE | KEYEVENTF_KEYUP; in[n].ki.dwExtraInfo = INJECT_MAGIC; n++;
    }
    SendInput((UINT)n, in, sizeof(INPUT));
}

/* Bosilgan tugma qaysi belgini beradi — foydalanuvchining joriy klaviatura tilida */
static u32char key_to_char(DWORD vk, DWORD scan, int altgr)
{
    BYTE ks[256];
    wchar_t buf[8];
    ZeroMemory(ks, sizeof ks);
    if (GetAsyncKeyState(VK_SHIFT) & 0x8000) { ks[VK_SHIFT] = 0x80; ks[VK_LSHIFT] = 0x80; }
    if (GetKeyState(VK_CAPITAL) & 1) ks[VK_CAPITAL] = 0x01;
    if (altgr) { ks[VK_CONTROL] = ks[VK_LCONTROL] = ks[VK_MENU] = ks[VK_RMENU] = 0x80; }

    HKL hkl = GetKeyboardLayout(GetWindowThreadProcessId(GetForegroundWindow(), NULL));
    /* 0x4 — klaviatura holatini (dead key) o'zgartirmaslik (Windows 10 1607+) */
    int r = ToUnicodeEx(vk, scan, ks, buf, 8, 0x4, hkl);
    if (r != 1) return 0;
    if (buf[0] < 0x20 || (buf[0] >= 0xD800 && buf[0] <= 0xDFFF)) return 0;
    return buf[0];
}

static int is_nav_key(DWORD vk)
{
    switch (vk) {
    case VK_LEFT: case VK_RIGHT: case VK_UP: case VK_DOWN:
    case VK_HOME: case VK_END: case VK_PRIOR: case VK_NEXT:
    case VK_DELETE: case VK_INSERT: case VK_RETURN: case VK_TAB: case VK_ESCAPE:
        return 1;
    }
    return 0;
}

static int is_modifier(DWORD vk)
{
    switch (vk) {
    case VK_SHIFT: case VK_LSHIFT: case VK_RSHIFT: case VK_CAPITAL:
    case VK_CONTROL: case VK_LCONTROL: case VK_RCONTROL:
    case VK_MENU: case VK_LMENU: case VK_RMENU:
    case VK_NUMLOCK: case VK_SCROLL:
        return 1;
    }
    return 0;
}

static LRESULT CALLBACK kb_proc(int code, WPARAM wp, LPARAM lp)
{
    if (code != HC_ACTION) return CallNextHookEx(g_kbHook, code, wp, lp);
    const KBDLLHOOKSTRUCT *k = (const KBDLLHOOKSTRUCT *)lp;
    if (k->dwExtraInfo == INJECT_MAGIC || (k->flags & LLKHF_INJECTED))
        return CallNextHookEx(g_kbHook, code, wp, lp);

    int down = (wp == WM_KEYDOWN || wp == WM_SYSKEYDOWN);
    /* jismoniy tugma — o'girish bekor (tugmaning o'z avtomatik takroridan tashqari) */
    if (g_convBusy && sel_key_cancels(k->vkCode, down, is_modifier(k->vkCode), g_job.vk, &g_convHkHeld))
        InterlockedExchange(&g_convCancel, 1);
    if (!down) {
        if (g_swallowUpVk && k->vkCode == g_swallowUpVk) { g_swallowUpVk = 0; return 1; }
        return CallNextHookEx(g_kbHook, code, wp, lp);
    }
    if (!g_enabled || is_modifier(k->vkCode)) return CallNextHookEx(g_kbHook, code, wp, lp);

    check_foreground();
    if (k->vkCode == VK_TAB || k->vkCode == VK_RETURN) SetEvent(g_focusEvent);

    int altgr = (GetAsyncKeyState(VK_RMENU) & 0x8000) != 0;
    int ctrl  = (GetAsyncKeyState(VK_CONTROL) & 0x8000) != 0;
    int alt   = (GetAsyncKeyState(VK_LMENU) & 0x8000) != 0;
    int win   = (GetAsyncKeyState(VK_LWIN) & 0x8000) || (GetAsyncKeyState(VK_RWIN) & 0x8000);

    if (g_fgBlocked || win || alt || (ctrl && !altgr) || is_nav_key(k->vkCode)
        || (g_passwordGuard && (g_inPassword || win32_password_focused()))) {
        engine_reset(&g_engine);
        return CallNextHookEx(g_kbHook, code, wp, lp);
    }

    Action a;
    if (k->vkCode == VK_BACK) {
        a = engine_backspace(&g_engine);
    } else {
        u32char ch = key_to_char(k->vkCode, k->scanCode, altgr);
        if (!ch) { engine_reset(&g_engine); return CallNextHookEx(g_kbHook, code, wp, lp); }
        a = engine_char(&g_engine, ch);
    }

    if (a.consume) {
        send_action(&a);
        g_swallowUpVk = k->vkCode;
        return 1;
    }
    return CallNextHookEx(g_kbHook, code, wp, lp);
}

static LRESULT CALLBACK ms_proc(int code, WPARAM wp, LPARAM lp)
{
    if (code == HC_ACTION && (wp == WM_LBUTTONDOWN || wp == WM_RBUTTONDOWN || wp == WM_MBUTTONDOWN)) {
        engine_reset(&g_engine);          /* kursor boshqa joyga ko'chgan bo'lishi mumkin */
        g_lastFg = NULL;                  /* keyingi tugmada oynani qayta tekshiramiz */
        if (g_focusEvent) SetEvent(g_focusEvent);
        if (g_convBusy) InterlockedExchange(&g_convCancel, 1);   /* sichqoncha — o'girish bekor */
    }
    return CallNextHookEx(g_msHook, code, wp, lp);
}

static void hooks_install(void)
{
    if (!g_consented) return;             /* yagona himoya nuqtasi: timer va uyg'onish ham shu orqali o'tadi */
    if (g_kbHook) UnhookWindowsHookEx(g_kbHook);
    if (g_msHook) UnhookWindowsHookEx(g_msHook);
    g_kbHook = SetWindowsHookExW(WH_KEYBOARD_LL, kb_proc, g_inst, 0);
    g_msHook = SetWindowsHookExW(WH_MOUSE_LL, ms_proc, g_inst, 0);
    engine_reset(&g_engine);
}

/* ---------- Tray ikonka ---------- */
static void tray_update(DWORD msg, const wchar_t *balloonTitle, const wchar_t *balloonText)
{
    NOTIFYICONDATAW nid;
    ZeroMemory(&nid, sizeof nid);
    nid.cbSize = sizeof nid;
    nid.hWnd = g_wnd;
    nid.uID = 1;
    nid.uFlags = NIF_ICON | NIF_TIP | NIF_MESSAGE;
    nid.uCallbackMessage = WM_TRAY;
    nid.hIcon = g_enabled ? g_icoOn : g_icoOff;
    swprintf(nid.szTip, 128, L"Yangi alifbo — %ls\nCtrl+Alt+U: yoqiş / öçiriş",
             g_enabled ? L"yoqilgan" : L"öçirilgan");
    if (balloonText) {
        nid.uFlags |= NIF_INFO;
        nid.dwInfoFlags = NIIF_INFO | NIIF_NOSOUND;
        wcsncpy(nid.szInfoTitle, balloonTitle, 63);
        wcsncpy(nid.szInfo, balloonText, 255);
    }
    Shell_NotifyIconW(msg, &nid);
}

static void set_enabled(int on, int notify)
{
    g_enabled = on;
    engine_reset(&g_engine);
    settings_save();
    tray_update(NIM_MODIFY, APP_NAME,
                notify ? (on ? L"Yoqildi: sh → ş, ch → ç, o' → ö, g' → ğ"
                             : L"Öçirildi. Qayta yoqiş: Ctrl+Alt+U") : NULL);
}

/* ---------- Belgilangan matnni o'girish (2-bosqich, W-018) ----------
   UI oqimi (conv_start) faqat tez tekshiruvlar qiladi va ishni worker'ga beradi; barcha UIA chaqiruvlari conv_worker
   oqimida (o'z IUIAutomation nusxasi, MTA). Tartib fail-closed: parol/elevated/istisno tekshiruvlari va sel_decide == SEL_GO
   bo'lmaguncha matn o'qilmaydi. Foydalanuvchi matni faqat xotirada, ish tugashi bilan tozalanadi; xabarlarda — yo'q. */
static const CLSID MY_CLSID_CUIAutomation8 = {0xe22ad333, 0xb25f, 0x460c, {0x83, 0xd0, 0x05, 0x81, 0x10, 0x73, 0x95, 0xc9}};
static const IID   MY_IID_IUIAutomation2   = {0x34723aff, 0x0c9d, 0x49d0, {0x98, 0x96, 0x7a, 0xb5, 0x2d, 0xf8, 0xcd, 0x8a}};
static const IID   MY_IID_IUIAutomationTextPattern = {0x32eba289, 0x3583, 0x42c9, {0x9c, 0x59, 0x3b, 0x6d, 0x9a, 0x1e, 0x9b, 0x6a}};
#define SEL_UIA_CONN_MS 1000            /* boshlang'ich; faqat Q8 o'lchovidan keyin o'zgaradi */
#define SEL_UIA_TX_MS   3000
#define SEL_LAZY_MS     150             /* Chromium: birinchi tanlov bo'sh bo'lishi mumkin — bir marta qayta */
#define SEL_MODS_MS     2000            /* modifikatorlar qo'yib yuborilishini kutish */
#define SEL_CONFIRM_MS  1000            /* ilova yozib bo'lganini kutish (har segment) */
#define SEL_RANGES_MS   3000            /* 10-qadam (barcha oraliqlar) umumiy chegarasi; oshsa — M_TIMEOUT, heç narsa yozilmaydi */
#ifndef UIA_E_TIMEOUT
#define UIA_E_TIMEOUT ((HRESULT)0x80131505)
#endif
#ifndef UIA_TextPatternId
#define UIA_TextPatternId 10014
#endif

static IUIAutomation *g_convUia;         /* faqat worker oqimi */

/* BSTR: avval tozalash, keyin bo'shatish — OLEAUT32 (W-019) faqat shu yerda */
static void bstr_wipe_free(BSTR b)
{
    if (b) { SecureZeroMemory(b, SysStringLen(b) * sizeof(WCHAR)); SysFreeString(b); }
}

/* Balloon: kod → yangi alifbodagi xabar ({hk} — tugma nomi, %u — sonlar); foydalanuvchi matni hech qachon */
static void conv_message(int code, unsigned done, unsigned total)
{
    char hk[32], u8[512];
    wchar_t w[256];
    size_t need = 0;
    sel_hotkey_format(g_convHk, hk, sizeof hk);
    size_t n = sel_message_fill(code, hk, done, total, u8, sizeof u8);
    if (!n || engine_utf8_to16(u8, n, (u16char *)w, 255, 0, &need, NULL) != ENGINE_OK) return;
    w[need] = 0;
    tray_update(NIM_MODIFY, L"Yangi alifbo", w);
}

/* Menyu va "Qoidalar" uchun tugma nomi (UTF-16) */
static void conv_hk_text(wchar_t *out, size_t cap)
{
    char hk[32];
    size_t need = 0, n = sel_hotkey_format(g_convHk, hk, sizeof hk);
    out[0] = 0;
    if (n && engine_utf8_to16(hk, n, (u16char *)out, cap - 1, 0, &need, NULL) == ENGINE_OK) out[need] = 0;
}

/* RegisterHotKey natijasi tekshiriladi (W-011): band — balloon va menyuda "tugma band", jim işlamay qolmaydi */
static void conv_register(void)
{
    if (g_convState == 0) return;
    int bad = g_convState == 3;
    if (!RegisterHotKey(g_wnd, HOTKEY_CONVERT, g_convHk.mods | MOD_NOREPEAT, g_convHk.vk)) {
        g_convState = 2;                       /* 1409 (ERROR_HOTKEY_ALREADY_REGISTERED) va boshqa xato */
        conv_message(SEL_M_HK_BUSY, 0, 0);
        return;
    }
    if (bad) conv_message(SEL_M_HK_BAD, 0, 0);
}

static int process_is(DWORD pid, const wchar_t *exe)
{
    HANDLE h = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, FALSE, pid);
    wchar_t path[MAX_PATH]; DWORD sz = MAX_PATH;
    int r = 0;
    if (!h) return 0;
    if (QueryFullProcessImageNameW(h, 0, path, &sz)) {
        wchar_t *name = wcsrchr(path, L'\\'); name = name ? name + 1 : path;
        r = lstrcmpiW(name, exe) == 0;
    }
    CloseHandle(h);
    return r;
}

/* UI oqimi, tez (< 5 ms): oyna, elevated/istisno, ES_PASSWORD, g_inPassword → ish yoki darhol xabar */
static void conv_start(void)
{
    if (InterlockedCompareExchange(&g_convBusy, 1, 0) != 0) return;   /* bitta ish */
    engine_reset(&g_engine);
    InterlockedExchange(&g_convCancel, 0);
    SelFacts f;
    ZeroMemory(&f, sizeof f);
    f.sel_count = 1;                           /* tanlov hali so'ralmagan — faqat oldingi to'siqlar */
    HWND fg = GetForegroundWindow();
    DWORD pid = 0;
    if (!fg) f.fg_none = 1;
    else { GetWindowThreadProcessId(fg, &pid); f.fg_blocked = process_blocked(pid); }
    f.win32_password = win32_password_focused();
    f.watcher_password = g_inPassword != 0;
    int code = sel_decide(&f);
    if (code == SEL_GO && (!g_convJob || !g_convThread)) code = SEL_M_NOUIA;
    if (code != SEL_GO) {
        conv_message(code, 0, 0);
        InterlockedExchange(&g_convBusy, 0);
        return;
    }
    g_job.fg = fg; g_job.pid = pid; g_job.vk = g_convHk.vk;
    g_job.excel = process_is(pid, L"excel.exe");
    g_job.notepad = process_is(pid, L"notepad.exe");      /* W-022: yozish yo'li (conv_notepad_edit) */
    g_convHkHeld = 1;                          /* WM_HOTKEY tugma bosilganda keladi */
    SetEvent(g_convJob);
}

/* ----- worker ----- */
typedef struct {
    IUIAutomationElement     *focus;   /* fokus elementi (9-qadam: o'shami) */
    IUIAutomationTextPattern *tp;
    IUIAutomationTextRange   *sel;     /* joriy tanlov oralig'i */
    u16char                  *text;    /* o'qilgan tanlov (o'z buferimiz) */
    size_t                    n;
    int                       timeout; /* UIA_E_TIMEOUT uchradi */
    ULONGLONG                 deadline;/* 10-qadam (oraliqlar, Model C qidiruvi) tugashi kerak bo'lgan vaqt (GetTickCount64) */
} ConvCtx;

static int conv_ok(ConvCtx *c, HRESULT hr)
{
    if (hr == (HRESULT)UIA_E_TIMEOUT) c->timeout = 1;
    return SUCCEEDED(hr);
}

static int conv_cancelled(void)
{
    return g_convCancel || WaitForSingleObject(g_quitEvent, 0) == WAIT_OBJECT_0;
}

/* Yagona o'qish nuqtasi: faqat sel_decide(f) == SEL_GO bo'lsa (tekshiruvlarsiz hech qachon). Nusxa o'z buferimizga,
   BSTR darhol tozalanadi. *out — malloc; chaqiruvchi sel_wipe + free qiladi. */
static HRESULT conv_read(ConvCtx *c, IUIAutomationTextRange *r, const SelFacts *f, int max, u16char **out, size_t *n)
{
    BSTR b = NULL;
    *out = NULL; *n = 0;
    if (!r || sel_decide(f) != SEL_GO) return E_ACCESSDENIED;
    HRESULT hr = IUIAutomationTextRange_GetText(r, max, &b);
    if (!conv_ok(c, hr)) { bstr_wipe_free(b); return FAILED(hr) ? hr : E_FAIL; }
    size_t len = b ? SysStringLen(b) : 0;
    u16char *buf = (u16char *)malloc((len ? len : 1) * sizeof(u16char));
    if (!buf) { bstr_wipe_free(b); return E_OUTOFMEMORY; }
    if (len) memcpy(buf, b, len * sizeof(u16char));
    bstr_wipe_free(b);
    *out = buf; *n = len;
    return S_OK;
}

static void conv_free_text(u16char *t, size_t n)
{
    if (t) { sel_wipe(t, n * sizeof(u16char)); free(t); }
}

/* Oraliq matni aynan pre[0..p) + s[0..n) mi (p — ro'yxat raqami, odatda 0); typed — s qismida sel_typed_eq
   (11-qadam tasdig'i: Word AutoCorrect qo'shtirnog'i, 2026-10-29 qo'lda sinov) */
static int conv_range_is2(ConvCtx *c, IUIAutomationTextRange *r, const SelFacts *f, const u16char *pre, size_t p,
                          const u16char *s, size_t n, int typed)
{
    u16char *t; size_t tn;
    if (FAILED(conv_read(c, r, f, (int)(p + n) + 1, &t, &tn))) return 0;
    int eq = tn == p + n && (p == 0 || memcmp(t, pre, p * sizeof(u16char)) == 0);
    for (size_t i = 0; eq && i < n; i++) eq = typed ? sel_typed_eq(t[p + i], s[i]) : t[p + i] == s[i];
    conv_free_text(t, tn);
    return eq;
}

static int conv_range_is(ConvCtx *c, IUIAutomationTextRange *r, const SelFacts *f, const u16char *s, size_t n)
{
    return conv_range_is2(c, r, f, NULL, 0, s, n, 0);
}

/* Segment oralig'i tasdig'i (10-qadam): oraliq aynan len Character birligi, matni == c->text[off - p, off + len).
   p > 0 faqat oraliq boshida Character birligida sanalmaydigan, lekin o'qilgan matnda bor belgilar bo'lsa — Word avtomatik
   ro'yxat raqami ("4. "): abzas boshidan boshlangan oraliq matniga u doim qo'shiladi. Raqam o'sha qatorda (qator
   ajratuvchisiz — sel_label_ok); u yozilmaydi — ilova uni abzas formati sifatida saqlaydi. */
static int conv_range_match(ConvCtx *c, IUIAutomationTextRange *r, const SelFacts *f, size_t off, size_t len, size_t *p)
{
    u16char *t; size_t tn, q;
    int eq = 0;
    if (FAILED(conv_read(c, r, f, (int)(len + SEL_LABEL_MAX) + 1, &t, &tn))) return 0;
    if (tn >= len && sel_label_ok(c->text, off, q = tn - len) && memcmp(t, c->text + off - q, tn * sizeof(u16char)) == 0) {
        eq = 1;
        *p = q;
    }
    conv_free_text(t, tn);
    return eq;
}

static int conv_pid(IUIAutomationElement *el, DWORD *pid)
{
    int p = 0;
    if (FAILED(IUIAutomationElement_get_CurrentProcessId(el, &p))) return 0;
    *pid = (DWORD)p;
    return 1;
}

/* 1–4-qadamlar: fokus elementi shu jarayondami, parol emasmi, TextPattern (fokusda yoki ≤ 3 ota-elementda, shu pid ichida) */
static void conv_find(ConvCtx *c, SelFacts *f)
{
    IUIAutomationElement *el = NULL, *cur;
    IUIAutomationTreeWalker *w = NULL;
    DWORD pid = 0;
    BOOL pw = FALSE;
    if (!conv_ok(c, IUIAutomation_GetFocusedElement(g_convUia, &el)) || !el) { f->uia_failed = 1; return; }
    if (!conv_pid(el, &pid)) { f->uia_failed = 1; IUIAutomationElement_Release(el); return; }
    if (pid != g_job.pid) { f->pid_mismatch = 1; IUIAutomationElement_Release(el); return; }
    if (!conv_ok(c, IUIAutomationElement_get_CurrentIsPassword(el, &pw))) { f->uia_failed = 1; IUIAutomationElement_Release(el); return; }
    if (pw) { f->focus_password = 1; IUIAutomationElement_Release(el); return; }
    c->focus = el;

    cur = el;
    IUIAutomationElement_AddRef(cur);
    for (int depth = 0;; depth++) {
        IUIAutomationTextPattern *tp = NULL;
        HRESULT hr = IUIAutomationElement_GetCurrentPatternAs(cur, UIA_TextPatternId, &MY_IID_IUIAutomationTextPattern, (void **)&tp);
        if (conv_ok(c, hr) && tp) {
            enum SupportedTextSelection sts = SupportedTextSelection_None;
            pw = FALSE;
            if (!conv_ok(c, IUIAutomationElement_get_CurrentIsPassword(cur, &pw))) f->uia_failed = 1;
            else if (pw) f->pattern_password = 1;
            else if (!conv_ok(c, IUIAutomationTextPattern_get_SupportedTextSelection(tp, &sts)) || sts == SupportedTextSelection_None)
                f->no_text_selection = 1;
            c->tp = tp;
            break;
        }
        IUIAutomationElement *par = NULL;
        if (depth == 3 || (!w && !conv_ok(c, IUIAutomation_get_ControlViewWalker(g_convUia, &w))) || !w
            || !conv_ok(c, IUIAutomationTreeWalker_GetParentElement(w, cur, &par)) || !par) break;
        IUIAutomationElement_Release(cur);
        cur = par;
        if (!conv_pid(cur, &pid) || pid != g_job.pid) break;   /* boshqa jarayon elementiga o'tilmaydi */
    }
    IUIAutomationElement_Release(cur);
    if (w) IUIAutomationTreeWalker_Release(w);
    if (!c->tp && !f->uia_failed) f->no_pattern = 1;
}

/* Joriy tanlov: 1 ta bo'sh bo'lmagan oraliq → *out; aks holda soni (0 — yo'q yoki bo'sh) */
static int conv_get_selection(ConvCtx *c, IUIAutomationTextRange **out)
{
    IUIAutomationTextRangeArray *arr = NULL;
    int len = 0;
    *out = NULL;
    if (!conv_ok(c, IUIAutomationTextPattern_GetSelection(c->tp, &arr)) || !arr) return 0;
    if (!conv_ok(c, IUIAutomationTextRangeArray_get_Length(arr, &len))) len = 0;
    if (len == 1) {
        IUIAutomationTextRange *r = NULL;
        int cmp = 0;
        if (conv_ok(c, IUIAutomationTextRangeArray_GetElement(arr, 0, &r)) && r
            && conv_ok(c, IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_Start, r, TextPatternRangeEndpoint_End, &cmp))
            && cmp != 0) *out = r;
        else { if (r) IUIAutomationTextRange_Release(r); len = 0; }
    }
    IUIAutomationTextRangeArray_Release(arr);
    return len < 0 ? 0 : len;
}

/* 5-qadam: tanlov; bo'sh bo'lsa SEL_LAZY_MS dan keyin bir marta qayta */
static void conv_selection(ConvCtx *c, SelFacts *f)
{
    for (int attempt = 0; attempt < 2; attempt++) {
        f->sel_count = conv_get_selection(c, &c->sel);
        if (f->sel_count != 0 || c->timeout) return;
        if (attempt == 0 && WaitForSingleObject(g_quitEvent, SEL_LAZY_MS) == WAIT_OBJECT_0) return;
    }
}

/* 8-qadam: Ctrl/Shift/Alt/Win va tugma qo'yib yuborilguncha (soxta KEYUP yuborilmaydi) */
static int conv_wait_keys(void)
{
    for (int t = 0; t <= SEL_MODS_MS; t += 15) {
        if (!(GetAsyncKeyState(VK_CONTROL) & 0x8000) && !(GetAsyncKeyState(VK_SHIFT) & 0x8000) && !(GetAsyncKeyState(VK_MENU) & 0x8000)
            && !(GetAsyncKeyState(VK_LWIN) & 0x8000) && !(GetAsyncKeyState(VK_RWIN) & 0x8000)
            && !(GetAsyncKeyState((int)g_job.vk) & 0x8000)) return 1;
        if (WaitForSingleObject(g_quitEvent, 15) == WAIT_OBJECT_0) return 0;
    }
    return 0;
}

/* 9-qadam: oyna, fokus elementi va tanlov matni o'zgarmaganmi; yangi tanlov oralig'i c->sel ga */
/* Oyna va fokus elementi o'shami (9-qadam, har segment va har yozish bo'lagidan oldin); xato/timeout — yo'q (fail-closed) */
static int conv_same_focus(ConvCtx *c)
{
    IUIAutomationElement *el = NULL;
    BOOL same = FALSE;
    if (GetForegroundWindow() != g_job.fg || !c->focus) return 0;
    if (!conv_ok(c, IUIAutomation_GetFocusedElement(g_convUia, &el)) || !el) return 0;
    if (!conv_ok(c, IUIAutomation_CompareElements(g_convUia, c->focus, el, &same))) same = FALSE;
    IUIAutomationElement_Release(el);
    return same != FALSE;
}

static int conv_recheck(ConvCtx *c, const SelFacts *f)
{
    IUIAutomationTextRange *r = NULL;
    if (!conv_same_focus(c) || conv_get_selection(c, &r) != 1 || !r) { if (r) IUIAutomationTextRange_Release(r); return 0; }
    if (!conv_range_is(c, r, f, c->text, c->n)) { IUIAutomationTextRange_Release(r); return 0; }
    IUIAutomationTextRange_Release(c->sel);
    c->sel = r;
    return 1;
}

/* Tanlov boshidan off birlik keyin, len birlikli oraliq (Character birligi). moved aynan so'ralgan bo'lishi shart;
   oraliq tanlovdan tashqariga chiqmaydi (oxiri ≤ tanlov oxiri) — tanlovdan tashqari matn o'qilmasin. */
static IUIAutomationTextRange *conv_range_at(ConvCtx *c, size_t off, size_t len)
{
    IUIAutomationTextRange *r = NULL;
    int moved = 0, cmp = 1;
    if (!conv_ok(c, IUIAutomationTextRange_Clone(c->sel, &r)) || !r) return NULL;
    if (!conv_ok(c, IUIAutomationTextRange_MoveEndpointByRange(r, TextPatternRangeEndpoint_End, r, TextPatternRangeEndpoint_Start))) goto bad;
    if (off) {   /* boshi suriladi — yig'ilgan oxiri ham birga ko'chadi */
        if (!conv_ok(c, IUIAutomationTextRange_MoveEndpointByUnit(r, TextPatternRangeEndpoint_Start, TextUnit_Character, (int)off, &moved))
            || moved != (int)off) goto bad;
    }
    if (!conv_ok(c, IUIAutomationTextRange_MoveEndpointByUnit(r, TextPatternRangeEndpoint_End, TextUnit_Character, (int)len, &moved))
        || moved != (int)len) goto bad;
    if (!conv_ok(c, IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_End, c->sel, TextPatternRangeEndpoint_End, &cmp))
        || cmp > 0) goto bad;
    return r;
bad:
    IUIAutomationTextRange_Release(r);
    return NULL;
}

/* Model C uchun: tanlov boshidan x Character birligi oralig'idagi matn uzunligi (≤ max birlik o'qiladi); -1 — oraliq yo'q
   (tanlovdan tashqari) yoki xato. Matnning o'zi darhol tozalanadi — faqat uzunlik kerak. */
static long conv_prefix_len(ConvCtx *c, const SelFacts *f, size_t x, size_t max)
{
    IUIAutomationTextRange *r = conv_range_at(c, 0, x);
    u16char *t; size_t tn;
    if (!r) return -1;
    HRESULT hr = conv_read(c, r, f, (int)max, &t, &tn);
    IUIAutomationTextRange_Release(r);
    if (FAILED(hr)) return -1;
    conv_free_text(t, tn);
    return (long)tn;
}

/* 10-qadam: segment oralig'i, har biri matn tasdig'i bilan. Model A — UTF-16 ofset (oldingi segmentda topilgan siljish
   *shift bilan); Model B — kod nuqtalari; Model C — o'qilgan matnda bor, lekin Character birligida sanalmaydigan belgilar
   (Word avtomatik ro'yxat raqamlari "1. " — 2026-10-29 qo'lda sinov): tanlov boshidan x birlik matni uzunligi >= ofset
   bo'lgan eng kichik x ikkilik qidiruv bilan, va x - 1 (segment raqamdan keyin darhol boshlansa: abzas boshigacha
   prefiksda raqam yo'q, keyingi birlikda raqam + harf birga; bu oraliq matni raqam bilan — *label, conv_range_match).
   *xmin — oldingi segment oxiri (Character), qidiruv chegarasi. */
static IUIAutomationTextRange *conv_seg_range(ConvCtx *c, const SelFacts *f, const SelSeg *s, size_t *shift, size_t *xmin,
                                              size_t *label)
{
    size_t off = s->src_off, cand[4] = { off >= *shift ? off - *shift : off, sel_cp_offset(c->text, off), 0, 0 };
    for (int i = 0; i < 4; i++) {
        if (i == 2) {   /* Model C: tekshiruv faqat tanlov ichida (≤ off + 1 birlik o'qiladi) */
            size_t lo = *xmin, hi = off;
            while (lo < hi && !c->timeout && !conv_cancelled() && GetTickCount64() < c->deadline) {
                size_t mid = lo + (hi - lo) / 2;
                long g = conv_prefix_len(c, f, mid, off + 1);
                if (g >= 0 && (size_t)g < off) lo = mid + 1; else hi = mid;
            }
            if (c->timeout) break;
            cand[2] = lo;
            cand[3] = lo > *xmin ? lo - 1 : lo;
        }
        size_t x = cand[i];
        int dup = 0;
        for (int j = 0; j < i; j++) if (cand[j] == x) dup = 1;
        if (dup) continue;                     /* shu nomzod allaqachon tekshirilgan */
        IUIAutomationTextRange *r = conv_range_at(c, x, s->src_len);   /* segmentda surrogat yo'q: len bir xil */
        if (r && conv_range_match(c, r, f, off, s->src_len, label)) {
            *shift = off - x;
            *xmin = x + s->src_len;
            return r;
        }
        if (r) IUIAutomationTextRange_Release(r);
        if (c->timeout) break;
    }
    return NULL;
}

/* Yozish: sel_keys → INPUT (KEYEVENTF_UNICODE, INJECT_MAGIC), SEL_CHUNK bo'laklar; har bo'lakdan oldin bekor, oyna va
   fokus elementi tekshiruvi, natija soni tekshiriladi; INPUT va hodisa massivi har bo'lakdan keyin tozalanadi.
   *wrote — kamida bitta belgi yuborildi (sel_finish). 0 — yozildi. */
static int conv_send(ConvCtx *c, const u16char *s, size_t len, int *wrote)
{
    INPUT in[2 * SEL_CHUNK];
    SelKey keys[2 * SEL_CHUNK];
    for (size_t at = 0; at < len; at += SEL_CHUNK) {
        size_t k = len - at < SEL_CHUNK ? len - at : SEL_CHUNK;
        if (conv_cancelled() || !conv_same_focus(c)) return -1;
        size_t ne = sel_keys(s + at, k, keys, 2 * SEL_CHUNK);
        if (!ne) return -2;
        ZeroMemory(in, sizeof in);
        for (size_t i = 0; i < ne; i++) {
            in[i].type = INPUT_KEYBOARD;
            in[i].ki.wScan = keys[i].unit;
            in[i].ki.dwFlags = KEYEVENTF_UNICODE | (keys[i].up ? KEYEVENTF_KEYUP : 0);
            in[i].ki.dwExtraInfo = INJECT_MAGIC;
        }
        UINT sent = SendInput((UINT)ne, in, sizeof(INPUT));
        SecureZeroMemory(in, sizeof in);
        sel_wipe(keys, sizeof keys);
        if (sent) *wrote = 1;
        if (sent != (UINT)ne) return -2;
    }
    return 0;
}

/* W-022: Win11 Notepad tez kelgan Unicode tugmalarni so'z chegarasida buzadi (o'lchov 2026-10-29). Fokus Notepad jarayonida
   (conv_start: notepad.exe), fokusdagi Win32 oyna shu foreground ichidagi RichEdit (RichEditD2DPT / RICHEDIT50W), parol
   uslubisiz va aynan UIA fokus elementining oynasi bo'lsa — o'sha oyna; aks holda NULL (oddiy tez yuborish; klassik
   Notepad'ning Edit oynasi ham shu yo'lda). Har segmentdan oldin qayta aniqlanadi. */
static HWND conv_notepad_edit(ConvCtx *c)
{
    GUITHREADINFO gi;
    wchar_t cls[32];
    DWORD pid = 0, tid;
    UIA_HWND uh = NULL;
    if (!g_job.notepad || !c->focus) return NULL;
    ZeroMemory(&gi, sizeof gi);
    gi.cbSize = sizeof gi;
    tid = GetWindowThreadProcessId(g_job.fg, &pid);
    if (!tid || pid != g_job.pid || !GetGUIThreadInfo(tid, &gi) || !gi.hwndFocus) return NULL;
    if (GetAncestor(gi.hwndFocus, GA_ROOT) != g_job.fg || !GetClassNameW(gi.hwndFocus, cls, 32)) return NULL;
    if (lstrcmpiW(cls, L"RichEditD2DPT") && lstrcmpiW(cls, L"RICHEDIT50W")) return NULL;
    if (GetWindowLongW(gi.hwndFocus, GWL_STYLE) & ES_PASSWORD) return NULL;
    if (!conv_ok(c, IUIAutomationElement_get_CurrentNativeWindowHandle(c->focus, &uh)) || (HWND)uh != gi.hwndFocus) return NULL;
    return gi.hwndFocus;
}

/* W-022: Notepad'da tanlangan (Select + tekshirilgan) oraliq o'rniga matn — ilovaning o'z almashtirish xabari bilan,
   fCanUndo = TRUE (bitta Ctrl+Z). Xabar < WM_USER — tizim satrni jarayonlararo ko'chiradi. Qattiq belgi yozilmaydi;
   osilgan ilovada SEL_REPLACE_MS dan keyin voz kechiladi; bufer tozalanadi. 0 — yuborildi. */
#define SEL_REPLACE_MS 1000
_Static_assert(sizeof(u16char) == sizeof(wchar_t), "conv_replace: u16char va wchar_t bir xil o'lchamda");
static int conv_replace(HWND ed, const u16char *s, size_t len, int *wrote)
{
    DWORD_PTR res = 0;
    if (!len || conv_cancelled() || GetForegroundWindow() != g_job.fg) return -1;
    for (size_t i = 0; i < len; i++) if (sel_is_hard(s[i])) return -2;
    wchar_t *buf = (wchar_t *)malloc((len + 1) * sizeof(wchar_t));
    if (!buf) return -2;
    memcpy(buf, s, len * sizeof(wchar_t));
    buf[len] = 0;
    *wrote = 1;                                /* natija noma'lum bo'lishi mumkin (timeout) — "Qisman… Ctrl+Z" */
    LRESULT ok = SendMessageTimeoutW(ed, EM_REPLACESEL, TRUE, (LPARAM)buf, SMTO_ABORTIFHUNG, SEL_REPLACE_MS, &res);
    sel_wipe(buf, (len + 1) * sizeof(wchar_t));
    free(buf);
    return ok ? 0 : -2;   /* 0 (timeout/osilgan) — qolgan segmentlar to'xtaydi (PARTIAL); ilova xabarni keyinroq bajarishi
                             mumkin — W-022, TESTING Q18 */
}

/* 11-qadam tasdig'i: tanlov kursorga aylandi va kursordan oldingi len birlik == yozilgan bo'lak (≤ SEL_CONFIRM_MS);
   pre[0..p) — segment ro'yxat raqamidan keyin darhol boshlangan bo'lsa (conv_range_match), oraliq matnida u ham bor.
   Ilova qo'shtirnoqni o'zgartirsa (conv_typed_eq) — yozish tugagan hisoblanadi, natija ilova AutoCorrect'i bilan qoladi. */
static int conv_confirm(ConvCtx *c, const SelFacts *f, const u16char *pre, size_t p, const u16char *s, size_t len)
{
    for (int t = 0; t <= SEL_CONFIRM_MS; t += 10) {
        IUIAutomationTextRangeArray *arr = NULL;
        IUIAutomationTextRange *r = NULL;
        int n = 0, cmp = 1, moved = 0, ok = 0;
        if (conv_ok(c, IUIAutomationTextPattern_GetSelection(c->tp, &arr)) && arr) {
            if (conv_ok(c, IUIAutomationTextRangeArray_get_Length(arr, &n)) && n == 1
                && conv_ok(c, IUIAutomationTextRangeArray_GetElement(arr, 0, &r)) && r
                && conv_ok(c, IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_Start, r, TextPatternRangeEndpoint_End, &cmp))
                && cmp == 0
                && conv_ok(c, IUIAutomationTextRange_MoveEndpointByUnit(r, TextPatternRangeEndpoint_Start, TextUnit_Character, -(int)len, &moved))
                && moved == -(int)len)
                ok = conv_range_is2(c, r, f, pre, p, s, len, 1);
            if (r) IUIAutomationTextRange_Release(r);
            IUIAutomationTextRangeArray_Release(arr);
        }
        if (ok) return 1;
        if (c->timeout || WaitForSingleObject(g_quitEvent, 10) == WAIT_OBJECT_0) return 0;
    }
    return 0;
}

/* Bitta ish (§5). Qaytaradi: SEL_GO (hammasi yozildi) yoki xabar kodi; *done / *total — segmentlar */
static int conv_run(unsigned *done, unsigned *total)
{
    ConvCtx c;
    SelFacts f;
    SelPlan plan;
    IUIAutomationTextRange *rng[SEL_SEG_MAX];
    size_t label[SEL_SEG_MAX];                 /* 10-qadam: segment oralig'i matnidagi ro'yxat raqami uzunligi (odatda 0) */
    size_t shift = 0, xmin = 0;                /* yashirin belgilar siljishi faqat oshadi (segmentlar o'sish tartibida) */
    int code, wrote = 0;                       /* wrote: kamida bitta belgi yuborildi (sel_finish) */
    ZeroMemory(&c, sizeof c);
    ZeroMemory(&f, sizeof f);
    ZeroMemory(&plan, sizeof plan);
    ZeroMemory(rng, sizeof rng);
    ZeroMemory(label, sizeof label);
    *done = *total = 0;
    f.is_excel = g_job.excel;

    /* 1–5: faktlar (matn o'qilmaydi) */
    if (!g_convUia) f.uia_failed = 1;
    else {
        conv_find(&c, &f);
        if (c.tp && !f.uia_failed && !f.pattern_password && !f.no_text_selection) conv_selection(&c, &f);
    }
    code = sel_decide(&f);
    if (c.timeout && code != SEL_M_PASSWORD) code = SEL_M_TIMEOUT;
    if (code != SEL_GO) goto out;
    /* ── shu nuqtagacha hech qanday o'qish yo'q ── */

    /* 6: o'qish (≤ SEL_READ_MAX + 1) */
    if (FAILED(conv_read(&c, c.sel, &f, (int)SEL_READ_MAX + 1, &c.text, &c.n))) { code = c.timeout ? SEL_M_TIMEOUT : SEL_M_NOTEXT; goto out; }
    if (c.n > SEL_READ_MAX) { code = SEL_M_TOOLONG; goto out; }

    /* 7: reja */
    code = sel_plan_message(sel_plan(c.text, c.n, &plan));   /* ESHAPE → M_SHAPE, ETOOLONG/ENOMEM → M_TOOLONG */
    if (code != SEL_GO) goto out;
    *total = (unsigned)plan.nseg;

    /* 8: modifikatorlar */
    if (!conv_wait_keys()) { code = SEL_M_MODS; goto out; }
    /* 9: qayta tekshiruv */
    if (!conv_recheck(&c, &f)) { code = c.timeout ? SEL_M_TIMEOUT : SEL_M_CHANGED; goto out; }
    /* 10: barcha oraliqlar YOZISHDAN OLDIN */
    c.deadline = GetTickCount64() + SEL_RANGES_MS;
    size_t k10 = 0;
    for (; k10 < plan.nseg && !c.timeout && !conv_cancelled() && GetTickCount64() < c.deadline; k10++)
        rng[k10] = conv_seg_range(&c, &f, &plan.seg[k10], &shift, &xmin, &label[k10]);
    if (conv_cancelled()) { code = SEL_M_PARTIAL; goto out; }          /* heç narsa yozilmagan → sel_finish: NOTWRITTEN */
    if (c.timeout || k10 < plan.nseg) { code = SEL_M_TIMEOUT; goto out; }   /* osilgan/sekin ilova — heç narsa yozilmaydi */

    /* 11: oxiridan boshiga */
    code = SEL_GO;
    for (size_t k = plan.nseg; k-- > 0;) {
        const SelSeg *s = &plan.seg[k];
        IUIAutomationTextRange *cur = NULL;
        if (conv_cancelled()) { code = SEL_M_PARTIAL; break; }
        if (!rng[k]) { code = SEL_M_PARTIAL; continue; }       /* o'tkazildi: matn buzilmaydi */
        if (!conv_same_focus(&c)) { code = SEL_M_PARTIAL; break; }   /* fokus boshqa elementga ko'chdi — to'xta */
        if (!conv_ok(&c, IUIAutomationTextRange_Select(rng[k]))) { code = SEL_M_PARTIAL; break; }
        int n = conv_get_selection(&c, &cur);
        const u16char *pre = c.text + s->src_off - label[k];   /* ro'yxat raqami (label[k] > 0 bo'lsa) — yozilmaydi */
        int same = n == 1 && cur && conv_range_is(&c, cur, &f, pre, label[k] + s->src_len);
        if (cur) IUIAutomationTextRange_Release(cur);
        if (!same) { code = SEL_M_PARTIAL; break; }
        HWND ed = conv_notepad_edit(&c);                         /* W-022: Win11 Notepad — almashtirish xabari */
        int rc = ed ? conv_replace(ed, plan.dst + s->dst_off, s->dst_len, &wrote)
                    : conv_send(&c, plan.dst + s->dst_off, s->dst_len, &wrote);
        if (rc != 0) { code = SEL_M_PARTIAL; break; }
        if (!conv_confirm(&c, &f, pre, label[k], plan.dst + s->dst_off, s->dst_len)) { code = SEL_M_PARTIAL; break; }
        (*done)++;
    }

out:
    /* 12: tozalash — har chiqish yo'lida */
    for (size_t k = 0; k < SEL_SEG_MAX; k++) if (rng[k]) IUIAutomationTextRange_Release(rng[k]);
    sel_plan_free(&plan);
    conv_free_text(c.text, c.n);
    if (c.sel) IUIAutomationTextRange_Release(c.sel);
    if (c.tp) IUIAutomationTextPattern_Release(c.tp);
    if (c.focus) IUIAutomationElement_Release(c.focus);
    return sel_finish(code, wrote);            /* hech narsa yuborilmagan bo'lsa — "Qisman" emas, "özgartirilmadi" */
}

/* UIA nusxasi (focus_watcher'nikidan alohida): CUIAutomation8 + timeout'lar; bo'lmasa CUIAutomation (timeout'siz) */
static void conv_uia_create(void)
{
    IUIAutomation2 *u2 = NULL;
    if (SUCCEEDED(CoCreateInstance(&MY_CLSID_CUIAutomation8, NULL, CLSCTX_INPROC_SERVER, &MY_IID_IUIAutomation2, (void **)&u2)) && u2) {
        IUIAutomation2_put_ConnectionTimeout(u2, SEL_UIA_CONN_MS);
        IUIAutomation2_put_TransactionTimeout(u2, SEL_UIA_TX_MS);
        g_convUia = (IUIAutomation *)u2;
        return;
    }
    CoCreateInstance(&MY_CLSID_CUIAutomation, NULL, CLSCTX_INPROC_SERVER, &MY_IID_IUIAutomation, (void **)&g_convUia);
}

static DWORD WINAPI conv_worker(LPVOID unused)
{
    (void)unused;
    CoInitializeEx(NULL, COINIT_MULTITHREADED);
    HANDLE waits[2] = { g_quitEvent, g_convJob };
    for (;;) {
        if (WaitForMultipleObjects(2, waits, FALSE, INFINITE) != WAIT_OBJECT_0 + 1) break;
        unsigned done = 0, total = 0;
        if (!g_convUia) conv_uia_create();     /* birinchi ishda (muvaffaqiyatsiz bo'lsa — keyingisida qayta) */
        int code = conv_run(&done, &total);
        PostMessageW(g_wnd, WM_CONV_DONE, (WPARAM)code, MAKELPARAM(done, total));
        InterlockedExchange(&g_convBusy, 0);
    }
    if (g_convUia) IUIAutomation_Release(g_convUia);
    g_convUia = NULL;
    CoUninitialize();
    return 0;
}

static void show_rules(void)
{
    /* Belgilangan matn xatboshi faqat funksiya yoqiq bo'lsa; {hk} — joriy tugma (foydalanuvchi matni emas) */
    wchar_t hk[32], conv[256], text[2048];
    conv[0] = 0;
    if (g_convState != 0) {
        conv_hk_text(hk, 32);
        swprintf(conv, 256, L"%ls — belgilangan matnni yangi alifboga öğiriş (kirill va eski lotin ham). Ctrl+Z — qaytariş. "
                            L"Parol maydonida va administrator oynasida işlamaydi.\n\n", hk);
    }
    swprintf(text, 2048, L"%ls%ls%ls",
        L"Odatdagidek yozing — dastur özi almaştiradi:\n\n"
        L"    sh  →  ş        Sh / SH  →  Ş\n"
        L"    ch  →  ç        Ch / CH  →  Ç\n"
        L"    o'  →  ö        O'  →  Ö\n"
        L"    g'  →  ğ        G'  →  Ğ\n"
        L"    (o` , o‘ , oʻ ham böladi)\n\n"
        L"Inglizça söz kerakmi (show, check)?\n"
        L"    Harf almaşgandan keyin darhol Backspace bosing — asl harflar qaytadi.\n\n"
        L"Tutuq belgisi bilan yozilgan söz özgarmaydi: Is'hoq, as'hob.\n\n"
        L"Ctrl+Alt+U — yoqiş / öçiriş.\n\n", conv,
        L"Parollar: Windows va brauzerlar parol maydoni deb belgilagan joylarda almaştiriş öçadi. "
        L"Ba'zi saytlarda aniqlanmasligi mumkin — parol yozişdan oldin Ctrl+Alt+U bilan öçiring.\n\n"
        L"Yozganingiz saqlanmaydi va internetga yuborilmaydi.");
    MessageBoxW(g_wnd, text, L"Yangi alifbo — qoidalar", MB_OK | MB_ICONINFORMATION);
}

static void show_menu(void)
{
    HMENU m = CreatePopupMenu();
    AppendMenuW(m, MF_STRING | (g_enabled ? MF_CHECKED : 0), CMD_TOGGLE, L"Yoqilgan\tCtrl+Alt+U");
    AppendMenuW(m, MF_STRING | (g_engine.backspace_undo ? MF_CHECKED : 0), CMD_UNDO, L"Backspace bilan bekor qiliş");
    AppendMenuW(m, MF_STRING | (autostart_get() ? MF_CHECKED : 0), CMD_AUTOSTART, L"Windows bilan birga işga tuşiş");
    AppendMenuW(m, MF_SEPARATOR, 0, NULL);
    /* Belgilangan matn tugmasi holati — faqat ma'lumot (id 0, kulrang; CMD_* enum o'zgarmaydi) */
    wchar_t hk[32], item[96];
    conv_hk_text(hk, 32);
    swprintf(item, 96, L"Belgilangan matnni öğiriş: %ls",
             g_convState == 0 ? L"öçiq" : g_convState == 2 ? L"tugma band" : hk);
    AppendMenuW(m, MF_STRING | MF_GRAYED, 0, item);
    AppendMenuW(m, MF_STRING, CMD_RULES, L"Qoidalar");
    AppendMenuW(m, MF_STRING, CMD_REVOKE, L"Rozilikni qaytarib oliş va çiqiş");
    AppendMenuW(m, MF_STRING, CMD_EXIT, L"Çiqiş");
    SetMenuDefaultItem(m, CMD_TOGGLE, FALSE);

    POINT pt; GetCursorPos(&pt);
    SetForegroundWindow(g_wnd);
    TrackPopupMenu(m, TPM_RIGHTBUTTON | TPM_BOTTOMALIGN, pt.x, pt.y, 0, g_wnd, NULL);
    PostMessageW(g_wnd, WM_NULL, 0, 0);
    DestroyMenu(m);
}

/* ---------- Rozilik oynasi (W-006, W-008) ---------- */
static const wchar_t k_consentText[] =
    L"Yangi alifbo siz yozgan harflarni özi almaştiradi:\r\n"
    L"    sh → ş     ch → ç     o' → ö     g' → ğ\r\n"
    L"\r\n"
    L"Buning uçun dastur işlab turganda barça dasturlarda klaviaturada bosilgan tugmalarni köradi.\r\n"
    L"\r\n"
    L"•  Tugmalardan faqat harf almaştiriş uçun foydalanadi.\r\n"
    L"•  Yozganingiz saqlanmaydi va heç qayerga yozilmaydi. Xotirada faqat oxirgi 64 tagaça belgi turadi — "
    L"oyna almaşganda, siçqonça bosilganda yoki dastur yopilganda öçadi.\r\n"
    L"•  Heç narsa internetga yuborilmaydi: dasturda internet aloqasi yöq.\r\n"
    L"•  Diskka faqat dastur sozlamalari yoziladi.\r\n"
    L"•  Belgilangan matnni öğiriş (standart Ctrl+Shift+Y, sozlamada özgartiriş mumkin): faqat şu tugmani bosganingizda dastur siz belgilagan matnni öqiydi, "
    L"yangi alifboga öğirib, öşa joyga qayta yozadi. Matn faqat xotirada turadi va işdan keyin öçiriladi; saqlanmaydi va "
    L"heç qayerga yuborilmaydi. Parol maydonlarida va administrator oynalarida işlamaydi.\r\n"
    L"\r\n"
    L"Parollar: Windows va brauzerlar «parol maydoni» deb belgilagan joylarda almaştiriş öçadi. "
    L"Ba'zi sayt va dasturlarda parol maydoni aniqlanmasligi mumkin — parol yozişdan oldin Ctrl+Alt+U bilan öçiring. "
    L"Administrator huquqi bilan işlayotgan oynalarga dastur tegmaydi.\r\n"
    L"\r\n"
    L"Boşqariş: Ctrl+Alt+U — yoqiş / öçiriş, Ctrl+Shift+Y (standart) — belgilangan matnni öğiriş. Ekranning past öng burçagidagi Ş belgisi orqali sozlaş va çiqiş mumkin "
    L"(u ^ tugmasi ostida yaşirin bölişi mumkin).\r\n"
    L"\r\n"
    L"«Roziman» bosilmaguncha dastur klaviaturani kuzatmaydi.\r\n"
    L"«Çiqiş» — dastur yopiladi va Windows bilan birga işga tuşmaydi.";

static INT_PTR CALLBACK consent_proc(HWND h, UINT msg, WPARAM wp, LPARAM lp)
{
    (void)lp;
    switch (msg) {
    case WM_INITDIALOG:
        g_consentDlg = h;
        SetDlgItemTextW(h, IDC_CONSENT_TEXT, k_consentText);
        SendMessageW(h, WM_SETICON, ICON_BIG,   (LPARAM)LoadIconW(g_inst, MAKEINTRESOURCEW(IDI_APP)));
        SendMessageW(h, WM_SETICON, ICON_SMALL, (LPARAM)g_icoOn);
        if (!SetForegroundWindow(h)) {     /* login paytida Windows oldinga chiqarishni taqiqlashi mumkin */
            FLASHWINFO fi;
            ZeroMemory(&fi, sizeof fi);
            fi.cbSize = sizeof fi; fi.hwnd = h; fi.dwFlags = FLASHW_ALL | FLASHW_TIMERNOFG;
            FlashWindowEx(&fi);
        }
        SetFocus(GetDlgItem(h, IDC_CONSENT_TEXT));   /* Narrator avval matnni o'qisin */
        return FALSE;
    case WM_COMMAND:
        /* W-008: rozilik faqat «Roziman» tugmasining o'zi bosilganda (sichqoncha yoki fokus + Space/Enter).
           Fokus sharti — dialog menejeri mnemonikasiz tugmani ham Alt+<birinçi harf> bilan bosişi mumkin (fokus matnda qoladi);
           siçqonça bosganda tugma fokusni özi oladi. */
        if (LOWORD(wp) == IDC_CONSENT_YES && HIWORD(wp) == BN_CLICKED) {
            if (GetFocus() == GetDlgItem(h, IDC_CONSENT_YES)) EndDialog(h, IDC_CONSENT_YES);
            return TRUE;
        }
        if (LOWORD(wp) == IDOK) return TRUE;           /* matnda Enter (DM_GETDEFID) — e'tiborsiz, yopilmaydi */
        if (LOWORD(wp) == IDCANCEL) { EndDialog(h, IDCANCEL); return TRUE; }   /* «Çiqiş», Alt+Q, Esc, X */
        break;
    }
    return FALSE;
}

static ConsentAnswer consent_ask(void)
{
    if (g_closing) return CONSENT_CLOSED;      /* CMD_EXIT oyna ochilishidan oldin keldi — ochmaymiz */
    /* Owner = NULL — taskbar tugmasi bo'lsin (WS_EX_APPWINDOW) */
    INT_PTR r = DialogBoxParamW(g_inst, MAKEINTRESOURCEW(IDD_CONSENT), NULL, consent_proc, 0);
    g_consentDlg = NULL;
    if (g_closing) return CONSENT_CLOSED;      /* installer yopdi — rad emas, Run o'chirilmaydi */
    if (r == IDC_CONSENT_YES) return CONSENT_ACCEPTED;
    if (r == IDCANCEL) return CONSENT_DECLINED;
    return CONSENT_CLOSED;                     /* -1 (xato) va boshqasi: fail-closed */
}

/* Consent kalitini faqat shu ikki funksiya (va installer /CONSENT=1) yozadi — settings_save emas */
static void consent_store(int ver)
{
    wchar_t v[16];
    swprintf(v, 16, L"%d", ver);
    WritePrivateProfileStringW(L"main", L"Consent", v, g_iniPath);
}

static void consent_revoke(void)
{
    WritePrivateProfileStringW(L"main", L"Consent", NULL, g_iniPath);   /* kalitni o'chiradi */
    autostart_set(0);
    DestroyWindow(g_wnd);
}

static LRESULT CALLBACK wnd_proc(HWND h, UINT msg, WPARAM wp, LPARAM lp)
{
    switch (msg) {
    case WM_TRAY:
        if (LOWORD(lp) == WM_RBUTTONUP || LOWORD(lp) == WM_LBUTTONUP) show_menu();
        return 0;
    case WM_HOTKEY:
        if (g_consented && wp == HOTKEY_TOGGLE) set_enabled(!g_enabled, 1);
        /* Ctrl+Alt+U holatiga bog'liq emas — alohida aniq buyruq (W-018) */
        if (g_consented && wp == HOTKEY_CONVERT) conv_start();
        return 0;
    case WM_CONV_DONE:
        engine_reset(&g_engine);               /* g_engine faqat UI oqimida — worker unga tegmaydi */
        if ((int)wp != SEL_GO) conv_message((int)wp, LOWORD(lp), HIWORD(lp));   /* muvaffaqiyatda balloon yo'q */
        return 0;
    case WM_TIMER:
        /* Windows osilib qolgan hookni jimgina olib tashlashi mumkin — vaqti-vaqti bilan yangilaymiz */
        if (wp == TIMER_REHOOK) hooks_install();
        return 0;
    case WM_POWERBROADCAST:
        if (wp == PBT_APMRESUMEAUTOMATIC || wp == PBT_APMRESUMESUSPEND) hooks_install();
        return TRUE;
    case WM_COMMAND:
        /* Rozilikkacha tashqi PostMessage faqat çiqiş/qoidalarni bajaradi — settings.ini yaratilmaydi, Run tegilmaydi */
        if (!g_consented && LOWORD(wp) != CMD_EXIT && LOWORD(wp) != CMD_RULES) return 0;
        switch (LOWORD(wp)) {
        case CMD_TOGGLE:    set_enabled(!g_enabled, 1); break;
        case CMD_UNDO:      g_engine.backspace_undo = !g_engine.backspace_undo; settings_save(); break;
        case CMD_AUTOSTART: autostart_set(!autostart_get()); break;
        case CMD_RULES:
            /* Rozilik paytida ikkinchi nusxa "Qoidalar"ni ochmaydi — rozilik oynasi oldinga chiqadi */
            if (g_consentDlg) { SetForegroundWindow(g_consentDlg); break; }
            show_rules();
            break;
        case CMD_EXIT:
            g_closing = 1;                         /* shartsiz: oyna hali ochilmagan oraliqda ham (installer poygasi) */
            if (g_consentDlg) EndDialog(g_consentDlg, IDCANCEL);
            DestroyWindow(h);
            break;
        case CMD_REVOKE:    consent_revoke(); break;
        }
        return 0;
    case WM_DESTROY:
        tray_update(NIM_DELETE, NULL, NULL);
        PostQuitMessage(0);
        return 0;
    }
    if (msg == g_taskbarCreated && msg && g_consented) {   /* Explorer qayta ishga tushdi — ikonkani qaytaramiz (rozilikkacha ikonka yo'q) */
        tray_update(NIM_ADD, NULL, NULL);
        return 0;
    }
    return DefWindowProcW(h, msg, wp, lp);
}

/* Rozilikdan keyingina: UIA kuzatuvchi, hook, timer, hotkey, tray */
static void app_start(int silent, int firstRun)
{
    g_focusEvent = CreateEventW(NULL, FALSE, FALSE, NULL);
    g_quitEvent  = CreateEventW(NULL, TRUE, FALSE, NULL);
    g_watcher = CreateThread(NULL, 0, focus_watcher, NULL, 0, NULL);
    g_convJob = CreateEventW(NULL, FALSE, FALSE, NULL);
    g_convThread = CreateThread(NULL, 0, conv_worker, NULL, 0, NULL);

    hooks_install();
    SetTimer(g_wnd, TIMER_REHOOK, 5 * 60 * 1000, NULL);
    RegisterHotKey(g_wnd, HOTKEY_TOGGLE, MOD_CONTROL | MOD_ALT | MOD_NOREPEAT, 'U');

    tray_update(NIM_ADD, NULL, NULL);
    if (firstRun) {
        WritePrivateProfileStringW(L"main", L"FirstRunDone", L"1", g_iniPath);
        settings_save();
        tray_update(NIM_MODIFY, L"Yangi alifbo işlayapti",
                    L"Odatdagidek yozing: sh → ş, ch → ç, o' → ö, g' → ğ.\n"
                    L"Inglizça söz uçun — darhol Backspace.");
    } else if (!silent) {
        tray_update(NIM_MODIFY, APP_NAME, g_enabled ? L"Işlayapti. Ctrl+Alt+U — öçiriş." : L"Öçirilgan. Ctrl+Alt+U — yoqiş.");
    }
    conv_register();                           /* tray'dan keyin — band/noto'g'ri bo'lsa balloon ko'rinsin */
}

int WINAPI wWinMain(HINSTANCE inst, HINSTANCE prev, PWSTR cmd, int show)
{
    (void)prev; (void)show;
    g_inst = inst;

    HANDLE mutex = CreateMutexW(NULL, TRUE, L"Local\\" APP_KEY L".SingleInstance");
    if (GetLastError() == ERROR_ALREADY_EXISTS) {
        HWND other = FindWindowW(APP_KEY L"Wnd", NULL);
        if (other) PostMessageW(other, WM_COMMAND, CMD_RULES, 0);
        return 0;
    }

    engine_init(&g_engine);
    settings_path();
    settings_load();
    int firstRun = GetPrivateProfileIntW(L"main", L"FirstRunDone", 0, g_iniPath) == 0;
    int silent = cmd && wcsstr(cmd, L"/autostart") != NULL;
    int stored = GetPrivateProfileIntW(L"main", L"Consent", 0, g_iniPath);

    int cx = GetSystemMetrics(SM_CXSMICON), cy = GetSystemMetrics(SM_CYSMICON);
    g_icoOn  = (HICON)LoadImageW(inst, MAKEINTRESOURCEW(IDI_ON),  IMAGE_ICON, cx, cy, LR_DEFAULTCOLOR);
    g_icoOff = (HICON)LoadImageW(inst, MAKEINTRESOURCEW(IDI_OFF), IMAGE_ICON, cx, cy, LR_DEFAULTCOLOR);

    WNDCLASSW wc;
    ZeroMemory(&wc, sizeof wc);
    wc.lpfnWndProc = wnd_proc;
    wc.hInstance = inst;
    wc.lpszClassName = APP_KEY L"Wnd";
    wc.hIcon = LoadIconW(inst, MAKEINTRESOURCEW(IDI_APP));
    RegisterClassW(&wc);
    g_wnd = CreateWindowExW(0, wc.lpszClassName, APP_NAME, 0, 0, 0, 0, 0, NULL, NULL, inst, NULL);
    g_taskbarCreated = RegisterWindowMessageW(L"TaskbarCreated");
    /* g_wnd rozilik oynasidan oldin kerak: installer CMD_EXIT shu orqali yopadi. Tray hali yo'q. */

    ConsentPlan plan = consent_plan(stored, CONSENT_NOT_ASKED);
    if (plan.ask) plan = consent_plan(stored, consent_ask());
    if (plan.exit_app) {
        /* Hook, timer, hotkey, UIA oqimi — hech biri ishga tushmagan */
        if (plan.remove_autostart) autostart_set(0);
        DestroyWindow(g_wnd);
        ReleaseMutex(mutex);
        CloseHandle(mutex);
        return 0;
    }
    g_consented = 1;
    if (plan.store_version) consent_store(plan.store_version);

    app_start(silent, firstRun);

    MSG m;
    while (GetMessageW(&m, NULL, 0, 0) > 0) {
        TranslateMessage(&m);
        DispatchMessageW(&m);
    }

    SetEvent(g_quitEvent);
    if (g_watcher) { WaitForSingleObject(g_watcher, 1000); CloseHandle(g_watcher); }
    if (g_convThread) { WaitForSingleObject(g_convThread, 1000); CloseHandle(g_convThread); }
    if (g_kbHook) UnhookWindowsHookEx(g_kbHook);
    if (g_msHook) UnhookWindowsHookEx(g_msHook);
    UnregisterHotKey(g_wnd, HOTKEY_TOGGLE);
    UnregisterHotKey(g_wnd, HOTKEY_CONVERT);
    ReleaseMutex(mutex);
    CloseHandle(mutex);
    return 0;
}
