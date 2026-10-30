/*
 * .docx matn xaritasi (W-025). Lemma L1: engine_text16(A·w·B) = engine_text16(A)·w·engine_text16(B), w — JDK isWhitespace
 * (dalil — [[design/bosqich-3]] §4, test M6). Paragraf bo'shliqlar bo'yicha bo'laklarga bo'linadi; bir nechta tugunga yoyilgan
 * bo'lak — tekshirilgan ochko'z bo'lish (engine(r[:k])·engine(r[k:]) == engine(r) — chegara saqlanadi), aks holda guruh
 * natijasi guruhning birinchi tuguniga; joy egallovchi guruhga tushsa — bo'lak o'zgarishsiz (fail-closed).
 */
#include <stdlib.h>
#include <string.h>
#include "ooxml.h"
#include "xmlscan.h"
#include "docconv.h"

#define P_SPACE 8u
#define SPLIT_COST_MAX (1u << 22)        /* bo'lish tekshiruvi narxi (segmentlar × uzunlik) — oshsa butun bo'lak bitta guruh */
#define SPLIT_BUDGET   ((uint64_t)1 << 25) /* bitta qism (yoki ox_redistribute chaqiruvi) uchun jami bo'lish narxi — 20 MiB sun'iy holat ≤ 3 s */

static int is_space(u16char c) { return (engine_uni_props(c) & P_SPACE) != 0; }

/* Xotira: o'sish — yangi blok + nusxa + eskisini tozalash (realloc eski blokni nollamaydi) */
static int grow(void **p, size_t *cap, size_t elem, size_t need)
{
    if (need <= *cap) return 1;
    size_t nc = *cap ? *cap : 16;
    while (nc < need) { if (nc > SIZE_MAX / 2 / elem) return 0; nc *= 2; }
    void *q = malloc(nc * elem);
    if (!q) return 0;
    if (*p) { memcpy(q, *p, *cap * elem); dc_wipe_free(*p, *cap * elem); }
    *p = q; *cap = nc;
    return 1;
}

/* ---------- Paragraf xaritasi ---------- */

typedef struct {
    const OxPiece *in;
    const u16char *P;              /* paragraf matni (bo'laklar birikmasi) */
    const uint32_t *own;           /* har birlik qaysi bo'lakdan */
    u16char *O;                    /* natija */
    size_t on;
    size_t *out_n;
    u16char *e1, *e2, *er;         /* engine vaqtinchalik (har biri 2L + 1) */
    unsigned fl;
    uint64_t *budget;              /* qolgan bo'lish narxi (qism bo'yicha umumiy) */
} Rd;

static void emit(Rd *r, uint32_t piece, const u16char *s, size_t n)
{
    if (r->in[piece].node < 0) return;          /* joy egallovchiga hech qachon yozilmaydi */
    memcpy(r->O + r->on, s, n * sizeof *s);
    r->on += n;
    r->out_n[piece] += n;
}

static size_t eng(const Rd *r, size_t a, size_t b, u16char *dst)
{
    return engine_text16(r->P + a, b - a, dst, ENGINE_TEXT16_MAX(b - a), r->fl);
}

