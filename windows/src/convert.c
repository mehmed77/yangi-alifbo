/*
 * Yangi Alifbo — hujjat konvertori (yangialifbo-convert.exe, W-024): yupqa Win32 qism. Mantiq — docconv.c (sof, Linux'da test).
 * Faqat KERNEL32/USER32/SHELL32 (+ msvcrt). Fayl tanlash — sudrab taşlaş, Explorer "Yuborish" (SendTo), buyruq qatori.
 * Fayl faqat foydalanuvchi bergan yöldan öqiladi; natija — yonida yangi fayl (CREATE_NEW → tmp → MoveFileExW, ustidan yozilmaydi,
 * QAT'IY 4). Hisobotda faqat fayl nomi va sonlar; log, almaşuv buferi, registr, settings.ini — yöq (QAT'IY 2, W-027).
 */
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <shellapi.h>
#include <stdlib.h>
#include <string.h>
#include "docconv.h"
#include "convert_res.h"

#define WM_CONV_LINE (WM_APP + 1)        /* lParam — heap satr (UI bo'shatadi) */
#define WM_CONV_DONE (WM_APP + 2)
#define PATHMAX      260                 /* MAX_PATH: undan uzun yöl → R_PATH */
#define FILES_MAX    10000
#define DEPTH_MAX    32
#ifndef FILE_ATTRIBUTE_RECALL_ON_DATA_ACCESS
#define FILE_ATTRIBUTE_RECALL_ON_DATA_ACCESS 0x00400000
#endif
#ifndef FILE_ATTRIBUTE_RECALL_ON_OPEN
#define FILE_ATTRIBUTE_RECALL_ON_OPEN 0x00040000
#endif
#define ATTR_CLOUD (FILE_ATTRIBUTE_RECALL_ON_DATA_ACCESS | FILE_ATTRIBUTE_RECALL_ON_OPEN | FILE_ATTRIBUTE_OFFLINE)

/* pre — öqişdan oldin rad sababi; info — faqat ma'lumot (rekursiv papkadagi havola o'tkazildi — chiqish kodiga ta'sir qilmaydi) */
typedef struct { wchar_t *path; DWORD attrs, tag; ULONGLONG size; int pre, info; } Item;

typedef struct {
    wchar_t **src; int nsrc;             /* foydalanuvçi bergan yöllar */
    int recursive; unsigned eflags;
    HWND hwnd;                           /* NULL — CLI */
    Item *it; int nit, cap;
    int failed;
} Job;

static HINSTANCE g_inst;
static HWND g_dlg;
static HANDLE g_thread;
static volatile LONG g_cancel;
static int g_running, g_close_after;
static wchar_t **g_pend;                 /* oynaga taşlangan, hali öğirilmagan yöllar */
static int g_npend;
static HANDLE g_out;                     /* CLI: qayta yönaltirilgan stdout (WriteFile UTF-8) */
static HANDLE g_con;                     /* CLI: konsol (WriteConsoleW) */
static DWORD g_tmpn;
static int g_arg_rec, g_arg_tutuq;            /* argumentlardagi --recursive/--tutuq → oyna katakchalari */

static const wchar_t HELP[] =
    L"Yangi alifbo — hujjat öğiriş (.docx, .txt)\r\n\r\n"
    L"yangialifbo-convert.exe [--cli] [--recursive] [--tutuq] <fayl yoki papka> ...\r\n"
    L"  --cli        oynasiz; natija konsolga. cmd'da: start /wait \"\" yangialifbo-convert.exe --cli <fayl>\r\n"
    L"  --recursive  içki papkalar ham\r\n"
    L"  --tutuq      tutuq belgisi ʼ\r\n\r\n"
    L"Natija: <nom>_yangi.<kengaytma> (band bölsa — <nom>_yangi (2) ...), asl fayl özgarmaydi.\r\n"
    L"Çiqiş kodi: 0 — hammasi öğirildi yoki özgariş yöq, 1 — kamida bitta fayl öğirilmadi, 2 — argument xatosi.\r\n";

/* ---------- satrlar (faqat fayl nomi va sonlar) ---------- */

static size_t wlen(const wchar_t *s) { size_t n = 0; while (s[n]) n++; return n; }

static wchar_t *wdup(const wchar_t *s, size_t n)
{
    wchar_t *d = malloc((n + 1) * sizeof *d);
    if (!d) return NULL;
    memcpy(d, s, n * sizeof *d);
    d[n] = 0;
    return d;
}

static void wfree(wchar_t *s) { if (s) dc_wipe_free(s, (wlen(s) + 1) * sizeof *s); }

