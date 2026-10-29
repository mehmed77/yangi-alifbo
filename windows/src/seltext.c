/* Belgilangan matnni o'girish — sof mantiq (W-018): reja (segmentlar), klaviatura hodisalari, tugma satri, qaror, xabarlar. */
#include <stdlib.h>
#include <string.h>
#include "seltext.h"

int sel_is_hard(u16char c)
{
    return c < 0x20 || c == 0x7F || c == 0x85 || c == 0x2028 || c == 0x2029 || c == 0xFFFC || (c >= 0xD800 && c <= 0xDFFF);
}

int sel_is_soft(u16char c)
{
    if (sel_is_hard(c)) return 0;
    return (engine_uni_props(c) & 8) != 0 || c == 0x00A0 || c == 0x2007 || c == 0x202F;
}

void sel_wipe(void *p, size_t bytes)
{
    volatile unsigned char *b = (volatile unsigned char *)p;
    if (!b) return;
    while (bytes--) *b++ = 0;
}

static void wipe_free(void *p, size_t bytes)
{
    if (!p) return;
    sel_wipe(p, bytes);
    free(p);
}

void sel_plan_free(SelPlan *p)
{
    if (!p) return;
    /* engine_text16 faqat dst_len birlik yozadi — qolgan qism hech qachon matn bo'lmagan */
    wipe_free(p->dst, p->dst_len * sizeof(u16char));
    if (p->seg) wipe_free(p->seg, SEL_SEG_MAX * sizeof(SelSeg));
    memset(p, 0, sizeof *p);
}

size_t sel_cp_offset(const u16char *s, size_t u16off)
{
    size_t cp = 0;
    if (!s) return 0;
    for (size_t i = 0; i < u16off; i++, cp++)
        if (s[i] >= 0xD800 && s[i] <= 0xDBFF && i + 1 < u16off && s[i + 1] >= 0xDC00 && s[i + 1] <= 0xDFFF) i++;
    return cp;
}

size_t sel_keys(const u16char *s, size_t len, SelKey *out, size_t cap)
{
    if (!s || !out || len == 0 || len > cap / 2) return 0;
    for (size_t i = 0; i < len; i++) if (sel_is_hard(s[i])) return 0;
    for (size_t i = 0; i < len; i++) {
        out[2 * i].unit = s[i];     out[2 * i].up = 0;
        out[2 * i + 1].unit = s[i]; out[2 * i + 1].up = 1;
    }
    return 2 * len;
}

/* ---------- Reja ---------- */
static int is_letter(u16char c) { return (engine_uni_props(c) & 1) != 0; }

/* Bitta run (qattiq belgisiz) ichida tokenlar parallel yuriladi. Ajratuvchilar va tokenlar soni teng bo'lsa:
   1 — birinchi..oxirgi o'zgargan token chegaralari [*s0,*s1) / [*d0,*d1); 0 — farq yo'q; -1 — tekislanmadi. */
static int run_tokens(const u16char *a, size_t na, const u16char *b, size_t nb, size_t *s0, size_t *s1, size_t *d0, size_t *d1)
{
    size_t i = 0, j = 0;
    int found = 0;
    for (;;) {
        size_t i2 = i, j2 = j;
        while (i2 < na && sel_is_soft(a[i2])) i2++;
        while (j2 < nb && sel_is_soft(b[j2])) j2++;
        if (i2 - i != j2 - j || memcmp(a + i, b + j, (i2 - i) * sizeof(u16char)) != 0) return -1;
        i = i2; j = j2;
        if (i == na || j == nb) return (i == na && j == nb) ? found : -1;
        while (i2 < na && !sel_is_soft(a[i2])) i2++;
        while (j2 < nb && !sel_is_soft(b[j2])) j2++;
        if (i2 - i != j2 - j || memcmp(a + i, b + j, (i2 - i) * sizeof(u16char)) != 0) {
            if (!found) { *s0 = i; *d0 = j; found = 1; }
            *s1 = i2; *d1 = j2;
        }
        i = i2; j = j2;
    }
}

/* Run farqi → bitta segment (run ichidagi ofsetlar). 0 — o'zgarish yo'q. */
static int run_segment(const u16char *a, size_t na, const u16char *b, size_t nb, SelSeg *s)
{
    size_t s0 = 0, s1 = na, d0 = 0, d1 = nb;
    if (na == nb && memcmp(a, b, na * sizeof(u16char)) == 0) return 0;
    if (run_tokens(a, na, b, nb, &s0, &s1, &d0, &d1) < 0) { s0 = 0; s1 = na; d0 = 0; d1 = nb; }
    /* Chegaralar ichkariga faqat bir xil va harf bo'lmagan birliklar bo'yicha qisqaradi (tinish belgisi qayta yozilmasin);
       ikkala tomonda kamida 1 birlik qoladi */
    while (s1 - s0 > 1 && d1 - d0 > 1 && a[s0] == b[d0] && !is_letter(a[s0])) { s0++; d0++; }
    while (s1 - s0 > 1 && d1 - d0 > 1 && a[s1 - 1] == b[d1 - 1] && !is_letter(a[s1 - 1])) { s1--; d1--; }
    s->src_off = s0; s->src_len = s1 - s0;
    s->dst_off = d0; s->dst_len = d1 - d0;
    return 1;
}