/* Bo'lak [a, b) (bo'shliqsiz). Qaytaradi: 1 — o'zgardi, 0 — o'zgarmadi, 2 — o'tkazildi */
static int chunk(Rd *r, size_t a, size_t b)
{
    size_t nseg = 1;
    for (size_t i = a + 1; i < b; i++) if (r->own[i] != r->own[i - 1]) nseg++;
    size_t m = eng(r, a, b, r->er);
    int changed = m != b - a || memcmp(r->er, r->P + a, m * sizeof(u16char)) != 0;
    if (!changed) {                                      /* o'zgarmagan bo'lak (URL ham) — har segment joyida, formatlar saqlanadi */
        for (size_t i = a; i < b;) {
            size_t j = i;
            while (j < b && r->own[j] == r->own[i]) j++;
            emit(r, r->own[i], r->P + i, j - i);
            i = j;
        }
        return 0;
    }
    if (nseg == 1) {
        if (r->in[r->own[a]].node < 0) {                 /* faqat joy egallovchi — yozib bo'lmaydi */
            if (changed) return 2;
            return 0;
        }
        emit(r, r->own[a], r->er, m);
        return changed;
    }
    /* Ko'p segment: avval guruhlar (tekshirilgan bo'lish), keyin yozish — o'tkazilsa hech narsa yozilmagan bo'lsin */
    size_t gs[64], gn = 0;                               /* guruh boshlari; 64 dan oshsa — bitta guruh */
    int one = nseg > 64 || (uint64_t)nseg * (b - a) > SPLIT_COST_MAX;
    if (!one) {                                          /* umumiy byudjet tugasa — bitta guruh (natija baribir aynan engine) */
        uint64_t cost = (uint64_t)nseg * (b - a) * 2;
        if (cost > *r->budget) one = 1; else *r->budget -= cost;
    }
    if (!one) {
        size_t rs = a, rlen = m;
        u16char *cur = r->er;                            /* engine(r) — joriy qoldiq natijasi */
        gs[gn++] = a;
        for (size_t k = a + 1; k < b; k++) {
            if (r->own[k] == r->own[k - 1]) continue;
            size_t l1 = eng(r, rs, k, r->e1), l2 = eng(r, k, b, r->e2);
            if (l1 + l2 == rlen && memcmp(r->e1, cur, l1 * sizeof(u16char)) == 0
                && memcmp(r->e2, cur + l1, l2 * sizeof(u16char)) == 0) {
                gs[gn++] = k;
                rs = k;
                /* qoldiq natijasi = e2: er ga ko'chiramiz (e1/e2 keyingi qadamda qayta yoziladi) */
                memmove(r->er, r->e2, l2 * sizeof(u16char));
                cur = r->er; rlen = l2;
            }
        }
    } else gs[gn++] = a;
    /* Guruhni tekshirish: bir nechta segmentli guruhda joy egallovchi yoki birinchisi joy egallovchi → o'tkaziladi */
    for (size_t g = 0; g < gn; g++) {
        size_t s = gs[g], e = g + 1 < gn ? gs[g + 1] : b;
        int multi = 0, ph = 0;
        for (size_t i = s; i < e; i++) {
            if (r->in[r->own[i]].node < 0) ph = 1;
            if (i > s && r->own[i] != r->own[i - 1]) multi = 1;
        }
        if (ph && multi) goto skip;
        if (ph) {                                        /* yolg'iz joy egallovchi guruh: o'zgarmasligi shart */
            size_t l = eng(r, s, e, r->e1);
            if (l != e - s || memcmp(r->e1, r->P + s, l * sizeof(u16char)) != 0) goto skip;
        }
    }
    for (size_t g = 0; g < gn; g++) {
        size_t s = gs[g], e = g + 1 < gn ? gs[g + 1] : b;
        size_t l = eng(r, s, e, r->e1);
        emit(r, r->own[s], r->e1, l);
    }
    return changed;
skip:
    for (size_t i = a; i < b;) {                          /* aynan eski: har segment o'z tuguniga */
        size_t j = i;
        while (j < b && r->own[j] == r->own[i]) j++;
        emit(r, r->own[i], r->P + i, j - i);
        i = j;
    }
    return 2;
}

static int redistribute(const OxPiece *in, size_t k, unsigned eflags, u16char **out, size_t *out_n, OxStats *st, uint64_t *budget);

int ox_redistribute(const OxPiece *in, size_t k, unsigned eflags, u16char **out, size_t *out_n, OxStats *st)
{
    uint64_t budget = SPLIT_BUDGET;
    return redistribute(in, k, eflags, out, out_n, st, &budget);
}