/* UTF-8 → yangi satr oxiriga */
static size_t put_u8(wchar_t *dst, size_t j, size_t cap, const char *u8)
{
    size_t need = 0;
    if (engine_utf8_to16(u8, strlen(u8), (u16char *)dst + j, cap - j, 0, &need, NULL) != ENGINE_OK) return j;
    return j + need;
}

static size_t put_w(wchar_t *dst, size_t j, size_t cap, const wchar_t *s)
{
    for (; *s && j < cap; s++) dst[j++] = *s;
    return j;
}

static const wchar_t *base_name(const wchar_t *p)
{
    const wchar_t *b = p;
    for (; *p; p++) if (*p == L'\\' || *p == L'/') b = p + 1;
    return b;
}

static void emit(Job *j, wchar_t *line)  /* line egasi o'tadi */
{
    if (!line) return;
    if (j->hwnd) {
        if (!PostMessageW(j->hwnd, WM_CONV_LINE, 0, (LPARAM)line)) wfree(line);
        return;
    }
    size_t n = wlen(line);
    if (g_out) {
        size_t need = 0;
        char *u = malloc(3 * n + 3);
        if (u && engine_utf16_to8((const u16char *)line, n, u, 3 * n, 0, &need, NULL) == ENGINE_OK) {
            u[need++] = '\r'; u[need++] = '\n';
            DWORD w;
            WriteFile(g_out, u, (DWORD)need, &w, NULL);
        }
        if (u) dc_wipe_free(u, 3 * n + 3);
    } else if (g_con) {
        DWORD w;
        WriteConsoleW(g_con, line, (DWORD)n, &w, NULL);
        WriteConsoleW(g_con, L"\r\n", 2, &w, NULL);
    }
    wfree(line);
}

/* "<nom> — öğirilmadi: <sabab>" (mode 0, chiqish kodi 1), NOCHANGE xabari (1), "<nom> — o'tkazildi: <sabab>" (2, ma'lumot) */
static void emit_reason(Job *j, const wchar_t *path, int reason, int mode)
{
    int nochange = mode == 1;
    size_t cap = wlen(path) + 400, k = 0;
    wchar_t *l = malloc(cap * sizeof *l);
    if (!l) return;
    k = put_w(l, k, cap, base_name(path));
    k = put_w(l, k, cap, nochange ? L" — " : mode == 2 ? L" — o'tkazildi: " : L" — öğirilmadi: ");
    k = put_u8(l, k, cap - 1, dc_message(nochange ? DC_R_NONE : reason));
    l[k] = 0;
    if (mode == 0) j->failed = 1;
    emit(j, l);
}

static void emit_ok(Job *j, const wchar_t *path, const wchar_t *out, const DcReport *r)
{
    char rep[512];
    dc_report_line(r, rep, sizeof rep);
    size_t cap = wlen(path) + wlen(out) + 600, k = 0;
    wchar_t *l = malloc(cap * sizeof *l);
    if (!l) return;
    k = put_w(l, k, cap, base_name(path));
    k = put_w(l, k, cap, L" → ");
    k = put_w(l, k, cap, base_name(out));
    k = put_w(l, k, cap, L" · ");
    k = put_u8(l, k, cap - 1, rep);
    l[k] = 0;
    emit(j, l);
}

/* ---------- fayllar röyxati (avval töliq, keyin öğiriş) ---------- */

static int is_link_tag(DWORD tag) { return tag == IO_REPARSE_TAG_MOUNT_POINT || tag == IO_REPARSE_TAG_SYMLINK; }

static void add_item(Job *j, const wchar_t *path, const WIN32_FIND_DATAW *fd, int pre, int info)
{
    if (j->nit >= FILES_MAX) return;
    if (j->nit == j->cap) {
        int nc = j->cap ? j->cap * 2 : 64;
        Item *n = malloc((size_t)nc * sizeof *n);
        if (!n) return;
        if (j->it) { memcpy(n, j->it, (size_t)j->nit * sizeof *n); dc_wipe_free(j->it, (size_t)j->cap * sizeof *n); }
        j->it = n; j->cap = nc;
    }
    Item *it = &j->it[j->nit];
    it->path = wdup(path, wlen(path));
    if (!it->path) return;
    it->attrs = fd ? fd->dwFileAttributes : 0;
    it->tag = fd && (fd->dwFileAttributes & FILE_ATTRIBUTE_REPARSE_POINT) ? fd->dwReserved0 : 0;
    it->size = fd ? ((ULONGLONG)fd->nFileSizeHigh << 32) | fd->nFileSizeLow : 0;
    it->pre = pre;
    it->info = info;
    j->nit++;
}

