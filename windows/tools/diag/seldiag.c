/*
 * seldiag — 2-bosqich (W-018) diagnostikasi: fokusdagi elementda main.c conv_run 1–10-qadamlarini va 11-qadamning
 * Select/tekshiruv qismini klaviatura in'yeksiyasisiz takrorlaydi, har qadam natijasini (HRESULT, moved, uzunliklar,
 * CompareElements, segment model A/B) konsolga chiqaradi. Faqat build/ ga yig'iladi (tools/diag/build.sh) —
 * dist/ ga ham, installer'ga ham kirmaydi.
 *
 * Maxfiylik: foydalanuvchi matni hech qachon chiqarilmaydi — faqat sonlar va kodlar (uzunlik, qattiq belgilar o'rni/kodi).
 * Fokus yoki TextPattern elementi parol (IsPassword) bo'lsa — matn o'qilmasdan chiqiladi. Buferlar tozalanadi.
 * Diskka faqat --conv yozadi (O'Z sinov matnimiz; mavjud faylga va kirish fayliga yozmaydi — QAT'IY 4).
 *
 * Foydalanish: seldiag.exe [--wait MS] [--select] [--hwnd HEX]   |   seldiag.exe --conv IN OUT
 *   --wait   ishga tushgach kutish (oynani oldinga chiqarish uchun), standart 0
 *   --hwnd   shu oynani SetForegroundWindow bilan oldinga chiqarishga urinish
 *   --select har segment oralig'ini Select qilib, tanlov va fokus tekshiruvini bajaradi (matn o'zgarmaydi)
 */
#define WIN32_LEAN_AND_MEAN
#ifndef UNICODE
#define UNICODE
#endif
#define COBJMACROS
#include <windows.h>
#include <ole2.h>
#include <uiautomation.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../../src/engine.h"
#include "../../src/seltext.h"

static const CLSID D_CLSID_CUIAutomation8 = {0xe22ad333, 0xb25f, 0x460c, {0x83, 0xd0, 0x05, 0x81, 0x10, 0x73, 0x95, 0xc9}};
static const IID   D_IID_IUIAutomation2   = {0x34723aff, 0x0c9d, 0x49d0, {0x98, 0x96, 0x7a, 0xb5, 0x2d, 0xf8, 0xcd, 0x8a}};
static const IID   D_IID_IUIAutomationTextPattern = {0x32eba289, 0x3583, 0x42c9, {0x9c, 0x59, 0x3b, 0x6d, 0x9a, 0x1e, 0x9b, 0x6a}};
#ifndef UIA_TextPatternId
#define UIA_TextPatternId 10014
#endif

static IUIAutomation *U;

static void dump(const char *tag, const u16char *t, size_t n)
{
    size_t hard = 0;
    for (size_t i = 0; i < n; i++) if (sel_is_hard(t[i])) hard++;
    printf("    %s: len=%u hard=%u", tag, (unsigned)n, (unsigned)hard);
    if (hard) {   /* qattiq belgilar o'rni va kodi — matn emas */
        printf(" [");
        for (size_t i = 0, k = 0; i < n && k < 16; i++) if (sel_is_hard(t[i])) { printf("%s%u:%02X", k ? " " : "", (unsigned)i, t[i]); k++; }
        printf("]");
    }
    printf("\n");
}

/* GetText → o'z buferimiz; BSTR tozalanadi */
static HRESULT rtext(IUIAutomationTextRange *r, int max, u16char **out, size_t *n)
{
    BSTR b = NULL;
    *out = NULL; *n = 0;
    HRESULT hr = IUIAutomationTextRange_GetText(r, max, &b);
    if (FAILED(hr)) return hr;
    size_t len = b ? SysStringLen(b) : 0;
    u16char *buf = (u16char *)malloc((len ? len : 1) * sizeof(u16char));
    if (buf && len) memcpy(buf, b, len * sizeof(u16char));
    if (b) { SecureZeroMemory(b, len * sizeof(WCHAR)); SysFreeString(b); }
    if (!buf) return E_OUTOFMEMORY;
    *out = buf; *n = len;
    return hr;
}

