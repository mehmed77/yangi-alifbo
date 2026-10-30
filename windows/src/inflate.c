/* RFC 1951 inflate (W-023): kanonik Huffman dekoder, chegaralar har qadamda. Ma'lumotnoma — puff.c (ko'chirilmagan). */
#include "inflate.h"

#define MAXBITS  15
#define MAXLCODES 286    /* dinamik blokda uzunlik/literal kodlari ≤ 286 */
#define MAXDCODES 30     /* masofa kodlari ≤ 30 */
#define FIXLCODES 288

typedef struct {
    const uint8_t *in;
    size_t inlen, incnt;
    uint32_t bitbuf;
    int bitcnt;
    uint8_t *out;
    size_t cap, outcnt;
    int err;             /* INF_EIN — kirish tugadi (keyingi qadamlar to'xtaydi) */
} St;

typedef struct {
    short count[MAXBITS + 1];   /* har uzunlikdagi kodlar soni */
    short *symbol;              /* kanonik tartibdagi belgilar */
    int nsym;                   /* uzunligi > 0 belgilar soni */
} Huff;

/* need ≤ 16 bit; kirish tugasa err = INF_EIN va 0 */
static int bits(St *s, int need)
{
    uint32_t val = s->bitbuf;
    while (s->bitcnt < need) {
        if (s->incnt == s->inlen) { s->err = INF_EIN; return 0; }
        val |= (uint32_t)s->in[s->incnt++] << s->bitcnt;
        s->bitcnt += 8;
    }
    s->bitbuf = val >> need;
    s->bitcnt -= need;
    return (int)(val & ((1u << need) - 1));
}

/* Bitta belgi: bit-bit kanonik qidiruv. Kod qolmasa (to'liq bo'lmagan jadvalning bo'sh qismi) — darhol -2:
 * zlib ham shu nuqtada (1 bit) xato beradi — kirish tugashi bilan farq qilmasin. */
static int decode(St *s, const Huff *h)
{
    int code = 0, first = 0, index = 0;
    for (int len = 1; len <= MAXBITS; len++) {
        code |= bits(s, 1);
        if (s->err) return -1;
        int count = h->count[len];
        if (code - count < first) return h->symbol[index + (code - first)];
        index += count;
        if (index >= h->nsym) return -2;
        first += count;
        first <<= 1;
        code <<= 1;
    }
    return -2;
}

/* Uzunliklardan jadval. Qaytaradi: 0 — to'liq (yoki hammasi 0), > 0 — to'liq emas, < 0 — ortiqcha to'la */
static int construct(Huff *h, const short *length, int n)
{
    short offs[MAXBITS + 1];
    for (int len = 0; len <= MAXBITS; len++) h->count[len] = 0;
    for (int i = 0; i < n; i++) h->count[length[i]]++;
    h->nsym = n - h->count[0];
    if (h->count[0] == n) return 0;
    int left = 1;
    for (int len = 1; len <= MAXBITS; len++) {
        left <<= 1;
        left -= h->count[len];
        if (left < 0) return left;
    }
    offs[1] = 0;
    for (int len = 1; len < MAXBITS; len++) offs[len + 1] = (short)(offs[len] + h->count[len]);
    for (int i = 0; i < n; i++) if (length[i]) h->symbol[offs[length[i]]++] = (short)i;
    return left;
}

static const short LBASE[29] = { 3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115,
                                 131, 163, 195, 227, 258 };
static const short LEXT[29] = { 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0 };
static const short DBASE[30] = { 1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193, 257, 385, 513, 769, 1025, 1537,
                                 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577 };
static const short DEXT[30] = { 0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13 };

/* Siqilgan blok ma'lumoti; tekshiruvlar tartibi zlib inflate() bilan bir xil (chiqish to'la → masofa → uzunlik) */
static int codes(St *s, const Huff *lencode, const Huff *distcode)
{
    int sym;
    do {
        sym = decode(s, lencode);
        if (s->err) return s->err;
        if (sym < 0) return INF_EDATA;
        if (sym < 256) {
            if (s->outcnt == s->cap) return INF_EOUT;
            s->out[s->outcnt++] = (uint8_t)sym;
        } else if (sym > 256) {
            sym -= 257;
            if (sym >= 29) return INF_EDATA;                /* 286, 287 */
            size_t len = (size_t)LBASE[sym] + (size_t)bits(s, LEXT[sym]);
            if (s->err) return s->err;
            int ds = decode(s, distcode);
            if (s->err) return s->err;
            if (ds < 0 || ds >= 30) return INF_EDATA;        /* 30, 31 (qat'iy jadvalda bo'sh) */
            size_t dist = (size_t)DBASE[ds] + (size_t)bits(s, DEXT[ds]);
            if (s->err) return s->err;
            if (s->outcnt == s->cap) return INF_EOUT;
            if (dist > s->outcnt) return INF_EDATA;
            if (len > s->cap - s->outcnt) return INF_EOUT;
            uint8_t *o = s->out + s->outcnt;
            const uint8_t *from = o - dist;
            for (size_t k = 0; k < len; k++) o[k] = from[k];   /* ustma-ust nusxa (dist < len) — bayt-bayt */
            s->outcnt += len;
        }
    } while (sym != 256);
    return INF_OK;
}