static void scan_dir(Job *j, const wchar_t *dir, int depth)
{
    size_t dl = wlen(dir);
    wchar_t *pat = malloc((dl + 3) * sizeof *pat);
    if (!pat) return;
    memcpy(pat, dir, dl * sizeof *pat);
    pat[dl] = L'\\'; pat[dl + 1] = L'*'; pat[dl + 2] = 0;
    WIN32_FIND_DATAW fd;
    HANDLE h = FindFirstFileExW(pat, FindExInfoBasic, &fd, FindExSearchNameMatch, NULL, FIND_FIRST_EX_LARGE_FETCH);
    wfree(pat);
    if (h == INVALID_HANDLE_VALUE) return;
    do {
        const wchar_t *nm = fd.cFileName;
        if ((nm[0] == L'.' && !nm[1]) || (nm[0] == L'.' && nm[1] == L'.' && !nm[2])) continue;
        if (fd.dwFileAttributes & (FILE_ATTRIBUTE_HIDDEN | FILE_ATTRIBUTE_SYSTEM)) continue;
        size_t nl = wlen(nm);
        wchar_t *p = malloc((dl + nl + 2) * sizeof *p);
        if (!p) continue;
        memcpy(p, dir, dl * sizeof *p);
        p[dl] = L'\\';
        memcpy(p + dl + 1, nm, (nl + 1) * sizeof *p);
        if (fd.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) {
            if (j->recursive) {
                if ((fd.dwFileAttributes & FILE_ATTRIBUTE_REPARSE_POINT) && is_link_tag(fd.dwReserved0))
                    add_item(j, p, &fd, DC_R_REPARSE, 1);                 /* havola — o'tkazildi (xato emas) */
                else if (fd.dwFileAttributes & ATTR_CLOUD) add_item(j, p, &fd, DC_R_CLOUD, 0);   /* bulut papkasi — kirilmaydi */
                else if (depth < DEPTH_MAX) scan_dir(j, p, depth + 1);
            }
        } else if (!dc_skip_in_folder((const u16char *)nm, nl) && dc_kind((const u16char *)nm, nl)) add_item(j, p, &fd, 0, 0);
        wfree(p);
    } while (j->nit < FILES_MAX && !g_cancel && FindNextFileW(h, &fd));
    FindClose(h);
}

static int is_network(const wchar_t *full)
{
    if (full[0] == L'\\' && full[1] == L'\\') return 1;                   /* \\server\… (\\?\ — uzun yöl, R_PATH) */
    wchar_t root[4] = { full[0], L':', L'\\', 0 };
    return full[1] == L':' && GetDriveTypeW(root) == DRIVE_REMOTE;
}

/* Ota komponentlarda havola (junction/symlink, masalan C:\x → \\srv\share) va subst disk → tarmoq: faylni ochmasdan, har
 * komponent FindFirstFileExW bilan. Qaytaradi 0 yoki sabab (R_REPARSE / R_NETWORK) */
static int path_check_links(const wchar_t *full);

static int path_check(const wchar_t *full)
{
    if (full[1] == L':') {                                                 /* subst: \??\<maqsad> → haqiqiy yöl tekşiriladi */
        wchar_t drv[3] = { full[0], L':', 0 }, dev[PATHMAX + 8];
        DWORD dn = QueryDosDeviceW(drv, dev, PATHMAX + 8);
        if (dn && dev[0] == L'\\' && dev[1] == L'?' && dev[2] == L'?' && dev[3] == L'\\') {
            const wchar_t *t = dev + 4;
            if ((t[0] == L'U' || t[0] == L'u') && (t[1] == L'N' || t[1] == L'n') && (t[2] == L'C' || t[2] == L'c') && t[3] == L'\\') return DC_R_NETWORK;
            if (!t[0] || t[1] != L':') return DC_R_PATH;                   /* noma'lum maqsad — fail-closed */
            if (is_network(t)) return DC_R_NETWORK;
            size_t tl = wlen(t), rl = wlen(full + 2);
            wchar_t real[PATHMAX * 4];
            if (tl + rl + 1 >= PATHMAX * 4) return DC_R_PATH;
            memcpy(real, t, tl * sizeof *real);
            if (tl && real[tl - 1] == L'\\' && full[2] == L'\\') tl--;
            memcpy(real + tl, full + 2, (rl + 1) * sizeof *real);
            return path_check_links(real);
        }
    }
    return path_check_links(full);
}

