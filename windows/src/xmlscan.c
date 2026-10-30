/* Oqimli XML skaner (W-025): yaxshi shakllanganlik (teg juftlari, ildiz), nomlar fazosi stek bilan, chegaralar. */
#include <stdlib.h>
#include <string.h>
#include "xmlscan.h"
#include "docconv.h"

/* Faqat ikkita URI satri exe'da (darvoza --profile convert ularni aynan ruxsat etadi, W-024) */
static const char NS_W[] = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
static const char NS_S[] = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";

typedef struct { size_t name_off, name_len; int ns; unsigned nb; } Open;      /* nb — shu element ochilgandagi bog'lanishlar soni */
typedef struct { size_t pre_off, pre_len; int ns; int bound; } Bind;          /* pre_len 0 — default ns; bound 0 — xmlns="" */

struct XmlScan {
    const uint8_t *p;
    size_t n, i;
    unsigned depth, nb, pend_nb;
    int pend_pop, root_done, started;
    Open st[XS_DEPTH_MAX];
    Bind b[XS_NS_MAX];
};

static int is_ws(uint8_t c) { return c == ' ' || c == '\t' || c == '\r' || c == '\n'; }
static int name_end(uint8_t c) { return is_ws(c) || c == '/' || c == '>' || c == '=' || c == '<' || c == '?'; }

static int ns_of_uri(const uint8_t *v, size_t n)
{
    if (n == sizeof NS_W - 1 && memcmp(v, NS_W, n) == 0) return XS_NS_W;
    if (n == sizeof NS_S - 1 && memcmp(v, NS_S, n) == 0) return XS_NS_S;
    return XS_NS_OTHER;
}

/* Teg ichidagi keyingi atribut: [*i, end) — '>' yoki '/>' gacha. 1 — topildi, 0 — tugadi, < 0 — sintaksis */
static int next_attr(const uint8_t *p, size_t end, size_t *i, size_t *no, size_t *nl, size_t *vo, size_t *vl)
{
    size_t k = *i;
    while (k < end && is_ws(p[k])) k++;
    if (k >= end || p[k] == '>' || p[k] == '/' || p[k] == '?') { *i = k; return 0; }
    size_t s = k;
    while (k < end && !name_end(p[k])) k++;
    if (k == s) return XS_ESYNTAX;
    *no = s; *nl = k - s;
    while (k < end && is_ws(p[k])) k++;
    if (k >= end || p[k] != '=') return XS_ESYNTAX;
    k++;
    while (k < end && is_ws(p[k])) k++;
    if (k >= end || (p[k] != '"' && p[k] != '\'')) return XS_ESYNTAX;
    uint8_t q = p[k++];
    size_t v = k;
    while (k < end && p[k] != q) { if (p[k] == '<') return XS_ESYNTAX; k++; }
    if (k >= end) return XS_ESYNTAX;
    *vo = v; *vl = k - v;
    *i = k + 1;
    if (*i < end && !is_ws(p[*i]) && p[*i] != '>' && p[*i] != '/' && p[*i] != '?') return XS_ESYNTAX;
    return 1;
}

/* Prefiks → ns (eng yaqin bog'lanish). pl == 0 — default ns. Bog'lanmagan prefiks → -1 */
static int resolve(const XmlScan *s, const uint8_t *pre, size_t pl)
{
    if (pl == 3 && memcmp(pre, "xml", 3) == 0) return XS_NS_OTHER;
    for (unsigned k = s->nb; k-- > 0;) {
        const Bind *b = &s->b[k];
        if (b->pre_len == pl && (pl == 0 || memcmp(s->p + b->pre_off, pre, pl) == 0)) return b->bound ? b->ns : (pl ? -1 : XS_NS_OTHER);
    }
    return pl ? -1 : XS_NS_OTHER;
}

static int elem_ns(const XmlScan *s, size_t no, size_t nl)
{
    const uint8_t *c = memchr(s->p + no, ':', nl);
    return c ? resolve(s, s->p + no, (size_t)(c - (s->p + no))) : resolve(s, NULL, 0);
}

