/*
 * Oqimli XML skaner (DOM'siz) — hujjat konvertori (W-025, 3-bosqich). Faqat UTF-8; DTD/tashqi entity hech qachon yuklanmaydi.
 * Tokenlar asl baytlar oralig'i bilan: o'zgarmagan qismlar aynan nusxa qilinadi (izoh, PI, atributlar, bo'shliqlar dekodlanmaydi).
 */
#ifndef YANGI_ALIFBO_XMLSCAN_H
#define YANGI_ALIFBO_XMLSCAN_H

#include <stddef.h>
#include <stdint.h>
#include "engine.h"

enum { XT_TEXT = 1, XT_START, XT_END, XT_EMPTY, XT_COMMENT, XT_PI, XT_CDATA, XT_DECL, XT_EOF };
enum { XS_OK = 0, XS_ESYNTAX = -1, XS_EDTD = -2, XS_EENTITY = -3, XS_EENC = -4 /* UTF-16/boshqa kodirovka */,
       XS_EDEPTH = -5, XS_ELIMIT = -6, XS_ECDATA = -7, XS_ENOMEM = -8 };
enum { XS_NS_OTHER = 0, XS_NS_W = 1, XS_NS_S = 2 };   /* nomlar fazosi URI bo'yicha (prefiks emas) */

#define XS_DEPTH_MAX  256u
#define XS_TAG_MAX    (64u << 10)     /* bitta teg (atributlari bilan) */
#define XS_NS_MAX     512u            /* bir vaqtdagi xmlns bog'lanishlari */
#define XS_ATTR_MAX   512u            /* bitta tegdagi atributlar (takror tekshiruvi O(n²) chegarasi) */

typedef struct { int type; size_t off, len;            /* butun token baytlari [off, off+len) */
                 size_t name_off, name_len;             /* prefiks:local (PI — nishon) */
                 int ns; } XmlTok;                      /* XS_NS_W / XS_NS_S / XS_NS_OTHER */
typedef struct XmlScan XmlScan;

int  xs_init(XmlScan **s, const uint8_t *p, size_t n);  /* BOM EF BB BF qabul; FE FF/FF FE → XS_EENC; <?xml encoding≠UTF-8 → XS_EENC */
int  xs_next(XmlScan *s, XmlTok *t);                    /* XS_OK (t->type) yoki xato; oxiri — XT_EOF */
int  xs_depth(const XmlScan *s);                        /* ochiq elementlar soni (START dan keyin — u ham sanaladi) */
int  xs_local_is(const XmlScan *s, const XmlTok *t, const char *local);
/* Atribut aynan qname bo'yicha (masalan "xml:space"); topildi → 1, qiymat oralig'i (qo'shtirnoqsiz) */
int  xs_attr(const XmlScan *s, const XmlTok *t, const char *qname, size_t *voff, size_t *vlen);
/* Atribut nomlar fazosi URI va local nom bo'yicha (prefiksli atributlar; START/EMPTY tokeni xs_next'dan keyin darhol) */
int  xs_attr_ns(const XmlScan *s, const XmlTok *t, int ns, const char *local, size_t *voff, size_t *vlen);
/* Matn: 5 ta oldindan belgilangan entity + &#N; / &#xH; (faqat XML Char) → UTF-16; xom CR/CRLF → LF (XML 2.11).
 * Boshqa entity → XS_EENTITY, noto'g'ri UTF-8 → XS_EENC. *need — kerakli birliklar; dst NULL bo'lsa cap = 0 */
int  xs_text_decode(const uint8_t *p, size_t n, u16char *dst, size_t cap, size_t *need);
/* UTF-16 → UTF-8 + escape: & → &amp;  < → &lt;  > → &gt;  CR → &#xD;. Kerakli bayt; yolg'iz surrogat → (size_t)-1 */
size_t xs_text_encode(const u16char *s, size_t n, uint8_t *dst, size_t cap);
void xs_free(XmlScan *s);

#endif