static int path_check_links(const wchar_t *full)
{
    size_t n = wlen(full);
    wchar_t pre[PATHMAX * 4];
    if (n >= PATHMAX * 4) return DC_R_PATH;
    for (size_t i = 3; i < n; i++) {
        if (full[i] != L'\\') continue;
        memcpy(pre, full, i * sizeof *pre);
        pre[i] = 0;
        WIN32_FIND_DATAW fd;
        HANDLE h = FindFirstFileExW(pre, FindExInfoBasic, &fd, FindExSearchNameMatch, NULL, 0);
        if (h == INVALID_HANDLE_VALUE) continue;
        FindClose(h);
        if ((fd.dwFileAttributes & FILE_ATTRIBUTE_REPARSE_POINT) && is_link_tag(fd.dwReserved0)) return DC_R_REPARSE;
    }
    return 0;
}

static int missing(DWORD e) { return e == ERROR_FILE_NOT_FOUND || e == ERROR_PATH_NOT_FOUND; }

static void collect(Job *j)
{
    for (int i = 0; i < j->nsrc && !g_cancel; i++) {
        wchar_t full[PATHMAX * 4];
        DWORD n = GetFullPathNameW(j->src[i], PATHMAX * 4, full, NULL);
        if (!n || n >= PATHMAX * 4) { add_item(j, j->src[i], NULL, DC_R_PATH, 0); continue; }
        if (full[0] == L'\\' && full[1] == L'\\' && (full[2] == L'?' || full[2] == L'.')) { add_item(j, full, NULL, DC_R_PATH, 0); continue; }
        if (is_network(full)) { add_item(j, full, NULL, DC_R_NETWORK, 0); continue; }
        while (n > 3 && (full[n - 1] == L'\\' || full[n - 1] == L'/')) full[--n] = 0;
        int pc = path_check(full);
        if (pc) { add_item(j, full, NULL, pc, 0); continue; }
        WIN32_FILE_ATTRIBUTE_DATA ad;
        if (!GetFileAttributesExW(full, GetFileExInfoStandard, &ad)) {
            add_item(j, full, NULL, missing(GetLastError()) ? DC_R_NOTFOUND : DC_R_PATH, 0);
            continue;
        }
        if (ad.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) {
            if (ad.dwFileAttributes & ATTR_CLOUD) { add_item(j, full, NULL, DC_R_CLOUD, 0); continue; }
            if (ad.dwFileAttributes & FILE_ATTRIBUTE_REPARSE_POINT) {
                WIN32_FIND_DATAW fd;
                HANDLE h = FindFirstFileExW(full, FindExInfoBasic, &fd, FindExSearchNameMatch, NULL, 0);
                if (h != INVALID_HANDLE_VALUE) FindClose(h);
                if (h == INVALID_HANDLE_VALUE || is_link_tag(fd.dwReserved0)) { add_item(j, full, NULL, DC_R_REPARSE, 0); continue; }
            }
            scan_dir(j, full, 1);
            continue;
        }
        WIN32_FIND_DATAW fd;
        HANDLE h = FindFirstFileExW(full, FindExInfoBasic, &fd, FindExSearchNameMatch, NULL, 0);
        if (h == INVALID_HANDLE_VALUE) { add_item(j, full, NULL, missing(GetLastError()) ? DC_R_NOTFOUND : DC_R_PATH, 0); continue; }
        FindClose(h);
        add_item(j, full, &fd, 0, 0);
    }
}

/* ---------- Zone.Identifier: faqat ZoneId (0–4) köçiriladi; manzil (HostUrl) — yöq ---------- */

static int read_zone(const wchar_t *src)
{
    size_t n = wlen(src);
    wchar_t *ads = malloc((n + 20) * sizeof *ads);
    if (!ads) return -1;
    memcpy(ads, src, n * sizeof *ads);
    memcpy(ads + n, L":Zone.Identifier", 17 * sizeof *ads);
    HANDLE h = CreateFileW(ads, GENERIC_READ, FILE_SHARE_READ, NULL, OPEN_EXISTING, 0, NULL);
    wfree(ads);
    if (h == INVALID_HANDLE_VALUE) {
        DWORD e = GetLastError();                                          /* ADS yöq yoki FAT (oqimlarsiz) — belgi yöq */
        return e == ERROR_FILE_NOT_FOUND || e == ERROR_INVALID_PARAMETER || e == ERROR_INVALID_NAME ? -1 : 3;   /* boşqa xato — qattiqroq */
    }
    char b[4097];
    DWORD got = 0;
    int zone = 3;                                                          /* tahlil qilinmasa — qattiqroq tomonga */
    if (ReadFile(h, b, 4096, &got, NULL)) {
        b[got] = 0;
        for (DWORD i = 0; i + 8 <= got; i++)
            if ((i == 0 || b[i - 1] == '\n') && !memcmp(b + i, "ZoneId=", 7) && b[i + 7] >= '0' && b[i + 7] <= '4'
                && (i + 8 == got || b[i + 8] == '\r' || b[i + 8] == '\n')) { zone = b[i + 7] - '0'; break; }
    }
    CloseHandle(h);
    return zone;
}