int xs_init(XmlScan **out, const uint8_t *p, size_t n)
{
    if (!out) return XS_ESYNTAX;
    *out = NULL;
    if (!p && n) return XS_ESYNTAX;
    if (n >= 2 && ((p[0] == 0xFE && p[1] == 0xFF) || (p[0] == 0xFF && p[1] == 0xFE))) return XS_EENC;
    if (n >= 2 && (p[0] == 0 || p[1] == 0)) return XS_EENC;                   /* BOMsiz UTF-16/32 */
    XmlScan *s = calloc(1, sizeof *s);
    if (!s) return XS_ENOMEM;
    s->p = p; s->n = n;
    if (n >= 3 && p[0] == 0xEF && p[1] == 0xBB && p[2] == 0xBF) s->i = 3;
    *out = s;
    return XS_OK;
}

void xs_free(XmlScan *s)
{
    if (s) dc_wipe_free(s, sizeof *s);
}

int xs_depth(const XmlScan *s) { return s ? (int)s->depth : 0; }

static const uint8_t *find2(const uint8_t *p, size_t from, size_t n, const char *pat)
{
    size_t m = strlen(pat);
    for (size_t k = from; k + m <= n; k++) if (p[k] == (uint8_t)pat[0] && memcmp(p + k, pat, m) == 0) return p + k;
    return NULL;
}

static int ci_eq(const uint8_t *a, size_t n, const char *b)
{
    if (strlen(b) != n) return 0;
    for (size_t k = 0; k < n; k++) {
        uint8_t c = a[k];
        if (c >= 'A' && c <= 'Z') c = (uint8_t)(c + 32);
        if (c != (uint8_t)b[k]) return 0;
    }
    return 1;
}

/* <?xml ...?> yoki <?nishon ...?> */
static int scan_pi(XmlScan *s, XmlTok *t)
{
    const uint8_t *p = s->p;
    size_t st = s->i, k = st + 2;
    const uint8_t *e = find2(p, k, s->n, "?>");
    if (!e) return XS_ESYNTAX;
    size_t end = (size_t)(e - p) + 2;
    if (end - st > XS_TAG_MAX) return XS_ELIMIT;
    size_t no = k;
    while (k < end - 2 && !is_ws(p[k])) k++;
    if (k == no) return XS_ESYNTAX;
    t->name_off = no; t->name_len = k - no;
    int isxml = ci_eq(p + no, k - no, "xml");
    if (isxml) {
        if (s->started || !(p[no] == 'x' && p[no + 1] == 'm' && p[no + 2] == 'l')) return XS_ESYNTAX;   /* faqat boshida */
        size_t i = k, ao, al, vo, vl;
        int r;
        while ((r = next_attr(p, end - 2, &i, &ao, &al, &vo, &vl)) == 1)
            if (al == 8 && memcmp(p + ao, "encoding", 8) == 0 && !ci_eq(p + vo, vl, "utf-8")) return XS_EENC;
        if (r < 0) return r;
        t->type = XT_DECL;
    } else t->type = XT_PI;
    t->off = st; t->len = end - st;
    s->i = end;
    return XS_OK;
}