static void tfree(u16char *t, size_t n) { if (t) { sel_wipe(t, n * sizeof(u16char)); free(t); } }

static int range_is(IUIAutomationTextRange *r, const u16char *s, size_t n, const char *tag)
{
    u16char *t; size_t tn;
    HRESULT hr = rtext(r, (int)n + 1, &t, &tn);
    if (FAILED(hr)) { printf("    %s: GetText hr=0x%08lX\n", tag, (unsigned long)hr); return 0; }
    int eq = tn == n && (n == 0 || memcmp(t, s, n * sizeof(u16char)) == 0);
    printf("    %s: GetText(n+1=%u) → len=%u eq=%d\n", tag, (unsigned)n + 1, (unsigned)tn, eq);
    if (!eq) dump("  olingan", t, tn);
    tfree(t, tn);
    return eq;
}

static int get_sel(IUIAutomationTextPattern *tp, IUIAutomationTextRange **out, const char *tag)
{
    IUIAutomationTextRangeArray *arr = NULL;
    int len = 0, cmp = 0;
    *out = NULL;
    HRESULT hr = IUIAutomationTextPattern_GetSelection(tp, &arr);
    if (FAILED(hr) || !arr) { printf("  %s: GetSelection hr=0x%08lX arr=%p\n", tag, (unsigned long)hr, (void *)arr); return 0; }
    IUIAutomationTextRangeArray_get_Length(arr, &len);
    if (len >= 1) {
        IUIAutomationTextRange *r = NULL;
        IUIAutomationTextRangeArray_GetElement(arr, 0, &r);
        if (r) IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_Start, r, TextPatternRangeEndpoint_End, &cmp);
        *out = r;
    }
    printf("  %s: GetSelection len=%d cmp(start,end)=%d\n", tag, len, cmp);
    IUIAutomationTextRangeArray_Release(arr);
    return len;
}

/* Element ma'lumoti; qaytaradi: IsPassword (o'qib bo'lmasa ham 1 — fail-closed) */
static int elinfo(const char *tag, IUIAutomationElement *el)
{
    int pid = 0, ct = 0; BSTR cls = NULL; BOOL pw = 0;
    IUIAutomationElement_get_CurrentProcessId(el, &pid);
    IUIAutomationElement_get_CurrentControlType(el, &ct);
    HRESULT hp = IUIAutomationElement_get_CurrentIsPassword(el, &pw);
    IUIAutomationElement_get_CurrentClassName(el, &cls);   /* klass nomi — dastur ichki nomi, foydalanuvchi matni emas */
    printf("  %s: pid=%d controlType=%d isPassword=%d class=%ls\n", tag, pid, ct, pw, cls ? cls : L"(null)");
    if (cls) SysFreeString(cls);
    return FAILED(hp) || pw;
}

static int same_focus(IUIAutomationElement *focus, HWND fg, const char *tag)
{
    IUIAutomationElement *el = NULL; BOOL same = 0;
    HWND now = GetForegroundWindow();
    HRESULT hr = IUIAutomation_GetFocusedElement(U, &el), hr2 = E_FAIL;
    if (SUCCEEDED(hr) && el) hr2 = IUIAutomation_CompareElements(U, focus, el, &same);
    printf("  %s: fg_same=%d GetFocusedElement hr=0x%08lX CompareElements hr=0x%08lX same=%d\n", tag, now == fg,
           (unsigned long)hr, (unsigned long)hr2, same);
    if (el && !same) elinfo("    yangi fokus", el);
    if (el) IUIAutomationElement_Release(el);
    return now == fg && same;
}