static int redistribute(const OxPiece *in, size_t k, unsigned eflags, u16char **out, size_t *out_n, OxStats *st, uint64_t *budget)
{
    if (!out || (!in && k) || (!out_n && k) || (eflags & ~ENGINE_TUTUQ)) return OX_ESTRUCT;
    *out = NULL;
    size_t L = 0;
    for (size_t i = 0; i < k; i++) {
        if (!in[i].s && in[i].n) return OX_ESTRUCT;
        if (in[i].n > ENGINE_TEXT_NMAX / 4 - L) return OX_ENOMEM;
        L += in[i].n;
        out_n[i] = 0;
    }
    if (k > UINT32_MAX) return OX_ENOMEM;
    size_t cap = 2 * L + 1;
    Rd r;
    memset(&r, 0, sizeof r);
    u16char *P = malloc((L ? L : 1) * sizeof *P);
    uint32_t *own = malloc((L ? L : 1) * sizeof *own);
    r.O = malloc(cap * sizeof *r.O);
    r.e1 = malloc(cap * sizeof *r.e1); r.e2 = malloc(cap * sizeof *r.e2); r.er = malloc(cap * sizeof *r.er);
    int rc = OX_OK;
    if (!P || !own || !r.O || !r.e1 || !r.e2 || !r.er) { rc = OX_ENOMEM; goto done; }
    size_t j = 0;
    for (size_t i = 0; i < k; i++)
        for (size_t u = 0; u < in[i].n; u++) { P[j] = in[i].s[u]; own[j] = (uint32_t)i; j++; }
    r.in = in; r.P = P; r.own = own; r.out_n = out_n; r.fl = eflags; r.budget = budget;
    for (size_t i = 0; i < L;) {
        if (is_space(P[i])) { emit(&r, own[i], P + i, 1); i++; continue; }
        size_t e = i;
        while (e < L && !is_space(P[e])) e++;
        int c = chunk(&r, i, e);
        if (st) { if (c == 1) st->words_changed++; else if (c == 2) st->chunks_skipped++; }
        i = e;
    }
done:
    if (P) dc_wipe_free(P, (L ? L : 1) * sizeof *P);
    if (own) dc_wipe_free(own, (L ? L : 1) * sizeof *own);
    if (r.e1) dc_wipe_free(r.e1, cap * sizeof *r.e1);
    if (r.e2) dc_wipe_free(r.e2, cap * sizeof *r.e2);
    if (r.er) dc_wipe_free(r.er, cap * sizeof *r.er);
    if (rc != OX_OK) {
        if (r.O) dc_wipe_free(r.O, cap * sizeof *r.O);
        for (size_t i = 0; i < k; i++) out_n[i] = 0;
        return rc;
    }
    *out = r.O;
    return OX_OK;
}

/* ---------- XML qism ---------- */

/* sp_off/sp_len — mavjud xml:space qiymati ("preserve" emas, has_sp) — kerak bo'lsa qiymat almashtiriladi, ikkinchi atribut qo'shilmaydi */
typedef struct { size_t stag_off, stag_len, c_off, c_len, u_off, u_len, sp_off, sp_len; int preserve, has_text, has_sp; } Node;
typedef struct { int para; int node; u16char ph; size_t next; } Pc;     /* node -1 — joy egallovchi (ph) */
typedef struct { size_t head, tail, count; } Para;
typedef struct { int para; int runs; uint32_t fign; } POpen;   /* fign — maydon kodi deb o'tkazilgan w:t (shu paragrafda) */

enum { K_NONE = 0, K_P, K_R, K_T, K_TIGN, K_DEL };

#define NIL ((size_t)-1)

static const struct { const char *name; u16char ph; } PH[] = {
    { "tab", '\t' }, { "ptab", '\t' }, { "br", '\n' }, { "cr", '\n' }, { "noBreakHyphen", 0x2011 }, { "softHyphen", 0x00AD },
    { "sym", 0xFFFC }, { "drawing", 0xFFFC }, { "pict", 0xFFFC }, { "object", 0xFFFC }, { "footnoteReference", 0xFFFC },
    { "endnoteReference", 0xFFFC }, { "commentReference", 0xFFFC }, { "footnoteRef", 0xFFFC }, { "endnoteRef", 0xFFFC },
    { "separator", 0xFFFC }, { "continuationSeparator", 0xFFFC },
};