int xs_next(XmlScan *s, XmlTok *t)
{
    if (!s || !t) return XS_ESYNTAX;
    memset(t, 0, sizeof *t);
    if (s->pend_pop) { s->nb = s->pend_nb; s->pend_pop = 0; }
    const uint8_t *p = s->p;
    size_t n = s->n, i = s->i;
    if (i >= n) {
        if (s->depth || !s->root_done) return XS_ESYNTAX;
        t->type = XT_EOF; t->off = n;
        return XS_OK;
    }
    int first = !s->started;
    if (p[i] != '<') {                                            /* matn */
        size_t k = i;
        while (k < n && p[k] != '<') k++;
        if (s->depth == 0) for (size_t j = i; j < k; j++) if (!is_ws(p[j])) return XS_ESYNTAX;   /* ildizdan tashqarida faqat bo'shliq */
        t->type = XT_TEXT; t->off = i; t->len = k - i;
        s->i = k;
        s->started = 1;
        return XS_OK;
    }
    if (i + 1 >= n) return XS_ESYNTAX;
    if (p[i + 1] == '?') { int r = scan_pi(s, t); s->started = 1; (void)first; return r; }
    s->started = 1;
    if (p[i + 1] == '!') {
        if (n - i >= 4 && memcmp(p + i, "<!--", 4) == 0) {
            const uint8_t *e = find2(p, i + 4, n, "-->");
            if (!e) return XS_ESYNTAX;
            t->type = XT_COMMENT; t->off = i; t->len = (size_t)(e - p) + 3 - i;
            s->i = t->off + t->len;
            return XS_OK;
        }
        if (n - i >= 9 && memcmp(p + i, "<![CDATA[", 9) == 0) {
            if (s->depth == 0) return XS_ESYNTAX;
            const uint8_t *e = find2(p, i + 9, n, "]]>");
            if (!e) return XS_ESYNTAX;
            t->type = XT_CDATA; t->off = i; t->len = (size_t)(e - p) + 3 - i;
            s->i = t->off + t->len;
            return XS_OK;
        }
        if (n - i >= 9 && memcmp(p + i, "<!DOCTYPE", 9) == 0) return XS_EDTD;
        return XS_ESYNTAX;
    }
    /* Teg: '>' qo'shtirnoq ichida bo'lishi mumkin — atributlar bo'yicha yuramiz */
    int end_tag = p[i + 1] == '/';
    size_t k = i + 1 + (size_t)end_tag, no = k;
    while (k < n && !name_end(p[k])) k++;
    if (k == no || k >= n) return XS_ESYNTAX;
    size_t nl = k - no;
    if (end_tag) {
        while (k < n && is_ws(p[k])) k++;
        if (k >= n || p[k] != '>') return XS_ESYNTAX;
        if (k + 1 - i > XS_TAG_MAX) return XS_ELIMIT;
        if (s->depth == 0) return XS_ESYNTAX;
        Open *o = &s->st[s->depth - 1];
        if (o->name_len != nl || memcmp(p + o->name_off, p + no, nl) != 0) return XS_ESYNTAX;
        t->type = XT_END; t->off = i; t->len = k + 1 - i; t->name_off = no; t->name_len = nl; t->ns = o->ns;
        s->nb = o->nb;
        s->depth--;
        if (s->depth == 0) s->root_done = 1;
        s->i = k + 1;
        return XS_OK;
    }
    if (s->depth == 0 && s->root_done) return XS_ESYNTAX;           /* ikkinchi ildiz */
    /* Teg oxiri ('>' qo'shtirnoqdan tashqarida) — avval chegarani tekshiramiz */
    size_t e = k;
    uint8_t q = 0;
    while (e < n) {
        uint8_t c = p[e];
        if (q) { if (c == q) q = 0; }
        else if (c == '"' || c == '\'') q = c;
        else if (c == '>') break;
        else if (c == '<') return XS_ESYNTAX;
        e++;
        if (e - i > XS_TAG_MAX) return XS_ELIMIT;
    }
    if (e >= n) return XS_ESYNTAX;
    size_t ai = k, ao, al, vo, vl;
    unsigned nb0 = s->nb;
    int r;
    while ((r = next_attr(p, e, &ai, &ao, &al, &vo, &vl)) == 1) {
        int dflt = al == 5 && memcmp(p + ao, "xmlns", 5) == 0;
        int pref = al > 6 && memcmp(p + ao, "xmlns:", 6) == 0;
        if (!dflt && !pref) continue;
        if (s->nb >= XS_NS_MAX) { s->nb = nb0; return XS_ELIMIT; }
        Bind *b = &s->b[s->nb++];
        b->pre_off = pref ? ao + 6 : 0; b->pre_len = pref ? al - 6 : 0;
        b->ns = ns_of_uri(p + vo, vl); b->bound = vl > 0;
        if (pref && vl == 0) { s->nb = nb0; return XS_ESYNTAX; }   /* xmlns:p="" — XML 1.0 nomlar fazosida mumkin emas */
    }
    if (r < 0) { s->nb = nb0; return r; }
    int empty = 0;
    if (ai + 1 == e && p[ai] == '/') { empty = 1; ai = e; }
    else if (ai != e) { s->nb = nb0; return XS_ESYNTAX; }
    int ns = elem_ns(s, no, nl);
    if (ns < 0) { s->nb = nb0; return XS_ESYNTAX; }
    /* Atribut prefikslari ham bog'langan bo'lishi shart; takroriy atribut (WFC: Unique Att Spec) — rad; ≤ XS_ATTR_MAX ta */
    size_t bi = k, na = 0;
    while ((r = next_attr(p, e, &bi, &ao, &al, &vo, &vl)) == 1) {
        const uint8_t *c = memchr(p + ao, ':', al);
        if (c && !(al > 6 && memcmp(p + ao, "xmlns:", 6) == 0) && resolve(s, p + ao, (size_t)(c - (p + ao))) < 0) {
            s->nb = nb0; return XS_ESYNTAX;
        }
        if (++na > XS_ATTR_MAX) { s->nb = nb0; return XS_ELIMIT; }
        size_t ci = bi, co, cl, cvo, cvl;
        while (next_attr(p, e, &ci, &co, &cl, &cvo, &cvl) == 1)
            if (cl == al && memcmp(p + co, p + ao, al) == 0) { s->nb = nb0; return XS_ESYNTAX; }
    }
    t->off = i; t->len = ai + 1 - i; t->name_off = no; t->name_len = nl; t->ns = ns;
    s->i = ai + 1;
    if (empty) {
        t->type = XT_EMPTY;
        s->pend_pop = 1; s->pend_nb = nb0;
        if (s->depth == 0) s->root_done = 1;
    } else {
        if (s->depth >= XS_DEPTH_MAX) { s->nb = nb0; return XS_EDEPTH; }
        Open *o = &s->st[s->depth++];
        o->name_off = no; o->name_len = nl; o->ns = ns; o->nb = nb0;
        t->type = XT_START;
    }
    return XS_OK;
}