static int stored(St *s)
{
    s->bitbuf = 0;                  /* bayt chegarasiga */
    s->bitcnt = 0;
    if (s->inlen - s->incnt < 4) { s->incnt = s->inlen; return INF_EIN; }
    unsigned len = s->in[s->incnt] | (unsigned)s->in[s->incnt + 1] << 8;
    unsigned nlen = s->in[s->incnt + 2] | (unsigned)s->in[s->incnt + 3] << 8;
    s->incnt += 4;
    if (len != (~nlen & 0xFFFFu)) return INF_EDATA;
    if (len > s->cap - s->outcnt) return INF_EOUT;
    if (len > s->inlen - s->incnt) return INF_EIN;
    for (unsigned k = 0; k < len; k++) s->out[s->outcnt + k] = s->in[s->incnt + k];
    s->outcnt += len;
    s->incnt += len;
    return INF_OK;
}

static int fixed(St *s)
{
    short lsym[FIXLCODES], dsym[MAXDCODES], lengths[FIXLCODES];
    Huff lc = { {0}, lsym, 0 }, dc = { {0}, dsym, 0 };
    int i = 0;
    for (; i < 144; i++) lengths[i] = 8;
    for (; i < 256; i++) lengths[i] = 9;
    for (; i < 280; i++) lengths[i] = 7;
    for (; i < FIXLCODES; i++) lengths[i] = 8;
    construct(&lc, lengths, FIXLCODES);
    for (i = 0; i < MAXDCODES; i++) lengths[i] = 5;
    construct(&dc, lengths, MAXDCODES);   /* 30/32 — to'liq emas: 30, 31 kodlari decode'da -2 */
    return codes(s, &lc, &dc);
}

static int dynamic(St *s)
{
    static const short ORDER[19] = { 16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15 };
    short lengths[MAXLCODES + MAXDCODES], lsym[MAXLCODES], dsym[MAXDCODES];
    Huff lc = { {0}, lsym, 0 }, dc = { {0}, dsym, 0 };
    int nlen = bits(s, 5) + 257;
    int ndist = bits(s, 5) + 1;
    int ncode = bits(s, 4) + 4;
    if (s->err) return s->err;
    if (nlen > MAXLCODES || ndist > MAXDCODES) return INF_EDATA;
    int idx;
    for (idx = 0; idx < ncode; idx++) lengths[ORDER[idx]] = (short)bits(s, 3);
    if (s->err) return s->err;
    for (; idx < 19; idx++) lengths[ORDER[idx]] = 0;
    int all0 = 1;
    for (idx = 0; idx < 19; idx++) if (lengths[idx]) all0 = 0;
    if (all0) {
        /* zlib xulqi: bo'sh kod-uzunlik jadvali har uzunlikni 1 bit bilan "0" o'qiydi, keyin EOB yo'q → xato.
         * Natija baribir rad; faqat kirish tugashi bilan farqi zlib'dagidek bo'lsin (differensial test) */
        for (idx = 0; idx < nlen + ndist; idx++) { bits(s, 1); if (s->err) return s->err; }
        return INF_EDATA;
    }
    if (construct(&lc, lengths, 19) != 0) return INF_EDATA;   /* kod-uzunlik kodi to'liq bo'lishi shart */
    idx = 0;
    while (idx < nlen + ndist) {
        int sym = decode(s, &lc);
        if (s->err) return s->err;
        if (sym < 0) return INF_EDATA;
        if (sym < 16) { lengths[idx++] = (short)sym; continue; }
        short len = 0;
        int rep;
        if (sym == 16) rep = 3 + bits(s, 2);
        else if (sym == 17) rep = 3 + bits(s, 3);
        else rep = 11 + bits(s, 7);
        if (s->err) return s->err;
        if (sym == 16) {                                   /* zlib: qo'shimcha bitlar o'qilgandan KEYIN tekshiradi */
            if (idx == 0) return INF_EDATA;
            len = lengths[idx - 1];
        }
        if (idx + rep > nlen + ndist) return INF_EDATA;
        while (rep--) lengths[idx++] = len;
    }
    if (lengths[256] == 0) return INF_EDATA;               /* EOB kodi yo'q */
    int err = construct(&lc, lengths, nlen);
    if (err < 0 || (err > 0 && nlen != lc.count[0] + lc.count[1])) return INF_EDATA;   /* to'liq emas — faqat bitta 1-bitli kod */
    err = construct(&dc, lengths + nlen, ndist);
    if (err < 0 || (err > 0 && ndist != dc.count[0] + dc.count[1])) return INF_EDATA;
    return codes(s, &lc, &dc);
}