typedef struct { size_t off, len, rep_len; int node; } Ed;   /* node -1 — xml:space qo'shish, -2 — xml:space qiymati → preserve */

typedef struct {
    Node *nd; size_t nn, ncap;
    Pc *pc; size_t np, pcap;
    Para *pa; size_t npa, pacap;
    u16char *U; size_t un, ucap;
    Ed *ed; size_t ne, ecap;
    uint32_t field_skipped;
} Work;

static void work_free(Work *w)
{
    if (w->nd) dc_wipe_free(w->nd, w->ncap * sizeof *w->nd);
    if (w->pc) dc_wipe_free(w->pc, w->pcap * sizeof *w->pc);
    if (w->pa) dc_wipe_free(w->pa, w->pacap * sizeof *w->pa);
    if (w->U) dc_wipe_free(w->U, w->ucap * sizeof *w->U);
    if (w->ed) dc_wipe_free(w->ed, w->ecap * sizeof *w->ed);
    memset(w, 0, sizeof *w);
}

static int add_piece(Work *w, int para, int node, u16char ph)
{
    if (!grow((void **)&w->pc, &w->pcap, sizeof *w->pc, w->np + 1)) return 0;
    Pc *p = &w->pc[w->np];
    p->para = para; p->node = node; p->ph = ph; p->next = NIL;
    Para *a = &w->pa[para];
    if (a->head == NIL) a->head = w->np; else w->pc[a->tail].next = w->np;
    a->tail = w->np;
    a->count++;
    w->np++;
    return 1;
}

static int add_edit(Work *w, size_t off, size_t len, size_t rep_len, int node)
{
    if (!grow((void **)&w->ed, &w->ecap, sizeof *w->ed, w->ne + 1)) return 0;
    Ed *e = &w->ed[w->ne++];
    e->off = off; e->len = len; e->rep_len = rep_len; e->node = node;
    return 1;
}

static int cmp_edit(const void *a, const void *b)
{
    const Ed *x = a, *y = b;
    if (x->off != y->off) return x->off < y->off ? -1 : 1;
    return x->len < y->len ? -1 : x->len > y->len;     /* bir joyda: qo'shish (len 0) avval */
}

static int xml_ws(u16char c) { return c == ' ' || c == '\t' || c == '\n' || c == '\r'; }

static const char PRESERVE[] = " xml:space=\"preserve\"";
static const char PRESERVE_V[] = "preserve";

/* Natijani yozishdan oldin o'z-o'zini tekshirish: butun qism skanerdan o'tadi (takroriy atribut, buzuq teg — rad) */
static int verify_xml(const uint8_t *x, size_t n)
{
    XmlScan *s;
    if (xs_init(&s, x, n)) return 0;
    XmlTok t;
    int rc;
    while ((rc = xs_next(s, &t)) == XS_OK && t.type != XT_EOF) {}
    xs_free(s);
    return rc == XS_OK;
}