int xs_local_is(const XmlScan *s, const XmlTok *t, const char *local)
{
    if (!s || !t || !local || !t->name_len) return 0;
    const uint8_t *nm = s->p + t->name_off, *c = memchr(nm, ':', t->name_len);
    size_t off = c ? (size_t)(c - nm) + 1 : 0, m = strlen(local);
    return t->name_len - off == m && memcmp(nm + off, local, m) == 0;
}

static int attr_scan(const XmlScan *s, const XmlTok *t, int ns, const char *name, size_t *voff, size_t *vlen)
{
    if (!s || !t || (t->type != XT_START && t->type != XT_EMPTY)) return 0;
    size_t i = t->name_off + t->name_len, end = t->off + t->len, ao, al, vo, vl, m = strlen(name);
    while (next_attr(s->p, end, &i, &ao, &al, &vo, &vl) == 1) {
        const uint8_t *a = s->p + ao;
        int hit;
        if (ns < 0) hit = al == m && memcmp(a, name, m) == 0;
        else {
            const uint8_t *c = memchr(a, ':', al);
            hit = c && !(al > 6 && memcmp(a, "xmlns:", 6) == 0) && al - (size_t)(c - a) - 1 == m && memcmp(c + 1, name, m) == 0
                  && resolve(s, a, (size_t)(c - a)) == ns;
        }
        if (hit) { if (voff) *voff = vo; if (vlen) *vlen = vl; return 1; }
    }
    return 0;
}

int xs_attr(const XmlScan *s, const XmlTok *t, const char *qname, size_t *voff, size_t *vlen)
{
    return qname ? attr_scan(s, t, -1, qname, voff, vlen) : 0;
}

int xs_attr_ns(const XmlScan *s, const XmlTok *t, int ns, const char *local, size_t *voff, size_t *vlen)
{
    return local && ns >= 0 ? attr_scan(s, t, ns, local, voff, vlen) : 0;
}

static void put(u16char *dst, size_t cap, size_t *j, u16char c)
{
    if (*j < cap) dst[*j] = c;
    (*j)++;
}

static int xml_char(unsigned long c)
{
    return c == 0x9 || c == 0xA || c == 0xD || (c >= 0x20 && c <= 0xD7FF) || (c >= 0xE000 && c <= 0xFFFD) || (c >= 0x10000 && c <= 0x10FFFF);
}