int sel_plan(const u16char *src, size_t n, SelPlan *p)
{
    if (!p) return SEL_EARG;
    memset(p, 0, sizeof *p);
    if (!src && n) return SEL_EARG;
    if (n > SEL_READ_MAX) return SEL_ETOOLONG;
    if (n == 0) return SEL_NOCHANGE;

    size_t cap = ENGINE_TEXT16_MAX(n);
    u16char *dst = malloc(cap * sizeof(u16char));
    if (!dst) return SEL_ENOMEM;
    size_t m = engine_text16(src, n, dst, cap, 0);
    if (m == ENGINE_TEXT_ERR || m > cap) { wipe_free(dst, cap * sizeof(u16char)); return SEL_EARG; }
    if (m == n && memcmp(src, dst, n * sizeof(u16char)) == 0) { wipe_free(dst, m * sizeof(u16char)); return SEL_NOCHANGE; }

    SelSeg *seg = malloc(SEL_SEG_MAX * sizeof(SelSeg));
    if (!seg) { wipe_free(dst, m * sizeof(u16char)); return SEL_ENOMEM; }

    size_t i = 0, j = 0, nseg = 0, typed = 0;
    int rc = SEL_OK;
    for (;;) {
        size_t ie = i, je = j;
        while (ie < n && !sel_is_hard(src[ie])) ie++;
        while (je < m && !sel_is_hard(dst[je])) je++;
        SelSeg s;
        if (run_segment(src + i, ie - i, dst + j, je - j, &s)) {
            if (s.dst_len == 0) { rc = SEL_ESHAPE; break; }          /* butun run yo'qoldi — yozib bo'lmaydi */
            if (nseg == SEL_SEG_MAX) { rc = SEL_ETOOMANY; break; }
            s.src_off += i; s.dst_off += j;
            typed += s.dst_len;
            if (typed > SEL_WRITE_MAX) { rc = SEL_ETOOMANY; break; }
            seg[nseg++] = s;
        }
        if (ie == n || je == m) { if (ie != n || je != m) rc = SEL_ESHAPE; break; }
        if (src[ie] != dst[je]) { rc = SEL_ESHAPE; break; }       /* qattiq belgilar ketma-ketligi bir xil bo'lishi shart */
        i = ie + 1; j = je + 1;
    }
    if (rc != SEL_OK) {
        wipe_free(dst, m * sizeof(u16char));
        wipe_free(seg, SEL_SEG_MAX * sizeof(SelSeg));
        return rc;
    }
    p->dst = dst; p->dst_len = m;
    p->seg = seg; p->nseg = nseg;
    p->typed = typed;
    return SEL_OK;
}

/* ---------- Tugma satri (W-020) ---------- */
static int hk_space(u16char c) { return c == ' ' || c == '\t'; }
static u16char hk_lower(u16char c)
{
    if ((c >= 'A' && c <= 'Z') || c == 0xD6 || c == 0xC7) return (u16char)(c + 0x20);   /* Ö → ö, Ç → ç */
    return c;
}
/* s[0..n) == w (ASCII yoki UTF-16 kichik harfli namuna), registrga befarq */
static int hk_eq(const u16char *s, size_t n, const u16char *w)
{
    size_t k = 0;
    for (; w[k]; k++) if (k >= n || hk_lower(s[k]) != w[k]) return 0;
    return k == n;
}
static const u16char HK_CTRL[] = {'c', 't', 'r', 'l', 0}, HK_CONTROL[] = {'c', 'o', 'n', 't', 'r', 'o', 'l', 0},
                     HK_SHIFT[] = {'s', 'h', 'i', 'f', 't', 0}, HK_ALT[] = {'a', 'l', 't', 0},
                     HK_0[] = {'0', 0}, HK_OFF[] = {'o', 'f', 'f', 0}, HK_OCIQ[] = {0xF6, 0xE7, 'i', 'q', 0};

static unsigned hk_mod(const u16char *s, size_t n)
{
    if (hk_eq(s, n, HK_CTRL) || hk_eq(s, n, HK_CONTROL)) return SEL_MOD_CTRL;
    if (hk_eq(s, n, HK_SHIFT)) return SEL_MOD_SHIFT;
    if (hk_eq(s, n, HK_ALT)) return SEL_MOD_ALT;
    return 0;
}