/* main.c conv_range_at bilan bir xil + har qadam chiqishi */
static IUIAutomationTextRange *range_at(IUIAutomationTextRange *sel, size_t off, size_t len)
{
    IUIAutomationTextRange *r = NULL;
    int ms = 0, me = 0;
    HRESULT h1 = IUIAutomationTextRange_Clone(sel, &r);
    if (FAILED(h1) || !r) { printf("    Clone hr=0x%08lX\n", (unsigned long)h1); return NULL; }
    HRESULT h2 = IUIAutomationTextRange_MoveEndpointByRange(r, TextPatternRangeEndpoint_End, r, TextPatternRangeEndpoint_Start);
    HRESULT h3 = S_OK, h4;
    if (off) h3 = IUIAutomationTextRange_MoveEndpointByUnit(r, TextPatternRangeEndpoint_Start, TextUnit_Character, (int)off, &ms);
    int c1 = 9; IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_Start, r, TextPatternRangeEndpoint_End, &c1);
    h4 = IUIAutomationTextRange_MoveEndpointByUnit(r, TextPatternRangeEndpoint_End, TextUnit_Character, (int)len, &me);
    int c2 = 9; IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_Start, sel, TextPatternRangeEndpoint_Start, &c2);
    printf("    collapse hr=0x%08lX; start+%u hr=0x%08lX moved=%d (start-end cmp=%d); end+%u hr=0x%08lX moved=%d; start-vs-sel.start=%d\n",
           (unsigned long)h2, (unsigned)off, (unsigned long)h3, ms, c1, (unsigned)len, (unsigned long)h4, me, c2);
    return r;
}

/* --conv IN OUT: O'Z sinov matnimiz (UTF-8 fayl) → engine_text8 natijasi (kutilgan qiymat, qo'lda sinov skripti uchun).
   QAT'IY 4: OUT mavjud bo'lsa yoki IN bilan bir fayl bo'lsa — rad (hech narsa ustidan yozilmaydi). Buferlar tozalanadi. */
static int conv_file(const wchar_t *in, const wchar_t *out)
{
    static char src[1 << 20], dst[3 << 20];
    wchar_t fin[MAX_PATH], fout[MAX_PATH];
    size_t n, need = 0;
    int rc = 1;
    FILE *fi, *fo;
    if (!GetFullPathNameW(in, MAX_PATH, fin, NULL) || !GetFullPathNameW(out, MAX_PATH, fout, NULL)) return 1;
    if (!lstrcmpiW(fin, fout) || GetFileAttributesW(fout) != INVALID_FILE_ATTRIBUTES) {
        printf("--conv: OUT mavjud yoki IN bilan bir xil — rad\n");
        return 2;
    }
    if (!(fi = _wfopen(fin, L"rb"))) return 1;
    n = fread(src, 1, sizeof src, fi);
    fclose(fi);
    if (engine_text8(src, n, dst, sizeof dst, 0, &need, NULL) == ENGINE_OK && (fo = _wfopen(fout, L"wb")) != NULL) {
        rc = fwrite(dst, 1, need, fo) == need ? 0 : 1;
        fclose(fo);
    }
    sel_wipe(src, sizeof src);
    sel_wipe(dst, sizeof dst);
    return rc;
}