/* 1 — yozildi yoki kerak emas, 0 — yozib bölmadi (chaqiruvçi tmp ni öçiradi: belgisiz natija qolmasin) */
static int write_zone(const wchar_t *tmp, int zone)
{
    if (zone < 0) return 1;
    size_t n = wlen(tmp);
    wchar_t *ads = malloc((n + 20) * sizeof *ads);
    if (!ads) return 0;
    memcpy(ads, tmp, n * sizeof *ads);
    memcpy(ads + n, L":Zone.Identifier", 17 * sizeof *ads);
    HANDLE h = CreateFileW(ads, GENERIC_WRITE, 0, NULL, CREATE_NEW, 0, NULL);
    wfree(ads);
    if (h == INVALID_HANDLE_VALUE) return 0;
    char z[] = "[ZoneTransfer]\r\nZoneId=3\r\n";
    z[23] = (char)('0' + zone);
    DWORD w = 0;
    int ok = WriteFile(h, z, (DWORD)(sizeof z - 1), &w, NULL) && w == sizeof z - 1;
    CloseHandle(h);
    return ok;
}

/* ---------- yozish: CREATE_NEW tmp → MoveFileExW (almaştirişsiz). Qaytaradi 0 yoki sabab; *final — natija yöli ---------- */

static int write_result(const wchar_t *src, const uint8_t *data, size_t n, wchar_t *final)
{
    size_t sl = wlen(src);
    const wchar_t *b = base_name(src);
    size_t dl = (size_t)(b - src);                                         /* papka (oxirgi '\' bilan) */
    if (dc_out_name((const u16char *)src, sl, 99, NULL, 0) >= PATHMAX) return DC_R_PATH;
    wchar_t tmp[PATHMAX + 40];
    HANDLE h = INVALID_HANDLE_VALUE;
    for (int t = 0; t < 100 && h == INVALID_HANDLE_VALUE; t++) {
        DWORD pid = GetCurrentProcessId(), c = ++g_tmpn, k = (DWORD)dl;
        if (dl + 32 >= PATHMAX + 40) return DC_R_PATH;
        memcpy(tmp, src, dl * sizeof *tmp);
        const wchar_t *pre = L".yangi-";
        while (*pre) tmp[k++] = *pre++;
        static const wchar_t HX[] = L"0123456789abcdef";
        int started = 0;
        for (int s = 28; s >= 0; s -= 4) { DWORD d = (pid >> s) & 15; if (d || started || !s) { tmp[k++] = HX[d]; started = 1; } }
        tmp[k++] = L'-';
        started = 0;
        for (int s = 28; s >= 0; s -= 4) { DWORD d = (c >> s) & 15; if (d || started || !s) { tmp[k++] = HX[d]; started = 1; } }
        const wchar_t *ext = L".tmp";
        while (*ext) tmp[k++] = *ext++;
        tmp[k] = 0;
        h = CreateFileW(tmp, GENERIC_WRITE, 0, NULL, CREATE_NEW, FILE_ATTRIBUTE_HIDDEN | FILE_ATTRIBUTE_TEMPORARY, NULL);
        if (h == INVALID_HANDLE_VALUE && GetLastError() != ERROR_FILE_EXISTS && GetLastError() != ERROR_ALREADY_EXISTS) return DC_R_WRITE;
    }
    if (h == INVALID_HANDLE_VALUE) return DC_R_NAMES;
    size_t off = 0;
    int ok = 1;
    while (off < n && ok) {
        DWORD chunk = n - off > (1u << 30) ? (1u << 30) : (DWORD)(n - off), w = 0;
        ok = WriteFile(h, data + off, chunk, &w, NULL) && w == chunk;
        off += w;
    }
    if (ok) ok = write_zone(tmp, read_zone(src));
    if (ok) ok = FlushFileBuffers(h) != 0;
    CloseHandle(h);
    if (!ok) { DeleteFileW(tmp); return DC_R_WRITE; }
    SetFileAttributesW(tmp, FILE_ATTRIBUTE_NORMAL);                        /* natija yaşirin bölib qolmasin */
    for (unsigned k = 1; k <= 99; k++) {
        dc_out_name((const u16char *)src, sl, k, (u16char *)final, PATHMAX);
        if (MoveFileExW(tmp, final, MOVEFILE_WRITE_THROUGH)) return 0;
        DWORD e = GetLastError();
        if (e != ERROR_FILE_EXISTS && e != ERROR_ALREADY_EXISTS) { DeleteFileW(tmp); return DC_R_WRITE; }
    }
    DeleteFileW(tmp);
    return DC_R_NAMES;
}