/* A–Z, 0–9, F1–F24 (F12 — debugger uchun band [8]) → vk; aks holda 0 */
static unsigned hk_key(const u16char *s, size_t n)
{
    if (n == 1) {
        u16char c = s[0];
        if (c >= 'a' && c <= 'z') return (unsigned)(c - 0x20);
        if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) return c;
        return 0;
    }
    if ((n == 2 || n == 3) && (s[0] == 'F' || s[0] == 'f') && s[1] >= '1' && s[1] <= '9') {
        unsigned v = (unsigned)(s[1] - '0');
        if (n == 3) {
            if (s[2] < '0' || s[2] > '9') return 0;
            v = v * 10 + (unsigned)(s[2] - '0');
        }
        if (v < 1 || v > 24 || v == 12) return 0;
        return 0x70 + v - 1;
    }
    return 0;
}

int sel_hotkey_parse(const u16char *s, size_t n, SelHotkey *out)
{
    if (!out || (!s && n) || n > 63) return SEL_HK_BAD;
    size_t a = 0, b = n;
    while (a < b && hk_space(s[a])) a++;
    while (b > a && hk_space(s[b - 1])) b--;
    if (a == b || hk_eq(s + a, b - a, HK_0) || hk_eq(s + a, b - a, HK_OFF) || hk_eq(s + a, b - a, HK_OCIQ)) return SEL_HK_OFF;

    unsigned mods = 0, vk = 0;
    for (size_t i = a;;) {
        size_t e = i;
        while (e < b && s[e] != '+') e++;
        size_t t0 = i, t1 = e;
        while (t0 < t1 && hk_space(s[t0])) t0++;
        while (t1 > t0 && hk_space(s[t1 - 1])) t1--;
        if (t0 == t1) return SEL_HK_BAD;                 /* "Ctrl++Y", oxirida "+" */
        unsigned m = hk_mod(s + t0, t1 - t0);
        if (e < b) {                                     /* modifikator bo'lishi shart, takrorsiz */
            if (!m || (mods & m)) return SEL_HK_BAD;
            mods |= m;
            i = e + 1;
            continue;
        }
        if (m) return SEL_HK_BAD;                        /* tugmasiz satr ("Ctrl+Shift") */
        vk = hk_key(s + t0, t1 - t0);
        if (!vk) return SEL_HK_BAD;
        break;
    }
    /* Ruxsat: Ctrl+Shift, Alt+Shift, Ctrl+Alt+Shift (Ctrl+Alt = AltGr; bitta modifikator — ilova tugmalari) */
    if (mods != (SEL_MOD_CTRL | SEL_MOD_SHIFT) && mods != (SEL_MOD_ALT | SEL_MOD_SHIFT)
        && mods != (SEL_MOD_CTRL | SEL_MOD_ALT | SEL_MOD_SHIFT)) return SEL_HK_BAD;
    out->mods = mods;
    out->vk = vk;
    return SEL_HK_OK;
}

/* Ishorasiz son → o'nlik satr (snprintf'siz: mingw'da u o'z stdio'sini exe'ga qo'shadi, ~25 KB) */
static size_t utoa10(unsigned v, char *out)
{
    char t[12];
    size_t k = 0, n = 0;
    do { t[k++] = (char)('0' + v % 10); v /= 10; } while (v);
    while (k) out[n++] = t[--k];
    out[n] = 0;
    return n;
}

size_t sel_hotkey_format(SelHotkey hk, char *utf8, size_t cap)
{
    char key[4];
    if ((hk.vk >= 'A' && hk.vk <= 'Z') || (hk.vk >= '0' && hk.vk <= '9')) { key[0] = (char)hk.vk; key[1] = 0; }
    else if (hk.vk >= 0x70 && hk.vk <= 0x87 && hk.vk != 0x7B) { key[0] = 'F'; utoa10(hk.vk - 0x70 + 1, key + 1); }
    else { if (utf8 && cap) utf8[0] = 0; return 0; }
    char buf[32];
    buf[0] = 0;
    if (hk.mods & SEL_MOD_CTRL) strcat(buf, "Ctrl+");
    if (hk.mods & SEL_MOD_ALT) strcat(buf, "Alt+");
    if (hk.mods & SEL_MOD_SHIFT) strcat(buf, "Shift+");
    strcat(buf, key);
    size_t k = strlen(buf);
    if (!utf8 || k >= cap) { if (utf8 && cap) utf8[0] = 0; return 0; }
    memcpy(utf8, buf, k + 1);
    return k;
}

