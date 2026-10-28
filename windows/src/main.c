/*
 * Yangi Alifbo — Windows uchun jonli yozish dasturi.
 *
 * Fonda ishlaydi, foydalanuvchi odatdagidek yozadi:
 *   sh -> ş   ch -> ç   o' -> ö   g' -> ğ   (bosh harflar ham)
 * Konvertatsiyadan keyin darhol Backspace — asl harflar qaytadi (inglizcha "show" uchun).
 * Ctrl+Alt+U — yoqish/o'chirish.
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
#include "resource.h"

#define APP_NAME      L"Yangi Alifbo"
#define APP_KEY       L"YangiAlifbo"
#define INJECT_MAGIC  ((ULONG_PTR)0x59414C46)   /* "YALF" — o'zimiz yuborgan tugmalar belgisi */
#define WM_TRAY       (WM_APP + 1)
#define HOTKEY_TOGGLE 1
#define TIMER_REHOOK  1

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
}

static void settings_save(void)
{
    WritePrivateProfileStringW(L"main", L"Enabled", g_enabled ? L"1" : L"0", g_iniPath);
    WritePrivateProfileStringW(L"main", L"BackspaceUndo", g_engine.backspace_undo ? L"1" : L"0", g_iniPath);
    WritePrivateProfileStringW(L"main", L"PasswordGuard", g_passwordGuard ? L"1" : L"0", g_iniPath);
    wchar_t ex[1024];
    GetPrivateProfileStringW(L"main", L"ExcludeApps", L"", ex, 1024, g_iniPath);
    if (!ex[0]) WritePrivateProfileStringW(L"main", L"ExcludeApps", g_exclude, g_iniPath);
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

static void show_rules(void)
{
    MessageBoxW(g_wnd,
        L"Odatdagidek yozing — dastur özi almaştiradi:\n\n"
        L"    sh  →  ş        Sh / SH  →  Ş\n"
        L"    ch  →  ç        Ch / CH  →  Ç\n"
        L"    o'  →  ö        O'  →  Ö\n"
        L"    g'  →  ğ        G'  →  Ğ\n"
        L"    (o` , o‘ , oʻ ham böladi)\n\n"
        L"Inglizça söz kerakmi (show, check)?\n"
        L"    Harf almaşgandan keyin darhol Backspace bosing — asl harflar qaytadi.\n\n"
        L"Tutuq belgisi bilan yozilgan söz özgarmaydi: Is'hoq, as'hob.\n\n"
        L"Ctrl+Alt+U — yoqiş / öçiriş.\n\n"
        L"Parollar: Windows va brauzerlar parol maydoni deb belgilagan joylarda almaştiriş öçadi. "
        L"Ba'zi saytlarda aniqlanmasligi mumkin — parol yozişdan oldin Ctrl+Alt+U bilan öçiring.\n\n"
        L"Yozganingiz saqlanmaydi va internetga yuborilmaydi.",
        L"Yangi alifbo — qoidalar", MB_OK | MB_ICONINFORMATION);
}

static void show_menu(void)
{
    HMENU m = CreatePopupMenu();
    AppendMenuW(m, MF_STRING | (g_enabled ? MF_CHECKED : 0), CMD_TOGGLE, L"Yoqilgan\tCtrl+Alt+U");
    AppendMenuW(m, MF_STRING | (g_engine.backspace_undo ? MF_CHECKED : 0), CMD_UNDO, L"Backspace bilan bekor qiliş");
    AppendMenuW(m, MF_STRING | (autostart_get() ? MF_CHECKED : 0), CMD_AUTOSTART, L"Windows bilan birga işga tuşiş");
    AppendMenuW(m, MF_SEPARATOR, 0, NULL);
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
    L"\r\n"
    L"Parollar: Windows va brauzerlar «parol maydoni» deb belgilagan joylarda almaştiriş öçadi. "
    L"Ba'zi sayt va dasturlarda parol maydoni aniqlanmasligi mumkin — parol yozişdan oldin Ctrl+Alt+U bilan öçiring. "
    L"Administrator huquqi bilan işlayotgan oynalarga dastur tegmaydi.\r\n"
    L"\r\n"
    L"Boşqariş: Ctrl+Alt+U — yoqiş / öçiriş. Ekranning past öng burçagidagi Ş belgisi orqali sozlaş va çiqiş mumkin "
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
    if (g_kbHook) UnhookWindowsHookEx(g_kbHook);
    if (g_msHook) UnhookWindowsHookEx(g_msHook);
    UnregisterHotKey(g_wnd, HOTKEY_TOGGLE);
    ReleaseMutex(mutex);
    CloseHandle(mutex);
    return 0;
}