/* ---------- bitta fayl ---------- */

static void do_file(Job *j, const Item *it)
{
    const wchar_t *p = it->path;
    size_t pl = wlen(p);
    int kind = dc_kind((const u16char *)p, pl);
    if (it->pre) { emit_reason(j, p, it->pre, it->info ? 2 : 0); return; }
    if (pl >= PATHMAX) { emit_reason(j, p, DC_R_PATH, 0); return; }
    if (it->attrs & ATTR_CLOUD) {
        emit_reason(j, p, DC_R_CLOUD, 0);                                  /* öqiş OneDrive yuklab olişini qözğatmasin */
        return;
    }
    if ((it->attrs & FILE_ATTRIBUTE_REPARSE_POINT) && is_link_tag(it->tag)) { emit_reason(j, p, DC_R_REPARSE, 0); return; }
    if (!kind) {                                                           /* .doc/.xls/parolli — CFB imzosi kengaytmadan oldin */
        static const uint8_t CFB[8] = { 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1 };
        uint8_t head[8];
        DWORD r = 0;
        HANDLE f = CreateFileW(p, GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE, NULL, OPEN_EXISTING, 0, NULL);
        int cfb = f != INVALID_HANDLE_VALUE && ReadFile(f, head, 8, &r, NULL) && r == 8 && !memcmp(head, CFB, 8);
        if (f != INVALID_HANDLE_VALUE) CloseHandle(f);
        emit_reason(j, p, cfb ? DC_R_CFB : DC_R_KIND, 0);
        return;
    }
    ULONGLONG lim = kind == DC_TXT ? (64u << 20) : (100u << 20);
    if (it->size > lim) { emit_reason(j, p, DC_R_TOOBIG, 0); return; }
    HANDLE h = CreateFileW(p, GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE, NULL, OPEN_EXISTING,
                           FILE_FLAG_SEQUENTIAL_SCAN, NULL);
    if (h == INVALID_HANDLE_VALUE) {
        DWORD e = GetLastError();
        emit_reason(j, p, e == ERROR_SHARING_VIOLATION || e == ERROR_LOCK_VIOLATION ? DC_R_BUSY : missing(e) ? DC_R_NOTFOUND : DC_R_PATH, 0);
        return;
    }
    LARGE_INTEGER sz;
    if (!GetFileSizeEx(h, &sz) || (ULONGLONG)sz.QuadPart > lim) { CloseHandle(h); emit_reason(j, p, DC_R_TOOBIG, 0); return; }
    size_t n = (size_t)sz.QuadPart, got = 0;
    uint8_t *buf = malloc(n ? n : 1);
    if (!buf) { CloseHandle(h); emit_reason(j, p, DC_R_NOMEM, 0); return; }
    while (got < n) {
        DWORD r = 0;
        if (!ReadFile(h, buf + got, (DWORD)(n - got > (1u << 30) ? (1u << 30) : n - got), &r, NULL) || !r) break;
        got += r;
    }
    CloseHandle(h);
    if (got != n) { dc_wipe_free(buf, n ? n : 1); emit_reason(j, p, DC_R_BUSY, 0); return; }
    uint8_t *out = NULL;
    size_t on = 0;
    DcReport r;
    int rc = dc_convert(kind, buf, n, j->eflags, &out, &on, &r);
    dc_wipe_free(buf, n ? n : 1);
    if (rc == DC_E) { emit_reason(j, p, r.reason, 0); return; }
    if (rc == DC_NOCHANGE) { emit_reason(j, p, 0, 1); return; }
    wchar_t final[PATHMAX];
    int wr = write_result(p, out, on, final);
    dc_wipe_free(out, on);
    if (wr) { emit_reason(j, p, wr, 0); return; }
    emit_ok(j, p, final, &r);
}

static void job_free(Job *j)
{
    for (int i = 0; i < j->nit; i++) wfree(j->it[i].path);
    if (j->it) dc_wipe_free(j->it, (size_t)j->cap * sizeof *j->it);
    for (int i = 0; i < j->nsrc; i++) wfree(j->src[i]);
    if (j->src) dc_wipe_free(j->src, (size_t)(j->nsrc ? j->nsrc : 1) * sizeof *j->src);
    dc_wipe_free(j, sizeof *j);
}