/* ---------- Qaror va xabarlar ---------- */
int sel_decide(const SelFacts *f)
{
    if (!f) return SEL_M_NOUIA;
    if (f->fg_none || f->fg_blocked) return SEL_M_BLOCKED;
    if (f->win32_password || f->watcher_password || f->focus_password || f->pattern_password) return SEL_M_PASSWORD;
    if (f->uia_failed) return SEL_M_NOUIA;
    if (f->pid_mismatch) return SEL_M_CHANGED;
    if (f->no_pattern || f->no_text_selection) return SEL_M_NOTEXT;
    if (f->sel_count <= 0) return f->is_excel ? SEL_M_EXCEL : SEL_M_NOSEL;
    if (f->sel_count > 1) return SEL_M_MULTI;
    return SEL_GO;
}

int sel_plan_message(int rc)
{
    switch (rc) {
    case SEL_OK: return SEL_GO;
    case SEL_NOCHANGE: return SEL_M_NOCHANGE;
    case SEL_ETOOMANY: return SEL_M_TOOMANY;
    case SEL_ESHAPE: return SEL_M_SHAPE;
    default: return SEL_M_TOOLONG;
    }
}

int sel_typed_eq(u16char got, u16char want)
{
    return got == want || (want == '\'' && (got == 0x2019 || got == 0x2018)) || (want == '"' && (got == 0x201D || got == 0x201C));
}

int sel_label_ok(const u16char *text, size_t off, size_t q)
{
    if (q > SEL_LABEL_MAX || q > off || (q && !text)) return 0;
    for (size_t i = off - q; i < off; i++) if (sel_is_hard(text[i]) && text[i] != '\t') return 0;
    return 1;
}

int sel_finish(int code, int wrote)
{
    return code == SEL_M_PARTIAL && !wrote ? SEL_M_NOTWRITTEN : code;
}

int sel_key_cancels(unsigned vk, int down, int modifier, unsigned hk_vk, int *hk_held)
{
    int held = hk_held && *hk_held;
    if (!down) {
        if (vk == hk_vk && hk_held) *hk_held = 0;
        return 0;
    }
    if (modifier) return 0;
    if (vk == hk_vk && held) return 0;                   /* tugmaning avtomatik takrori */
    return 1;
}

static const char *const MSG[SEL_M__COUNT] = {
    "",
    "Bu oynada işlamaydi: administrator huquqidagi yoki istisno qilingan dastur.",
    "Parol maydonida işlamaydi.",
    "Windows UI Automation javob bermadi — heç narsa özgartirilmadi.",
    "Oyna yoki belgilangan matn özgardi — heç narsa özgartirilmadi.",
    "Bu dasturda belgilangan matnni öqib bölmadi — işlamaydi.",
    "Matn belgilanmagan. Avval öğiriladigan matnni belgilang.",
    "Excel: katakni F2 bilan tahrirlaş rejimiga ötkazing va matnni belgilang.",
    "Bir neçta joy belgilangan — bittasini belgilang.",
    "Juda uzun (65 536 belgidan köp). Kiçikroq qismni belgilang.",
    "Özgarişlar juda köp. Kiçikroq qismni belgilang.",
    "Tugmalarni qöyib yuboring va qayta bosing.",
    "Dastur javob bermadi — heç narsa özgartirilmadi.",
    "Özgariş yöq: matn allaqaçon yangi alifboda.",
    "Qisman öğirildi (%u / %u joy). Ctrl+Z bilan qaytariş mumkin.",
    "{hk} boşqa dastur tomonidan band. settings.ini dagi ConvertHotkey ni özgartiring.",
    "ConvertHotkey nötöğri — {hk} işlatilmoqda.",
    "Bu matnni klaviatura bilan özgartirib bölmaydi — böş qator hosil böladi. Heç narsa özgartirilmadi.",
    "Öğirib bölmadi — matn özgartirilmadi.",
};

const char *sel_message(int code)
{
    if (code < 0 || code >= SEL_M__COUNT) return "";
    return MSG[code];
}

size_t sel_message_fill(int code, const char *hk, unsigned done, unsigned total, char *out, size_t cap)
{
    if (!out || !cap) return 0;
    const char *t = sel_message(code);
    size_t k = 0;
    int nu = 0;
    if (!hk) hk = "";
    while (*t) {
        char num[12];
        const char *ins = NULL;
        size_t skip = 1;
        if (t[0] == '{' && strncmp(t, "{hk}", 4) == 0) { ins = hk; skip = 4; }
        else if (t[0] == '%' && t[1] == 'u') { utoa10(nu++ == 0 ? done : total, num); ins = num; skip = 2; }
        size_t l = ins ? strlen(ins) : 1;
        if (k + l >= cap) { out[0] = 0; return 0; }
        memcpy(out + k, ins ? ins : t, l);
        k += l;
        t += skip;
    }
    out[k] = 0;
    return k;
}