/* 1-o'tish: tugunlar va paragraflar */
static int scan_docx(Work *w, const uint8_t *xml, size_t n)
{
    XmlScan *s;
    int rc = xs_init(&s, xml, n);
    if (rc) return rc;
    unsigned char kind[XS_DEPTH_MAX + 1];
    POpen pst[XS_DEPTH_MAX];
    unsigned char fld[XS_DEPTH_MAX];               /* maydonlar stegi: 0 — kod (begin..separate), 1 — natija */
    int fpara[XS_DEPTH_MAX];                       /* maydon boshlangan paragraf (-1 — paragrafdan tashqarida) */
    size_t npst = 0, nfld = 0, fcode = 0, ndel = 0;
    int root = 1, cur = -1;                        /* cur — ochiq w:t tuguni (K_T) */
    XmlTok t;
    for (;;) {
        rc = xs_next(s, &t);
        if (rc) break;
        if (t.type == XT_EOF) break;
        int d = xs_depth(s);
        if (cur >= 0) {                            /* o'giriladigan w:t ichida: faqat bitta matn tokeni */
            if (t.type == XT_TEXT) {
                Node *nd = &w->nd[cur];
                if (nd->has_text) { rc = OX_ESTRUCT; break; }
                size_t need = 0;
                rc = xs_text_decode(xml + t.off, t.len, NULL, 0, &need);
                if (rc) break;
                if (!grow((void **)&w->U, &w->ucap, sizeof *w->U, w->un + need + 1)) { rc = OX_ENOMEM; break; }
                rc = xs_text_decode(xml + t.off, t.len, w->U + w->un, w->ucap - w->un, &need);
                if (rc) break;
                nd->u_off = w->un; nd->u_len = need; nd->has_text = 1;
                w->un += need;
                continue;
            }
            if (t.type == XT_CDATA) { rc = XS_ECDATA; break; }
            if (t.type != XT_END) { rc = OX_ESTRUCT; break; }
            Node *nd = &w->nd[cur];
            nd->c_off = nd->stag_off + nd->stag_len;
            nd->c_len = t.off - nd->c_off;
            if (nd->has_text && nd->u_len && !add_piece(w, (int)pst[npst - 1].para, cur, 0)) { rc = OX_ENOMEM; break; }
            cur = -1;
            continue;
        }
        if (t.type == XT_START || t.type == XT_EMPTY) {
            if (root) {
                root = 0;
                if (t.ns != XS_NS_W) { rc = OX_ESTRICT; break; }
            }
            int w_ns = t.ns == XS_NS_W, k = K_NONE;
            if (w_ns) {
                if (xs_local_is(s, &t, "fldChar")) {
                    size_t vo, vl;
                    if (xs_attr_ns(s, &t, XS_NS_W, "fldCharType", &vo, &vl)) {
                        if (vl == 5 && memcmp(xml + vo, "begin", 5) == 0) {
                            if (nfld >= XS_DEPTH_MAX) { rc = OX_ESTRUCT; break; }
                            fpara[nfld] = npst ? pst[npst - 1].para : -1;
                            fld[nfld++] = 0; fcode++;
                        } else if (vl == 8 && memcmp(xml + vo, "separate", 8) == 0) {
                            if (nfld && fld[nfld - 1] == 0) { fld[nfld - 1] = 1; fcode--; }
                        } else if (vl == 3 && memcmp(xml + vo, "end", 3) == 0) {
                            if (nfld) { if (fld[nfld - 1] == 0) fcode--; nfld--; }
                        }
                    }
                }
                if (npst && pst[npst - 1].runs > 0)
                    for (size_t i = 0; i < sizeof PH / sizeof PH[0]; i++)
                        if (xs_local_is(s, &t, PH[i].name)) {
                            if (!add_piece(w, pst[npst - 1].para, -1, PH[i].ph)) rc = OX_ENOMEM;
                            break;
                        }
                if (rc) break;
            }
            if (t.type == XT_EMPTY) continue;
            if (w_ns) {
                if (xs_local_is(s, &t, "p")) {
                    if (!grow((void **)&w->pa, &w->pacap, sizeof *w->pa, w->npa + 1)) { rc = OX_ENOMEM; break; }
                    w->pa[w->npa].head = w->pa[w->npa].tail = NIL; w->pa[w->npa].count = 0;
                    pst[npst].para = (int)w->npa++; pst[npst].runs = 0; pst[npst].fign = 0; npst++;
                    k = K_P;
                } else if (xs_local_is(s, &t, "r")) {
                    if (npst) pst[npst - 1].runs++;
                    k = K_R;
                } else if (xs_local_is(s, &t, "del") || xs_local_is(s, &t, "moveFrom")) {
                    ndel++; k = K_DEL;
                } else if (xs_local_is(s, &t, "t")) {
                    if (ndel || fcode || !npst) {
                        k = K_TIGN;
                        if (!ndel && fcode && npst) pst[npst - 1].fign++;
                    }
                    else {
                        if (!grow((void **)&w->nd, &w->ncap, sizeof *w->nd, w->nn + 1)) { rc = OX_ENOMEM; break; }
                        Node *nd = &w->nd[w->nn];
                        memset(nd, 0, sizeof *nd);
                        nd->stag_off = t.off; nd->stag_len = t.len;
                        size_t vo, vl;
                        if (xs_attr(s, &t, "xml:space", &vo, &vl)) {
                            nd->preserve = vl == 8 && memcmp(xml + vo, "preserve", 8) == 0;
                            if (!nd->preserve) { nd->has_sp = 1; nd->sp_off = vo; nd->sp_len = vl; }
                        }
                        cur = (int)w->nn++;
                        k = K_T;
                    }
                }
            }
            kind[d] = (unsigned char)k;
            continue;
        }
        if (t.type == XT_END) {
            int k = kind[xs_depth(s) + 1];
            if (k == K_P && npst) {
                /* Shu paragrafda boshlangan, kod holatida qolgan (separate/end yo'q) maydonlar yopiladi — keyingi matn
                 * jim o'tkazib yuborilmasin; ularning kodi deb o'tkazilgan w:t hisobotda sanaladi */
                int pid = pst[npst - 1].para, unclosed = 0;
                while (nfld && fld[nfld - 1] == 0 && fpara[nfld - 1] == pid) { nfld--; fcode--; unclosed = 1; }
                if (unclosed) w->field_skipped += pst[npst - 1].fign;
                npst--;
            }
            else if (k == K_R && npst && pst[npst - 1].runs > 0) pst[npst - 1].runs--;
            else if (k == K_DEL && ndel) ndel--;
        }
    }
    xs_free(s);
    return rc;
}


