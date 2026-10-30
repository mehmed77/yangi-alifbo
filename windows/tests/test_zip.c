/*
 * M3: src/zipio.c — Z1–Z12 va zc_write. Arxivlar test ichida baytma-bayt yasaladi (stored + qo'lda fixed blok, zlib'siz).
 *   ./build/test_zip
 */
#include "doc_testlib.h"
#include "../src/zipio.h"
#include "../src/inflate.h"
#include "../src/docconv.h"

static const uint8_t TXT1[] = "<w:document>Toshkent shahri</w:document>";
static const uint8_t TXT2[] = "ikkinchi qism, ikkinchi qism, ikkinchi qism";

static int open_rc(const uint8_t *z, size_t n)
{
    ZcArchive a;
    int rc = zc_open(z, n, &a);
    if (rc == ZC_OK) zc_close(&a);
    return rc;
}

static uint8_t *two(size_t *n, int m1, int m2)
{
    Ze e[2] = { { "word/document.xml", 0, TXT1, sizeof TXT1 - 1, m1, 0, 0, 0, 0, 0, 0, 0 },
                { "docProps/app.xml", 0, TXT2, sizeof TXT2 - 1, m2, 0, 0, 0, 0, 0, 0, 0 } };
    return zip_build(e, 2, NULL, 0, n);
}

static void one_rc(Ze *e, int want, const char *what)
{
    size_t n;
    uint8_t *z = zip_build(e, 1, NULL, 0, &n);
    int rc = open_rc(z, n);
    if (rc != want) printf("  %s: rc %d (kutilgan %d)\n", what, rc, want);
    check(rc == want, what);
    free(z);
}

static int extract_rc(const uint8_t *z, size_t n, size_t i)
{
    ZcArchive a;
    int rc = zc_open(z, n, &a);
    if (rc) return 100 + rc;
    uint8_t *o; size_t on;
    rc = zc_extract(&a, i, &o, &on);
    if (rc == ZC_OK) dc_wipe_free(o, on ? on : 1);
    zc_close(&a);
    return rc;
}