int xs_text_decode(const uint8_t *p, size_t n, u16char *dst, size_t cap, size_t *need)
{
    if (!need || (!p && n) || (!dst && cap)) return XS_ESYNTAX;
    *need = 0;
    size_t i = 0, j = 0;
    while (i < n) {
        size_t k = i;
        while (k < n && p[k] != '&' && p[k] != '\r') k++;
        if (k > i) {
            size_t m = 0;
            int rc = engine_utf8_to16((const char *)p + i, k - i, dst ? dst + (j < cap ? j : cap) : NULL,
                                      dst && j < cap ? cap - j : 0, ENGINE_UTF8_STRICT, &m, NULL);
            if (rc != ENGINE_OK && rc != ENGINE_ESPACE) return XS_EENC;
            if (rc == ENGINE_ESPACE && j < cap) {   /* qisman sig'di — qolganini o'lchash rejimida hisoblaymiz */
                j += m;
            } else j += m;
            i = k;
            continue;
        }
        if (p[i] == '\r') {                      /* XML 2.11: CRLF va yolg'iz CR → LF */
            put(dst, cap, &j, '\n');
            i += i + 1 < n && p[i + 1] == '\n' ? 2 : 1;
            continue;
        }
        /* entity */
        size_t e = i + 1;
        while (e < n && e - i <= 12 && p[e] != ';') e++;
        if (e >= n || p[e] != ';') return XS_EENTITY;
        const uint8_t *nm = p + i + 1;
        size_t nl = e - i - 1;
        unsigned long c = 0;
        if (nl == 3 && memcmp(nm, "amp", 3) == 0) c = '&';
        else if (nl == 2 && memcmp(nm, "lt", 2) == 0) c = '<';
        else if (nl == 2 && memcmp(nm, "gt", 2) == 0) c = '>';
        else if (nl == 4 && memcmp(nm, "quot", 4) == 0) c = '"';
        else if (nl == 4 && memcmp(nm, "apos", 4) == 0) c = '\'';
        else if (nl >= 2 && nm[0] == '#') {
            int hex = nm[1] == 'x';
            size_t d = hex ? 2 : 1;
            if (d >= nl) return XS_EENTITY;
            for (; d < nl; d++) {
                unsigned v;
                uint8_t ch = nm[d];
                if (ch >= '0' && ch <= '9') v = ch - '0';
                else if (hex && ch >= 'a' && ch <= 'f') v = ch - 'a' + 10u;
                else if (hex && ch >= 'A' && ch <= 'F') v = ch - 'A' + 10u;
                else return XS_EENTITY;
                c = c * (hex ? 16 : 10) + v;
                if (c > 0x10FFFF) return XS_EENTITY;
            }
            if (!xml_char(c)) return XS_EENTITY;
        } else return XS_EENTITY;
        if (c >= 0x10000) {
            put(dst, cap, &j, (u16char)(0xD800 + ((c - 0x10000) >> 10)));
            put(dst, cap, &j, (u16char)(0xDC00 + ((c - 0x10000) & 0x3FF)));
        } else put(dst, cap, &j, (u16char)c);
        i = e + 1;
    }
    *need = j;
    return XS_OK;
}

static void put8(uint8_t *dst, size_t cap, size_t *j, const char *s)
{
    for (; *s; s++) { if (*j < cap) dst[*j] = (uint8_t)*s; (*j)++; }
}

size_t xs_text_encode(const u16char *s, size_t n, uint8_t *dst, size_t cap)
{
    if ((!s && n) || (!dst && cap)) return (size_t)-1;
    size_t i = 0, j = 0;
    while (i < n) {
        size_t k = i;
        while (k < n && s[k] != '&' && s[k] != '<' && s[k] != '>' && s[k] != '\r') k++;
        if (k > i) {
            size_t m = 0;
            int rc = engine_utf16_to8(s + i, k - i, dst && j < cap ? (char *)dst + j : NULL, dst && j < cap ? cap - j : 0,
                                      ENGINE_UTF8_STRICT, &m, NULL);
            if (rc != ENGINE_OK && rc != ENGINE_ESPACE) return (size_t)-1;
            j += m;
            i = k;
            continue;
        }
        put8(dst, cap, &j, s[i] == '&' ? "&amp;" : s[i] == '<' ? "&lt;" : s[i] == '>' ? "&gt;" : "&#xD;");
        i++;
    }
    return j;
}