int wmain(int argc, wchar_t **argv)
{
    int waitms = 0, doselect = 0;
    HWND want = NULL;
    for (int i = 1; i < argc; i++) {
        if (!wcscmp(argv[i], L"--conv") && i + 2 < argc) return conv_file(argv[i + 1], argv[i + 2]);
        if (!wcscmp(argv[i], L"--wait") && i + 1 < argc) waitms = _wtoi(argv[++i]);
        else if (!wcscmp(argv[i], L"--select")) doselect = 1;
        else if (!wcscmp(argv[i], L"--hwnd") && i + 1 < argc) want = (HWND)(ULONG_PTR)wcstoul(argv[++i], NULL, 16);
    }
    if (want) printf("SetForegroundWindow=%d\n", SetForegroundWindow(want));
    if (waitms) Sleep((DWORD)waitms);
    CoInitializeEx(NULL, COINIT_MULTITHREADED);
    IUIAutomation2 *u2 = NULL;
    HRESULT hr = CoCreateInstance(&D_CLSID_CUIAutomation8, NULL, CLSCTX_INPROC_SERVER, &D_IID_IUIAutomation2, (void **)&u2);
    printf("CUIAutomation8 hr=0x%08lX\n", (unsigned long)hr);
    if (FAILED(hr) || !u2) return 1;
    IUIAutomation2_put_ConnectionTimeout(u2, 1000);
    IUIAutomation2_put_TransactionTimeout(u2, 3000);
    U = (IUIAutomation *)u2;

    HWND fg = GetForegroundWindow();
    DWORD fpid = 0; GetWindowThreadProcessId(fg, &fpid);
    printf("1. fg=%p pid=%lu\n", (void *)fg, (unsigned long)fpid);
    IUIAutomationElement *focus = NULL;
    hr = IUIAutomation_GetFocusedElement(U, &focus);
    printf("   GetFocusedElement hr=0x%08lX\n", (unsigned long)hr);
    if (!focus) return 1;
    if (elinfo("fokus", focus)) { printf("fokus parol maydoni (yoki IsPassword o'qilmadi) — matn o'qilmaydi\n"); return 1; }

    /* 3. TextPattern: fokusda yoki ≤ 3 ota-element */
    IUIAutomationTextPattern *tp = NULL;
    IUIAutomationElement *cur = focus; IUIAutomationElement_AddRef(cur);
    IUIAutomationTreeWalker *w = NULL;
    for (int depth = 0;; depth++) {
        hr = IUIAutomationElement_GetCurrentPatternAs(cur, UIA_TextPatternId, &D_IID_IUIAutomationTextPattern, (void **)&tp);
        printf("3. depth=%d GetCurrentPatternAs hr=0x%08lX tp=%p\n", depth, (unsigned long)hr, (void *)tp);
        if (tp) {
            enum SupportedTextSelection sts = 0;
            IUIAutomationTextPattern_get_SupportedTextSelection(tp, &sts);
            if (elinfo("   TextPattern elementi", cur)) { printf("TextPattern elementi parol — matn o'qilmaydi\n"); return 1; }
            printf("4. SupportedTextSelection=%d\n", (int)sts);
            break;
        }
        IUIAutomationElement *par = NULL;
        if (depth == 3) break;
        if (!w) IUIAutomation_get_ControlViewWalker(U, &w);
        if (!w || FAILED(IUIAutomationTreeWalker_GetParentElement(w, cur, &par)) || !par) break;
        IUIAutomationElement_Release(cur); cur = par;
    }
    if (!tp) { printf("TextPattern yo'q\n"); return 1; }

    /* 5. tanlov */
    IUIAutomationTextRange *sel = NULL;
    if (get_sel(tp, &sel, "5.") != 1 || !sel) { printf("tanlov 1 ta emas\n"); return 1; }

    /* 6. o'qish */
    u16char *text; size_t n;
    hr = rtext(sel, (int)SEL_READ_MAX + 1, &text, &n);
    printf("6. GetText(65537) hr=0x%08lX\n", (unsigned long)hr);
    dump("tanlov", text, n);

    /* 7. reja */
    SelPlan plan; memset(&plan, 0, sizeof plan);
    int rc = sel_plan(text, n, &plan);
    printf("7. sel_plan=%d nseg=%u typed=%u\n", rc, (unsigned)plan.nseg, (unsigned)plan.typed);
    for (size_t k = 0; k < plan.nseg; k++)
        printf("   seg[%u] src_off=%u src_len=%u dst_off=%u dst_len=%u cp_off=%u\n", (unsigned)k, (unsigned)plan.seg[k].src_off,
               (unsigned)plan.seg[k].src_len, (unsigned)plan.seg[k].dst_off, (unsigned)plan.seg[k].dst_len,
               (unsigned)sel_cp_offset(text, plan.seg[k].src_off));
    if (rc != SEL_OK) return 1;

    /* 9. qayta tekshiruv */
    printf("9.\n");
    same_focus(focus, fg, "same_focus");
    IUIAutomationTextRange *sel2 = NULL;
    if (get_sel(tp, &sel2, "qayta") == 1 && sel2) {
        range_is(sel2, text, n, "tanlov == o'qilgan");
        IUIAutomationTextRange_Release(sel);
        sel = sel2;
    }

    /* Qo'shimcha: butun tanlov uzunligi Character birligida (boshi → oxiri) */
    {
        IUIAutomationTextRange *r = NULL; int mv = 0, mv2 = 0;
        IUIAutomationTextRange_Clone(sel, &r);
        IUIAutomationTextRange_MoveEndpointByRange(r, TextPatternRangeEndpoint_End, r, TextPatternRangeEndpoint_Start);
        hr = IUIAutomationTextRange_MoveEndpointByUnit(r, TextPatternRangeEndpoint_End, TextUnit_Character, (int)n, &mv);
        int c = 9; IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_End, sel, TextPatternRangeEndpoint_End, &c);
        printf("   [qo'shimcha] boshi+%u Character: hr=0x%08lX moved=%d end-vs-sel.end=%d\n", (unsigned)n, (unsigned long)hr, mv, c);
        range_is(r, text, n, "[qo'shimcha] shu oraliq");
        IUIAutomationTextRange_Release(r);
        /* oxiridan orqaga */
        IUIAutomationTextRange_Clone(sel, &r);
        IUIAutomationTextRange_MoveEndpointByRange(r, TextPatternRangeEndpoint_Start, r, TextPatternRangeEndpoint_End);
        hr = IUIAutomationTextRange_MoveEndpointByUnit(r, TextPatternRangeEndpoint_Start, TextUnit_Character, -(int)n, &mv2);
        c = 9; IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_Start, sel, TextPatternRangeEndpoint_Start, &c);
        printf("   [qo'shimcha] oxiri-%u Character: hr=0x%08lX moved=%d start-vs-sel.start=%d\n", (unsigned)n, (unsigned long)hr, mv2, c);
        IUIAutomationTextRange_Release(r);
    }

    /* 10. segment oraliqlari — main.c conv_seg_range bilan bir xil: A (oldingi siljish bilan), B (kod nuqtalari),
       C (prefiks matn uzunligi bo'yicha ikkilik qidiruv) */
    IUIAutomationTextRange *rng[SEL_SEG_MAX]; memset(rng, 0, sizeof rng);
    size_t lab[SEL_SEG_MAX]; memset(lab, 0, sizeof lab);
    size_t shift = 0, xmin = 0;
    for (size_t k = 0; k < plan.nseg; k++) {
        const SelSeg *s = &plan.seg[k];
        size_t off = s->src_off, cand[4] = { off >= shift ? off - shift : off, sel_cp_offset(text, off), 0, 0 };
        printf("10. seg[%u] shift=%u xmin=%u\n", (unsigned)k, (unsigned)shift, (unsigned)xmin);
        for (int model = 0; model < 4; model++) {
            if (model == 2) {
                size_t lo = xmin, hi = off; int probes = 0;
                while (lo < hi) {
                    size_t mid = lo + (hi - lo) / 2;
                    long g = -1;
                    IUIAutomationTextRange *p = range_at(sel, 0, mid);
                    int cmp = 1;
                    if (p) IUIAutomationTextRange_CompareEndpoints(p, TextPatternRangeEndpoint_End, sel, TextPatternRangeEndpoint_End, &cmp);
                    if (p && cmp <= 0) { u16char *t; size_t tn; if (SUCCEEDED(rtext(p, (int)off + 1, &t, &tn))) { g = (long)tn; tfree(t, tn); } }
                    if (p) IUIAutomationTextRange_Release(p);
                    probes++;
                    if (g >= 0 && (size_t)g < off) lo = mid + 1; else hi = mid;
                }
                printf("    model C: qidiruv %d urinish, x=%u\n", probes, (unsigned)lo);
                cand[2] = lo; cand[3] = lo > xmin ? lo - 1 : lo;
            }
            size_t x = cand[model];
            int dup = 0;
            for (int j = 0; j < model; j++) if (cand[j] == x) dup = 1;
            if (dup) { printf("    nomzod %c takror\n", "ABCc"[model]); continue; }
            printf("   nomzod %c x=%u\n", "ABCc"[model], (unsigned)x);
            IUIAutomationTextRange *r = range_at(sel, x, s->src_len);
            int cmp = 1;
            if (r) IUIAutomationTextRange_CompareEndpoints(r, TextPatternRangeEndpoint_End, sel, TextPatternRangeEndpoint_End, &cmp);
            if (r && cmp > 0) printf("    oraliq tanlovdan tashqarida — o'qilmaydi\n");
            if (r && cmp <= 0) {   /* main.c conv_range_match: matn == text[off - p, off + len), p ≤ 16, bir qatorda */
                u16char *t; size_t tn, q = 0; int eq = 0;
                if (SUCCEEDED(rtext(r, (int)s->src_len + 17, &t, &tn))) {
                    if (tn >= s->src_len && (q = tn - s->src_len) <= 16 && q <= off && !memcmp(t, text + off - q, tn * sizeof(u16char))) {
                        eq = 1;
                        for (size_t i = off - q; i < off; i++) if (sel_is_hard(text[i]) && text[i] != '\t') eq = 0;
                    }
                    printf("    tasdiq: len=%u (kutilgan %u) raqam p=%u eq=%d\n", (unsigned)tn, (unsigned)s->src_len, (unsigned)q, eq);
                    tfree(t, tn);
                }
                if (eq) { rng[k] = r; lab[k] = q; shift = off - x; xmin = x + s->src_len; break; }
            }
            if (r) IUIAutomationTextRange_Release(r);
        }
        printf("   seg[%u] natija: %s\n", (unsigned)k, rng[k] ? "OK" : "NULL (o'tkaziladi)");
    }

    /* 11. Select + tekshiruv (yozuvsiz) */
    if (doselect) {
        for (size_t k = plan.nseg; k-- > 0;) {
            const SelSeg *s = &plan.seg[k];
            printf("11. seg[%u]\n", (unsigned)k);
            if (!rng[k]) { printf("  o'tkazildi\n"); continue; }
            same_focus(focus, fg, "Select oldidan");
            hr = IUIAutomationTextRange_Select(rng[k]);
            printf("  Select hr=0x%08lX\n", (unsigned long)hr);
            IUIAutomationTextRange *c2 = NULL;
            int cnt = get_sel(tp, &c2, "Select'dan keyin");
            if (cnt == 1 && c2) range_is(c2, text + s->src_off - lab[k], lab[k] + s->src_len, "tanlov == raqam+segment");
            if (c2) IUIAutomationTextRange_Release(c2);
            same_focus(focus, fg, "Select'dan keyin");
        }
    }

    for (size_t k = 0; k < SEL_SEG_MAX; k++) if (rng[k]) IUIAutomationTextRange_Release(rng[k]);
    sel_plan_free(&plan);
    tfree(text, n);
    IUIAutomationTextRange_Release(sel);
    IUIAutomationTextPattern_Release(tp);
    IUIAutomationElement_Release(cur);
    IUIAutomationElement_Release(focus);
    if (w) IUIAutomationTreeWalker_Release(w);
    IUIAutomation_Release(U);
    CoUninitialize();
    printf("tugadi\n");
    return 0;
}
