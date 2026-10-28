#include "engine.h"

static int is_apostrophe(u32char c)
{
    return c == 0x27   /* '  */
        || c == 0x60   /* `  */
        || c == 0x2018 /* ‘  */
        || c == 0x2019 /* ’  */
        || c == 0x02BB /* ʻ  */
        || c == 0x02BC;/* ʼ  */
}

static int is_upper_ascii(u32char c) { return c >= 'A' && c <= 'Z'; }

/* Ikki belgi juftligi yangi harfga aylanadimi? Aylansa — natijani qaytaradi, aks holda 0. */
static u32char combine(u32char first, u32char second)
{
    int up = is_upper_ascii(first);
    u32char f = up ? first + 32 : first;

    if (second == 'h' || second == 'H') {
        if (f == 's') return up ? 0x015E /* Ş */ : 0x015F /* ş */;
        if (f == 'c') return up ? 0x00C7 /* Ç */ : 0x00E7 /* ç */;
        return 0;
    }
    if (is_apostrophe(second)) {
        if (f == 'o') return up ? 0x00D6 /* Ö */ : 0x00F6 /* ö */;
        if (f == 'g') return up ? 0x011E /* Ğ */ : 0x011F /* ğ */;
    }
    return 0;
}

static u32char prev_char(const Engine *e) { return e->hlen ? e->hist[e->hlen - 1] : 0; }

static void push(Engine *e, u32char c)
{
    if (e->hlen == 64) {               /* faqat oxirgi qismini saqlaymiz */
        for (int i = 0; i < 32; i++) e->hist[i] = e->hist[i + 32];
        e->hlen = 32;
    }
    e->hist[e->hlen++] = c;
}

static void pop(Engine *e) { if (e->hlen) e->hlen--; }

void engine_init(Engine *e)
{
    e->hlen = 0;
    e->can_undo = 0;
    e->undo_text[0] = e->undo_text[1] = 0;
    e->backspace_undo = 1;
}

void engine_reset(Engine *e)
{
    e->hlen = 0;
    e->can_undo = 0;
}

static Action pass(void)
{
    Action a = {0, 0, 0, {0, 0}};
    return a;
}

Action engine_char(Engine *e, u32char ch)
{
    Action a = pass();
    u32char prev = prev_char(e);
    u32char res = prev ? combine(prev, ch) : 0;

    if (res) {
        a.consume = 1;
        a.backspaces = 1;      /* oldingi harfni (s/c/o/g) o'chiramiz */
        a.out[0] = res;
        a.outlen = 1;
        e->can_undo = 1;
        e->undo_text[0] = prev;
        e->undo_text[1] = ch;
        pop(e);
        push(e, res);          /* yangi harf bilan keyingi juftlik hosil bo'lmaydi */
        return a;
    }

    e->can_undo = 0;
    push(e, ch);
    return a;
}

Action engine_backspace(Engine *e)
{
    Action a = pass();
    if (e->can_undo && e->backspace_undo) {
        a.consume = 1;
        a.backspaces = 1;      /* yangi harfni o'chiramiz */
        a.out[0] = e->undo_text[0];
        a.out[1] = e->undo_text[1];
        a.outlen = 2;
        e->can_undo = 0;
        pop(e);
        push(e, e->undo_text[0]);
        push(e, e->undo_text[1]);
        return a;
    }
    /* Oddiy o'chirish: tarixdan bitta belgini olib tashlaymiz */
    e->can_undo = 0;
    pop(e);
    return a;
}

int engine_convert_text(const u32char *src, int n, u32char *dst)
{
    int i = 0, j = 0;
    while (i < n) {
        u32char res = (i + 1 < n) ? combine(src[i], src[i + 1]) : 0;
        if (res) {
            dst[j++] = res;
            i += 2;
        } else {
            dst[j++] = src[i++];
        }
    }
    return j;
}