static DWORD WINAPI worker(LPVOID arg)
{
    Job *j = arg;
    collect(j);
    for (int i = 0; i < j->nit; i++) {
        if (g_cancel) { emit_reason(j, j->it[i].path, DC_R_CANCEL, 0); break; }
        do_file(j, &j->it[i]);
    }
    if (!j->nit && !g_cancel) {
        wchar_t *l = wdup(L"Öğiriladigan fayl topilmadi (.docx, .txt).", wlen(L"Öğiriladigan fayl topilmadi (.docx, .txt)."));
        emit(j, l);
    }
    int failed = j->failed;
    HWND hw = j->hwnd;
    job_free(j);
    if (hw) PostMessageW(hw, WM_CONV_DONE, (WPARAM)failed, 0);
    return (DWORD)failed;
}

static Job *job_new(wchar_t **src, int n, int recursive, int tutuq, HWND hwnd)
{
    Job *j = calloc(1, sizeof *j);
    if (!j) return NULL;
    j->src = malloc((size_t)(n ? n : 1) * sizeof *j->src);
    if (!j->src) { dc_wipe_free(j, sizeof *j); return NULL; }
    for (int i = 0; i < n; i++) j->src[i] = wdup(src[i], wlen(src[i]));
    j->nsrc = n;
    j->recursive = recursive;
    j->eflags = tutuq ? ENGINE_TUTUQ : 0;
    j->hwnd = hwnd;
    return j;
}

/* ---------- oyna ---------- */

static void ui_busy(HWND d, int busy)
{
    g_running = busy;
    EnableWindow(GetDlgItem(d, IDC_CONV_START), !busy);
    EnableWindow(GetDlgItem(d, IDC_CONV_REC), !busy);
    EnableWindow(GetDlgItem(d, IDC_CONV_TUTUQ), !busy);
    SetDlgItemTextW(d, IDC_CONV_CLEAR, busy ? L"Toxtatiş" : L"Tozalaş");
}

static void pend_clear(void)
{
    for (int i = 0; i < g_npend; i++) wfree(g_pend[i]);
    if (g_pend) dc_wipe_free(g_pend, (size_t)g_npend * sizeof *g_pend);
    g_pend = NULL; g_npend = 0;
}

static void pend_add(HWND d, const wchar_t *p)
{
    wchar_t **n = malloc((size_t)(g_npend + 1) * sizeof *n);
    if (!n) return;
    if (g_pend) { memcpy(n, g_pend, (size_t)g_npend * sizeof *n); dc_wipe_free(g_pend, (size_t)g_npend * sizeof *n); }
    g_pend = n;
    g_pend[g_npend] = wdup(p, wlen(p));
    if (!g_pend[g_npend]) return;
    g_npend++;
    SendDlgItemMessageW(d, IDC_CONV_LIST, LB_ADDSTRING, 0, (LPARAM)p);
}

static void ui_start(HWND d)
{
    if (g_running || !g_npend) return;
    Job *j = job_new(g_pend, g_npend, IsDlgButtonChecked(d, IDC_CONV_REC) == BST_CHECKED,
                     IsDlgButtonChecked(d, IDC_CONV_TUTUQ) == BST_CHECKED, d);
    pend_clear();
    SendDlgItemMessageW(d, IDC_CONV_LIST, LB_RESETCONTENT, 0, 0);
    if (!j) return;
    g_cancel = 0;
    g_thread = CreateThread(NULL, 0, worker, j, 0, NULL);
    if (!g_thread) { job_free(j); return; }
    ui_busy(d, 1);
}