/* 2-o'tish: har paragraf ox_redistribute → o'zgargan tugunlar uchun tahrirlar; 3-o'tish: natija (tahrirdan tashqari baytlar aynan) */
int ox_convert_part(int kind, const uint8_t *xml, size_t n, unsigned eflags,
                    uint8_t **out, size_t *outlen, OxEdit **edits, size_t *nedits, OxStats *st)
{
    if (!out || !outlen || (!xml && n) || (eflags & ~ENGINE_TUTUQ)) return OX_ESTRUCT;
    *out = NULL; *outlen = 0;
    if (edits) *edits = NULL;
    if (nedits) *nedits = 0;
    if (kind != OX_DOCX_STORY) return OX_EKIND;                 /* .xlsx — 3b (W-029) */
    Work w;
    memset(&w, 0, sizeof w);
    int rc = scan_docx(&w, xml, n);
    OxPiece *pp = NULL;
    size_t *pn = NULL, ppcap = 0, pncap = 0;
    uint64_t budget = SPLIT_BUDGET;
    if (rc == OX_OK && st) { st->paragraphs += (uint32_t)w.npa; st->field_skipped += w.field_skipped; }
    for (size_t a = 0; rc == OX_OK && a < w.npa; a++) {
        Para *P = &w.pa[a];
        if (!P->count) continue;
        if (!grow((void **)&pp, &ppcap, sizeof *pp, P->count) || !grow((void **)&pn, &pncap, sizeof *pn, P->count)) { rc = OX_ENOMEM; break; }
        size_t k = 0, L = 0;
        for (size_t i = P->head; i != NIL; i = w.pc[i].next, k++) {
            Pc *c = &w.pc[i];
            if (c->node < 0) { pp[k].s = &c->ph; pp[k].n = 1; pp[k].node = -1; }
            else { pp[k].s = w.U + w.nd[c->node].u_off; pp[k].n = w.nd[c->node].u_len; pp[k].node = c->node; }
            L += pp[k].n;
        }
        u16char *nt = NULL;
        rc = redistribute(pp, k, eflags, &nt, pn, st, &budget);
        if (rc) break;
        size_t ntcap = 2 * L + 1, off = 0;
        for (size_t i = 0; i < k && rc == OX_OK; off += pn[i], i++) {
            if (pp[i].node < 0) continue;
            Node *nd = &w.nd[pp[i].node];
            const u16char *t = nt + off;
            size_t tl = pn[i];
            if (tl == nd->u_len && memcmp(t, w.U + nd->u_off, tl * sizeof *t) == 0) continue;   /* asl baytlar aynan qoladi */
            size_t eb = xs_text_encode(t, tl, NULL, 0);
            if (eb == (size_t)-1) { rc = XS_EENC; break; }
            if (st) st->nodes_changed++;
            if (tl && (xml_ws(t[0]) || xml_ws(t[tl - 1])) && !nd->preserve) {
                int ok = nd->has_sp ? add_edit(&w, nd->sp_off, nd->sp_len, sizeof PRESERVE_V - 1, -2)     /* mavjud qiymat → preserve */
                                    : add_edit(&w, nd->stag_off + nd->stag_len - 1, 0, sizeof PRESERVE - 1, -1);
                if (!ok) { rc = OX_ENOMEM; break; }
                nd->preserve = 1;
            }
            /* yangi matn U oxiriga; tugun endi unga ishora qiladi (pp shu paragrafda keyin ishlatilmaydi) */
            if (!grow((void **)&w.U, &w.ucap, sizeof *w.U, w.un + tl + 1)) { rc = OX_ENOMEM; break; }
            for (size_t q = 0; q < k; q++)                  /* grow ko'chirgan bo'lsa — pp ko'rsatkichlari eskirgan */
                if (pp[q].node >= 0) pp[q].s = w.U + w.nd[pp[q].node].u_off;
            memcpy(w.U + w.un, t, tl * sizeof *t);
            nd->u_off = w.un; nd->u_len = tl;
            w.un += tl;
            if (!add_edit(&w, nd->c_off, nd->c_len, eb, pp[i].node)) { rc = OX_ENOMEM; break; }
        }
        dc_wipe_free(nt, ntcap * sizeof *nt);
    }
    if (rc == OX_OK && w.ne) {
        qsort(w.ed, w.ne, sizeof *w.ed, cmp_edit);         /* ichma-ich paragraflar tartibni aralashtiradi */
        size_t total = n;
        for (size_t i = 0; i < w.ne; i++) total += w.ed[i].rep_len - w.ed[i].len;
        uint8_t *o = malloc(total ? total : 1);
        OxEdit *oe = malloc(w.ne * sizeof *oe);
        if (!o || !oe) rc = OX_ENOMEM;
        size_t r = 0, wp = 0;
        for (size_t i = 0; i < w.ne && rc == OX_OK; i++) {
            const Ed *e = &w.ed[i];
            if (e->off < r) { rc = OX_ESTRUCT; break; }      /* ustma-ust tahrir — bo'lmasligi kerak */
            memcpy(o + wp, xml + r, e->off - r);
            wp += e->off - r;
            oe[i].off = e->off; oe[i].len = e->len; oe[i].rep_off = wp; oe[i].rep_len = e->rep_len;
            if (e->node == -1) memcpy(o + wp, PRESERVE, e->rep_len);
            else if (e->node == -2) memcpy(o + wp, PRESERVE_V, e->rep_len);
            else if (xs_text_encode(w.U + w.nd[e->node].u_off, w.nd[e->node].u_len, o + wp, e->rep_len) != e->rep_len) {
                rc = XS_EENC; break;
            }
            wp += e->rep_len;
            r = e->off + e->len;
        }
        if (rc == OX_OK) {
            memcpy(o + wp, xml + r, n - r);
            wp += n - r;
            if (!verify_xml(o, wp)) rc = OX_ESTRUCT;                 /* yozishdan oldin: natija yaxshi shakllangan */
        }
        if (rc == OX_OK) {
            *out = o; *outlen = wp;
            if (edits && nedits) { *edits = oe; *nedits = w.ne; oe = NULL; }
        } else if (o) dc_wipe_free(o, total ? total : 1);
        if (oe) dc_wipe_free(oe, w.ne * sizeof *oe);
    }
    if (pp) dc_wipe_free(pp, ppcap * sizeof *pp);
    if (pn) dc_wipe_free(pn, pncap * sizeof *pn);
    work_free(&w);
    return rc;
}