int main(void)
{
    size_t n;
    uint8_t *z;
    /* asosiy */
    z = two(&n, 0, 8);
    {
        ZcArchive a; int rc = zc_open(z, n, &a);
        check(rc == ZC_OK && a.n == 2, "yaroqli: stored + fixed deflate → OK, 2 yozuv");
        uint8_t *o; size_t on;
        check(rc == ZC_OK && zc_extract(&a, 0, &o, &on) == ZC_OK && on == sizeof TXT1 - 1 && memcmp(o, TXT1, on) == 0, "stored yechiladi");
        if (rc == ZC_OK && o) dc_wipe_free(o, on);
        check(rc == ZC_OK && zc_extract(&a, 1, &o, &on) == ZC_OK && on == sizeof TXT2 - 1 && memcmp(o, TXT2, on) == 0, "deflate yechiladi");
        if (rc == ZC_OK && o) dc_wipe_free(o, on);
        check(zc_find(&a, "WORD/Document.XML", 17) == 0 && zc_find(&a, "docprops/APP.xml", 16) == 1, "zc_find registrga befarq");
        check(zc_find(&a, "word/document.xm", 16) == -1 && zc_find(&a, "nope", 4) == -1, "zc_find: yo'q → -1");
        /* zc_write: 0-yozuvni almashtirish */
        ZcReplace rep[2] = { { (const uint8_t *)"YANGI", 5 }, { NULL, 0 } };
        uint8_t *w; size_t wn;
        int wr = zc_write(&a, rep, &w, &wn);
        check(wr == ZC_OK, "zc_write OK");
        if (wr == ZC_OK) {
            ZcArchive b; int rb = zc_open(w, wn, &b);
            check(rb == ZC_OK && b.n == 2 && b.e[0].method == 0 && b.e[0].usize == 5 && memcmp(w + b.e[0].data_off, "YANGI", 5) == 0,
                  "zc_write: o'zgargan yozuv stored, yangi ma'lumot");
            check(rb == ZC_OK && b.e[1].method == 8 && b.e[1].crc == a.e[1].crc && b.e[1].csize == a.e[1].csize
                  && memcmp(w + b.e[1].data_off, z + a.e[1].data_off, (size_t)a.e[1].csize) == 0,
                  "zc_write: o'zgarmagan yozuv siqilgan baytlari, usul, CRC aynan");
            check(rb == ZC_OK && b.e[0].mtime == a.e[0].mtime && b.e[0].mdate == a.e[0].mdate && b.e[1].ext_attr == a.e[1].ext_attr
                  && b.e[1].made_by == a.e[1].made_by, "zc_write: DOS vaqti, ext_attr, made_by ko'chirildi");
            check(rb == ZC_OK && b.e[0].name_len == 17 && memcmp(b.e[0].name, "word/document.xml", 17) == 0, "zc_write: nomlar va tartib aynan");
            if (rb == ZC_OK) zc_close(&b);
            dc_wipe_free(w, wn);
        }
        if (rc == ZC_OK) zc_close(&a);
    }
    /* har bayt o'rnida kesish — xato kodi, yiqilish yo'q */
    {
        int bad = 0;
        for (size_t k = 0; k < n; k++) if (open_rc(z, k) == ZC_OK) bad++;
        check(bad == 0, "kesish: har prefiks rad (yiqilish yo'q)");
        int crash = 0;
        for (size_t k = 0; k < n; k++) {   /* har bayt aylantirilsa — faqat kod (ASan bilan fuzz_doc'da ham) */
            uint8_t sv = z[k]; z[k] ^= 0xFF;
            ZcArchive a; int rc = zc_open(z, n, &a);
            if (rc == ZC_OK) {
                for (size_t i = 0; i < a.n; i++) { uint8_t *o; size_t on; if (zc_extract(&a, i, &o, &on) == ZC_OK) dc_wipe_free(o, on ? on : 1); }
                zc_close(&a);
            } else if (rc > 0) crash++;
            z[k] = sv;
        }
        check(crash == 0, "har bayt inversiyasi: faqat ma'lum kodlar");
    }
    free(z);
    /* Z1, Z2 */
    { uint8_t ole[600] = { 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1 }; check(open_rc(ole, sizeof ole) == ZC_ECFB, "Z1: OLE imzosi → ECFB"); }
    { uint8_t s[21] = { 'P', 'K', 5, 6 }; check(open_rc(s, sizeof s) == ZC_ENOTZIP, "Z2: < 22 bayt → ENOTZIP"); }
    { uint8_t s[200]; memset(s, 'x', sizeof s); check(open_rc(s, sizeof s) == ZC_ENOTZIP, "Z2: EOCD yo'q → ENOTZIP"); }
    z = two(&n, 0, 0);
    { uint8_t *t = malloc(n + 3); memcpy(t, z, n); memcpy(t + n, "abc", 3); check(open_rc(t, n + 3) == ZC_ECORRUPT, "Z2: EOCD dan keyin ortiqcha bayt → ECORRUPT"); free(t); }
    free(z);
    {
        Ze e[1] = { { "a.xml", 0, TXT1, 5, 0, 0, 0, 0, 0, 0, 0, 0 } };
        uint8_t *cm = malloc(65535); memset(cm, 'c', 65535);
        z = zip_build(e, 1, cm, 65535, &n);
        check(open_rc(z, n) == ZC_OK, "Z2: 65 535 baytli izoh → OK");
        free(z);
        memcpy(cm + 100, "PK\x05\x06", 4);
        z = zip_build(e, 1, cm, 65535, &n);
        check(open_rc(z, n) == ZC_ECORRUPT, "Z2: izoh ichida EOCD imzosi (oxirgisi fayl oxiriga yetmaydi) → ECORRUPT");
        free(z); free(cm);
    }
    /* Z3 */
    z = two(&n, 0, 0);
    { size_t q = eocd_of(z, n); put16(z + q + 4, 1); check(open_rc(z, n) == ZC_EMULTIDISK, "Z3: disk raqami ≠ 0 → EMULTIDISK"); put16(z + q + 4, 0);
      put16(z + q + 8, 1); check(open_rc(z, n) == ZC_EMULTIDISK, "Z3: bu disk/jami yozuvlar teng emas → EMULTIDISK"); put16(z + q + 8, 2); }
    /* Z5: katalog chegarasi, oldiga qo'shilgan baytlar */
    { size_t q = eocd_of(z, n); uint32_t co = get32(z + q + 16); put32(z + q + 16, (uint32_t)n);
      check(open_rc(z, n) == ZC_ECORRUPT, "Z5: katalog ofseti fayldan tashqarida → ECORRUPT"); put32(z + q + 16, co); }
    {
        uint8_t *t = malloc(n + 7); memcpy(t, "PREFIX!", 7); memcpy(t + 7, z, n);
        size_t q = eocd_of(t, n + 7); put32(t + q + 16, get32(t + q + 16) + 7);
        size_t c = get32(t + q + 16);
        for (int i = 0; i < 2; i++) { size_t nl = t[c + 28] | t[c + 29] << 8; put32(t + c + 42, get32(t + c + 42) + 7); c += 46 + nl; }
        check(open_rc(t, n + 7) == ZC_ECORRUPT, "Z5: arxiv oldiga qo'shilgan baytlar → ECORRUPT");
        free(t);
    }
    free(z);
    {   /* 10 001 yozuv */
        int N = 10001;
        Ze *e = calloc((size_t)N, sizeof *e);
        char (*nm)[16] = malloc((size_t)N * 16);
        for (int i = 0; i < N; i++) { sprintf(nm[i], "f%05d", i); e[i].name = nm[i]; e[i].data = TXT1; e[i].len = 1; }
        z = zip_build(e, N, NULL, 0, &n);
        check(open_rc(z, n) == ZC_ETOOBIG, "Z5: 10 001 yozuv → ETOOBIG");
        free(z);
        z = zip_build(e, 10000, NULL, 0, &n);
        check(open_rc(z, n) == ZC_OK, "Z5: 10 000 yozuv → OK");
        free(z); free(e); free(nm);
    }
    /* Z4: ZIP64 */
    { Ze e = { "a.xml", 0, TXT1, 10, 8, 0, 1, 0, 0, 0, 0, 0 }; size_t zn; uint8_t *zz = zip_build(&e, 1, NULL, 0, &zn);
      ZcArchive a; int rc = zc_open(zz, zn, &a);
      check(rc == ZC_OK && a.e[0].usize == 10, "Z4: kichik faylda ZIP64 extra → OK, o'lcham extra'dan");
      if (rc == ZC_OK) {
          ZcReplace rp = { NULL, 0 }; uint8_t *w; size_t wn;
          int wr = zc_write(&a, &rp, &w, &wn);
          ZcArchive b; int rb = wr == ZC_OK ? zc_open(w, wn, &b) : -99;
          check(rb == ZC_OK && get32(w + cd_of(w, wn) + 20) == a.e[0].csize && (w[cd_of(w, wn) + 30] | w[cd_of(w, wn) + 31]) == 0,
                "Z4: zc_write ZIP64 yozmaydi (o'lchamlar 32-bit, extra 0)");
          if (rb == ZC_OK) zc_close(&b);
          if (wr == ZC_OK) dc_wipe_free(w, wn);
          zc_close(&a);
      }
      /* extra'siz 0xFFFFFFFF → ECORRUPT */
      size_t c = cd_of(zz, zn); put16(zz + c + 30, 0); put32(zz + eocd_of(zz, zn) + 12, get32(zz + eocd_of(zz, zn) + 12) - 20);
      check(open_rc(zz, zn) != ZC_OK, "Z4: soxta 0xFFFFFFFF (ZIP64 extra yo'q) → rad");
      free(zz); }
    {   /* ZIP64 EOCD + locator */
        Ze e[1] = { { "a.xml", 0, TXT1, 10, 0, 0, 0, 0, 0, 0, 0, 0 } };
        uint8_t *b0 = zip_build(e, 1, NULL, 0, &n);
        size_t q = eocd_of(b0, n);
        uint32_t cds = get32(b0 + q + 12), cdo = get32(b0 + q + 16);
        Buf b = { 0, 0, 0 };
        bf_put(&b, b0, q);
        size_t z64 = b.n;
        bf_32(&b, 0x06064b50u); bf_64(&b, 44); bf_16(&b, 45); bf_16(&b, 45); bf_32(&b, 0); bf_32(&b, 0); bf_64(&b, 1); bf_64(&b, 1);
        bf_64(&b, cds); bf_64(&b, cdo);
        bf_32(&b, 0x07064b50u); bf_32(&b, 0); bf_64(&b, z64); bf_32(&b, 1);
        bf_32(&b, 0x06054b50u); bf_16(&b, 0); bf_16(&b, 0); bf_16(&b, 0xFFFF); bf_16(&b, 0xFFFF); bf_32(&b, 0xFFFFFFFFu); bf_32(&b, 0xFFFFFFFFu); bf_16(&b, 0);
        ZcArchive a; int rc = zc_open(b.b, b.n, &a);
        check(rc == ZC_OK && a.n == 1, "Z4: ZIP64 EOCD + locator → OK");
        if (rc == ZC_OK) zc_close(&a);
        put32(b.b + z64 + 48, 0x7FFFFFF0u);
        check(open_rc(b.b, b.n) == ZC_ECORRUPT, "Z4: ZIP64 katalog ofseti fayldan tashqarida → ECORRUPT");
        put32(b.b + z64 + 48, cdo);
        put32(b.b + z64 + 56, 0x12345678u);
        check(open_rc(b.b, b.n) == ZC_ECORRUPT, "Z4: ZIP64 locator imzosi noto'g'ri → ECORRUPT");
        put32(b.b + z64 + 56, 0x07064b50u);
        put32(b.b + z64 + 72, 2);
        check(open_rc(b.b, b.n) == ZC_EMULTIDISK, "Z4: ZIP64 locator jami disk 2 → EMULTIDISK");
        free(b.b); free(b0);
    }
    /* Z6, Z7 */
    { Ze e = { "a.xml", 0, TXT1, 10, 0, 1, 0, 0, 0, 0, 0, 0 }; one_rc(&e, ZC_EENCRYPTED, "Z6: bit 0 (shifrlangan) → EENCRYPTED"); }
    { Ze e = { "a.xml", 0, TXT1, 10, 0, 0x40, 0, 0, 0, 0, 0, 0 }; one_rc(&e, ZC_EENCRYPTED, "Z6: bit 6 (kuchli shifrlash) → EENCRYPTED"); }
    { Ze e = { "a.xml", 0, TXT1, 10, 12, 0, 0, TXT1, 10, 0, 0, 0 }; one_rc(&e, ZC_EMETHOD, "Z7: usul 12 (bzip2) → EMETHOD"); }
    { Ze e = { "a.xml", 0, TXT1, 10, 99, 1, 0, TXT1, 10, 0, 0, 0 }; one_rc(&e, ZC_EENCRYPTED, "Z6/Z7: usul 99 + bit 0 (AES) → EENCRYPTED"); }
    /* Z8 */
    { Ze e[2] = { { "word/a.xml", 0, TXT1, 5, 0, 0, 0, 0, 0, 0, 0, 0 }, { "WORD/A.XML", 0, TXT1, 5, 0, 0, 0, 0, 0, 0, 0, 0 } };
      z = zip_build(e, 2, NULL, 0, &n); check(open_rc(z, n) == ZC_EDUP, "Z8: registr bo'yicha takror nom → EDUP"); free(z);
      e[1].name = "word/a.xml"; z = zip_build(e, 2, NULL, 0, &n); check(open_rc(z, n) == ZC_EDUP, "Z8: aynan takror nom → EDUP"); free(z); }
    { Ze e = { "", 0, TXT1, 5, 0, 0, 0, 0, 0, 0, 0, 0 }; e.name = "x"; e.name_len = 0; size_t zn; uint8_t *zz = zip_build(&e, 1, NULL, 0, &zn);
      size_t c = cd_of(zz, zn); put16(zz + c + 28, 0);
      check(open_rc(zz, zn) == ZC_ECORRUPT, "Z8: bo'sh nom → ECORRUPT"); free(zz); }
    { Ze e = { "a\0b", 3, TXT1, 5, 0, 0, 0, 0, 0, 0, 0, 0 }; one_rc(&e, ZC_ECORRUPT, "Z8: nomda NUL → ECORRUPT"); }
    { char *nm = malloc(1025); memset(nm, 'n', 1025); Ze e = { nm, 1025, TXT1, 5, 0, 0, 0, 0, 0, 0, 0, 0 };
      one_rc(&e, ZC_ECORRUPT, "Z8: nom 1025 bayt → ECORRUPT"); e.name_len = 1024; one_rc(&e, ZC_OK, "Z8: nom 1024 bayt → OK"); free(nm); }
    /* Z9 */
    z = two(&n, 0, 0);
    { z[30 + 2] = 'X'; check(open_rc(z, n) == ZC_ECORRUPT, "Z9: local/markaziy nom farqi → ECORRUPT"); z[30 + 2] = 'r';
      z[0] = 'Q'; check(open_rc(z, n) == ZC_ECORRUPT, "Z9: local header imzosi noto'g'ri → ECORRUPT"); z[0] = 'P';
      put16(z + 8, 8); check(open_rc(z, n) == ZC_ECORRUPT, "Z9: local usul ≠ markaziy → ECORRUPT"); put16(z + 8, 0);
      size_t c = cd_of(z, n); uint32_t l = get32(z + c + 42); put32(z + c + 42, (uint32_t)c);
      check(open_rc(z, n) == ZC_ECORRUPT, "Z9: local header katalog ichida → ECORRUPT"); put32(z + c + 42, l);
      check(open_rc(z, n) == ZC_OK, "Z9: tiklangan arxiv yana OK"); }
    free(z);
    {   /* Fifield overlap: B ning local header'i A ning ma'lumoti ichida */
        uint8_t inner[64]; size_t k = 0;
        put32(inner, 0x04034b50u); put16(inner + 4, 20); put16(inner + 6, 0); put16(inner + 8, 0); put16(inner + 10, 0); put16(inner + 12, 0);
        put32(inner + 14, t_crc(TXT1, 4)); put32(inner + 18, 4); put32(inner + 22, 4); put16(inner + 26, 1); put16(inner + 28, 0);
        inner[30] = 'b'; memcpy(inner + 31, TXT1, 4); k = 35;
        Ze e[2] = { { "a", 0, inner, k, 0, 0, 0, 0, 0, 0, 0, 0 }, { "b", 0, TXT1, 4, 0, 0, 0, 0, 0, 0, 0, 0 } };
        z = zip_build(e, 2, NULL, 0, &n);
        size_t c = cd_of(z, n); size_t c2 = c + 46 + 1;
        put32(z + c2 + 42, 30 + 1);   /* B → A ma'lumotining ichiga */
        check(open_rc(z, n) == ZC_ECORRUPT, "Z9: yozuvlar ustma-ust (Fifield overlap) → ECORRUPT");
        free(z);
    }
    /* Z10: bit 3 */
    { Ze e = { "a.xml", 0, TXT1, sizeof TXT1 - 1, 8, 8, 0, 0, 0, 0, 0, 0 }; size_t zn; uint8_t *zz = zip_build(&e, 1, NULL, 0, &zn);
      ZcArchive a; int rc = zc_open(zz, zn, &a);
      check(rc == ZC_OK && a.e[0].usize == sizeof TXT1 - 1, "Z10: bit 3 → OK (o'lcham markaziy katalogdan)");
      if (rc == ZC_OK) {
          ZcReplace rp = { NULL, 0 }; uint8_t *w; size_t wn;
          int wr = zc_write(&a, &rp, &w, &wn);
          check(wr == ZC_OK && (w[6] & 8) == 0 && (w[cd_of(w, wn) + 8] & 8) == 0 && get32(w + 14) == a.e[0].crc && get32(w + 18) == a.e[0].csize,
                "Z10: zc_write natijasida bit 3 = 0, CRC/o'lcham local header'da");
          if (wr == ZC_OK) dc_wipe_free(w, wn);
          zc_close(&a);
      }
      free(zz); }
    /* Z11: yechish chegaralari */
    { Ze e = { "a.xml", 0, TXT1, 10, 8, 0, 0, 0, 0, 100u << 20, 1, 0 }; size_t zn; uint8_t *zz = zip_build(&e, 1, NULL, 0, &zn);
      check(extract_rc(zz, zn, 0) == ZC_ETOOBIG, "Z11: usize 100 MiB → yechishsiz ETOOBIG"); free(zz); }
    {   /* byudjet: 5 × 60 MiB */
        Ze e[5]; const char *nm[5] = { "1", "2", "3", "4", "5" };
        for (int i = 0; i < 5; i++) { Ze t = { nm[i], 0, TXT1, 10, 8, 0, 0, 0, 0, 60u << 20, 1, 0 }; e[i] = t; }
        size_t zn; uint8_t *zz = zip_build(e, 5, NULL, 0, &zn);
        ZcArchive a; int rc = zc_open(zz, zn, &a), last = 0;
        for (int i = 0; rc == ZC_OK && i < 5; i++) { uint8_t *o; size_t on; last = zc_extract(&a, (size_t)i, &o, &on); if (last == ZC_OK) dc_wipe_free(o, on); }
        check(rc == ZC_OK && last == ZC_ETOOBIG && a.budget < (60u << 20), "Z11: jami byudjet 256 MiB oshadi → ETOOBIG");
        if (rc == ZC_OK) zc_close(&a);
        free(zz);
    }
    {   /* bomba: e'lon 1 KB, oqim 10 MB */
        Bw w; bw_init(&w); fx_header(&w, 1); fx_sym(&w, 'A');
        for (int i = 0; i < 40000; i++) fx_match(&w, 258, 1);
        fx_sym(&w, 256); bw_flush(&w);
        static uint8_t K1[1024]; Ze e = { "bomb.xml", 0, K1, 1024, 8, 0, 0, w.b, w.n, 0, 0, 0 };
        size_t zn; uint8_t *zz = zip_build(&e, 1, NULL, 0, &zn);
        check(extract_rc(zz, zn, 0) == ZC_ECORRUPT, "Z11: e'lon 1 KB, oqim 10 MB → 1 KB dan keyin rad (INF_EOUT)");
        free(zz); free(w.b);
    }
    { Ze e = { "a.xml", 0, TXT1, 10, 0, 0, 0, 0, 0, 0, 0, 0x1 }; size_t zn; uint8_t *zz = zip_build(&e, 1, NULL, 0, &zn);
      check(extract_rc(zz, zn, 0) == ZC_ECRC, "Z11: CRC xato → ECRC"); free(zz); }
    { Ze e = { "a.xml", 0, TXT1, 10, 0, 0, 0, 0, 0, 12, 1, 0 }; one_rc(&e, ZC_ECORRUPT, "Z11: stored csize ≠ usize → ECORRUPT"); }
    { Ze e = { "a.xml", 0, TXT1, 10, 8, 0, 0, 0, 0, 11, 1, 0 }; size_t zn; uint8_t *zz = zip_build(&e, 1, NULL, 0, &zn);
      check(extract_rc(zz, zn, 0) == ZC_ECORRUPT, "Z11: deflate chiqishi < usize → ECORRUPT"); free(zz); }
    { Ze e = { "a.xml", 0, TXT1, 10, 8, 0, 0, 0, 0, 9, 1, 0 }; size_t zn; uint8_t *zz = zip_build(&e, 1, NULL, 0, &zn);
      check(extract_rc(zz, zn, 0) == ZC_ECORRUPT, "Z11: deflate chiqishi > usize → ECORRUPT"); free(zz); }
    /* Z12 */
    { uint8_t *big = calloc(1, (size_t)ZC_FILE_MAX + 1); check(open_rc(big, (size_t)ZC_FILE_MAX + 1) == ZC_ETOOBIG, "Z12: fayl > 100 MiB → ETOOBIG"); free(big); }
    /* bo'sh arxiv */
    { size_t zn; uint8_t *zz = zip_build(NULL, 0, NULL, 0, &zn); ZcArchive a; int rc = zc_open(zz, zn, &a);
      check(rc == ZC_OK && a.n == 0, "bo'sh arxiv → OK, 0 yozuv"); if (rc == ZC_OK) zc_close(&a); free(zz); }
    printf("test_zip: %d/%d test o'tdi\n", total - fails, total);
    return fails ? 1 : 0;
}