static INT_PTR CALLBACK dlg_proc(HWND d, UINT m, WPARAM w, LPARAM l)
{
    switch (m) {
    case WM_INITDIALOG: {
        g_dlg = d;
        HICON ic = LoadIconW(g_inst, MAKEINTRESOURCEW(IDI_APP));
        SendMessageW(d, WM_SETICON, ICON_BIG, (LPARAM)ic);
        SendMessageW(d, WM_SETICON, ICON_SMALL, (LPARAM)ic);
        DragAcceptFiles(d, TRUE);
        CheckDlgButton(d, IDC_CONV_REC, g_arg_rec ? BST_CHECKED : BST_UNCHECKED);
        CheckDlgButton(d, IDC_CONV_TUTUQ, g_arg_tutuq ? BST_CHECKED : BST_UNCHECKED);
        if (l) PostMessageW(d, WM_COMMAND, IDC_CONV_START, 0);             /* argumentlar bilan (SendTo) — avtomatik */
        return TRUE;
    }
    case WM_DROPFILES: {
        HDROP hd = (HDROP)w;
        if (!g_running) {
            UINT n = DragQueryFileW(hd, 0xFFFFFFFF, NULL, 0);
            for (UINT i = 0; i < n; i++) {
                UINT len = DragQueryFileW(hd, i, NULL, 0);
                wchar_t *p = malloc((len + 1) * sizeof *p);
                if (!p) continue;
                if (DragQueryFileW(hd, i, p, len + 1)) pend_add(d, p);
                wfree(p);
            }
        }
        DragFinish(hd);
        return TRUE;
    }
    case WM_CONV_LINE: {
        wchar_t *line = (wchar_t *)l;
        LRESULT k = SendDlgItemMessageW(d, IDC_CONV_LIST, LB_ADDSTRING, 0, (LPARAM)line);
        if (k >= 0) SendDlgItemMessageW(d, IDC_CONV_LIST, LB_SETTOPINDEX, (WPARAM)k, 0);
        wfree(line);
        return TRUE;
    }
    case WM_CONV_DONE:
        if (g_thread) { WaitForSingleObject(g_thread, INFINITE); CloseHandle(g_thread); g_thread = NULL; }
        ui_busy(d, 0);
        if (g_close_after) EndDialog(d, 0);
        return TRUE;
    case WM_COMMAND:
        switch (LOWORD(w)) {
        case IDC_CONV_START: ui_start(d); return TRUE;
        case IDC_CONV_CLEAR:
            if (g_running) InterlockedExchange(&g_cancel, 1);
            else { pend_clear(); SendDlgItemMessageW(d, IDC_CONV_LIST, LB_RESETCONTENT, 0, 0); }
            return TRUE;
        case IDCANCEL:
            if (g_running) { InterlockedExchange(&g_cancel, 1); g_close_after = 1; return TRUE; }
            EndDialog(d, 0);
            return TRUE;
        }
        break;
    }
    return FALSE;
}

/* ---------- kirish nuqtasi ---------- */

static void cli_open(void)
{
    HANDLE h = GetStdHandle(STD_OUTPUT_HANDLE);
    if (h && h != INVALID_HANDLE_VALUE && GetFileType(h) != FILE_TYPE_UNKNOWN) { g_out = h; return; }   /* qayta yönaltirilgan */
    if (AttachConsole(ATTACH_PARENT_PROCESS)) {
        h = CreateFileW(L"CONOUT$", GENERIC_READ | GENERIC_WRITE, FILE_SHARE_READ | FILE_SHARE_WRITE, NULL, OPEN_EXISTING, 0, NULL);
        if (h != INVALID_HANDLE_VALUE) g_con = h;
    }
}

int WINAPI wWinMain(HINSTANCE inst, HINSTANCE prev, PWSTR cmd, int show)
{
    (void)prev; (void)cmd; (void)show;
    g_inst = inst;
    int argc = 0;
    wchar_t **argv = CommandLineToArgvW(GetCommandLineW(), &argc);
    if (!argv) return 2;
    DcArgs a;
    int ar = dc_args(argc, (const u16char *const *)argv, &a);
    int code = 0;
    wchar_t **files = malloc((size_t)(argc ? argc : 1) * sizeof *files);
    int nf = 0;
    for (int i = 1; files && i < argc; i++) if (argv[i][0] && argv[i][0] != L'-') files[nf++] = argv[i];
    if (a.cli || ar != 0) {
        cli_open();
        if (ar != 0 || (a.cli && !nf)) {
            wchar_t *h = wdup(HELP, wlen(HELP));
            if (a.cli || g_out || g_con) { Job tmp; memset(&tmp, 0, sizeof tmp); emit(&tmp, h); }
            else { MessageBoxW(NULL, HELP, L"Yangi alifbo — hujjat öğiriş", MB_OK | (ar < 0 ? MB_ICONWARNING : MB_ICONINFORMATION)); wfree(h); }
            code = ar == 1 ? 0 : 2;
        } else {
            Job *j = job_new(files, nf, a.recursive, a.tutuq, NULL);
            code = j ? (int)worker(j) : 1;
        }
        if (g_con) CloseHandle(g_con);
    } else {
        for (int i = 0; i < nf; i++) {
            wchar_t **n = malloc((size_t)(g_npend + 1) * sizeof *n);
            if (!n) break;
            if (g_pend) { memcpy(n, g_pend, (size_t)g_npend * sizeof *n); dc_wipe_free(g_pend, (size_t)g_npend * sizeof *n); }
            g_pend = n;
            g_pend[g_npend] = wdup(files[i], wlen(files[i]));
            if (g_pend[g_npend]) g_npend++;
        }
        g_cancel = 0;
        g_arg_rec = a.recursive; g_arg_tutuq = a.tutuq;
        DialogBoxParamW(inst, MAKEINTRESOURCEW(IDD_CONV), NULL, dlg_proc, (LPARAM)(g_npend ? 1 : 0));
        pend_clear();
    }
    if (files) dc_wipe_free(files, (size_t)(argc ? argc : 1) * sizeof *files);
    LocalFree(argv);
    return code;
}