int inf_raw(const uint8_t *in, size_t inlen, uint8_t *out, size_t cap, size_t *outlen, size_t *inused)
{
    St s = { in, inlen, 0, 0, 0, out, cap, 0, 0 };
    int last, rc;
    if ((!in && inlen) || (!out && cap)) { rc = INF_EDATA; goto done; }
    do {
        last = bits(&s, 1);
        int type = bits(&s, 2);
        if (s.err) { rc = s.err; goto done; }
        if (type == 0) rc = stored(&s);
        else if (type == 1) rc = fixed(&s);
        else if (type == 2) rc = dynamic(&s);
        else rc = INF_EDATA;
        if (rc == INF_OK && s.err) rc = s.err;
        if (rc != INF_OK) goto done;
    } while (!last);
    rc = INF_OK;
done:
    if (outlen) *outlen = s.outcnt;
    if (inused) *inused = s.incnt;
    return rc;
}

static const uint32_t CRC_TAB[256] = {
    0x00000000u, 0x77073096u, 0xEE0E612Cu, 0x990951BAu, 0x076DC419u, 0x706AF48Fu,
    0xE963A535u, 0x9E6495A3u, 0x0EDB8832u, 0x79DCB8A4u, 0xE0D5E91Eu, 0x97D2D988u,
    0x09B64C2Bu, 0x7EB17CBDu, 0xE7B82D07u, 0x90BF1D91u, 0x1DB71064u, 0x6AB020F2u,
    0xF3B97148u, 0x84BE41DEu, 0x1ADAD47Du, 0x6DDDE4EBu, 0xF4D4B551u, 0x83D385C7u,
    0x136C9856u, 0x646BA8C0u, 0xFD62F97Au, 0x8A65C9ECu, 0x14015C4Fu, 0x63066CD9u,
    0xFA0F3D63u, 0x8D080DF5u, 0x3B6E20C8u, 0x4C69105Eu, 0xD56041E4u, 0xA2677172u,
    0x3C03E4D1u, 0x4B04D447u, 0xD20D85FDu, 0xA50AB56Bu, 0x35B5A8FAu, 0x42B2986Cu,
    0xDBBBC9D6u, 0xACBCF940u, 0x32D86CE3u, 0x45DF5C75u, 0xDCD60DCFu, 0xABD13D59u,
    0x26D930ACu, 0x51DE003Au, 0xC8D75180u, 0xBFD06116u, 0x21B4F4B5u, 0x56B3C423u,
    0xCFBA9599u, 0xB8BDA50Fu, 0x2802B89Eu, 0x5F058808u, 0xC60CD9B2u, 0xB10BE924u,
    0x2F6F7C87u, 0x58684C11u, 0xC1611DABu, 0xB6662D3Du, 0x76DC4190u, 0x01DB7106u,
    0x98D220BCu, 0xEFD5102Au, 0x71B18589u, 0x06B6B51Fu, 0x9FBFE4A5u, 0xE8B8D433u,
    0x7807C9A2u, 0x0F00F934u, 0x9609A88Eu, 0xE10E9818u, 0x7F6A0DBBu, 0x086D3D2Du,
    0x91646C97u, 0xE6635C01u, 0x6B6B51F4u, 0x1C6C6162u, 0x856530D8u, 0xF262004Eu,
    0x6C0695EDu, 0x1B01A57Bu, 0x8208F4C1u, 0xF50FC457u, 0x65B0D9C6u, 0x12B7E950u,
    0x8BBEB8EAu, 0xFCB9887Cu, 0x62DD1DDFu, 0x15DA2D49u, 0x8CD37CF3u, 0xFBD44C65u,
    0x4DB26158u, 0x3AB551CEu, 0xA3BC0074u, 0xD4BB30E2u, 0x4ADFA541u, 0x3DD895D7u,
    0xA4D1C46Du, 0xD3D6F4FBu, 0x4369E96Au, 0x346ED9FCu, 0xAD678846u, 0xDA60B8D0u,
    0x44042D73u, 0x33031DE5u, 0xAA0A4C5Fu, 0xDD0D7CC9u, 0x5005713Cu, 0x270241AAu,
    0xBE0B1010u, 0xC90C2086u, 0x5768B525u, 0x206F85B3u, 0xB966D409u, 0xCE61E49Fu,
    0x5EDEF90Eu, 0x29D9C998u, 0xB0D09822u, 0xC7D7A8B4u, 0x59B33D17u, 0x2EB40D81u,
    0xB7BD5C3Bu, 0xC0BA6CADu, 0xEDB88320u, 0x9ABFB3B6u, 0x03B6E20Cu, 0x74B1D29Au,
    0xEAD54739u, 0x9DD277AFu, 0x04DB2615u, 0x73DC1683u, 0xE3630B12u, 0x94643B84u,
    0x0D6D6A3Eu, 0x7A6A5AA8u, 0xE40ECF0Bu, 0x9309FF9Du, 0x0A00AE27u, 0x7D079EB1u,
    0xF00F9344u, 0x8708A3D2u, 0x1E01F268u, 0x6906C2FEu, 0xF762575Du, 0x806567CBu,
    0x196C3671u, 0x6E6B06E7u, 0xFED41B76u, 0x89D32BE0u, 0x10DA7A5Au, 0x67DD4ACCu,
    0xF9B9DF6Fu, 0x8EBEEFF9u, 0x17B7BE43u, 0x60B08ED5u, 0xD6D6A3E8u, 0xA1D1937Eu,
    0x38D8C2C4u, 0x4FDFF252u, 0xD1BB67F1u, 0xA6BC5767u, 0x3FB506DDu, 0x48B2364Bu,
    0xD80D2BDAu, 0xAF0A1B4Cu, 0x36034AF6u, 0x41047A60u, 0xDF60EFC3u, 0xA867DF55u,
    0x316E8EEFu, 0x4669BE79u, 0xCB61B38Cu, 0xBC66831Au, 0x256FD2A0u, 0x5268E236u,
    0xCC0C7795u, 0xBB0B4703u, 0x220216B9u, 0x5505262Fu, 0xC5BA3BBEu, 0xB2BD0B28u,
    0x2BB45A92u, 0x5CB36A04u, 0xC2D7FFA7u, 0xB5D0CF31u, 0x2CD99E8Bu, 0x5BDEAE1Du,
    0x9B64C2B0u, 0xEC63F226u, 0x756AA39Cu, 0x026D930Au, 0x9C0906A9u, 0xEB0E363Fu,
    0x72076785u, 0x05005713u, 0x95BF4A82u, 0xE2B87A14u, 0x7BB12BAEu, 0x0CB61B38u,
    0x92D28E9Bu, 0xE5D5BE0Du, 0x7CDCEFB7u, 0x0BDBDF21u, 0x86D3D2D4u, 0xF1D4E242u,
    0x68DDB3F8u, 0x1FDA836Eu, 0x81BE16CDu, 0xF6B9265Bu, 0x6FB077E1u, 0x18B74777u,
    0x88085AE6u, 0xFF0F6A70u, 0x66063BCAu, 0x11010B5Cu, 0x8F659EFFu, 0xF862AE69u,
    0x616BFFD3u, 0x166CCF45u, 0xA00AE278u, 0xD70DD2EEu, 0x4E048354u, 0x3903B3C2u,
    0xA7672661u, 0xD06016F7u, 0x4969474Du, 0x3E6E77DBu, 0xAED16A4Au, 0xD9D65ADCu,
    0x40DF0B66u, 0x37D83BF0u, 0xA9BCAE53u, 0xDEBB9EC5u, 0x47B2CF7Fu, 0x30B5FFE9u,
    0xBDBDF21Cu, 0xCABAC28Au, 0x53B39330u, 0x24B4A3A6u, 0xBAD03605u, 0xCDD70693u,
    0x54DE5729u, 0x23D967BFu, 0xB3667A2Eu, 0xC4614AB8u, 0x5D681B02u, 0x2A6F2B94u,
    0xB40BBE37u, 0xC30C8EA1u, 0x5A05DF1Bu, 0x2D02EF8Du,
};

uint32_t zc_crc32(uint32_t crc, const uint8_t *p, size_t n)
{
    crc = ~crc;
    while (n--) crc = CRC_TAB[(crc ^ *p++) & 0xFFu] ^ (crc >> 8);
    return ~crc;
}
