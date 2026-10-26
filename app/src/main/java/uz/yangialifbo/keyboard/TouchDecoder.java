package uz.yangialifbo.keyboard;

/**
 * Ehtimoliy tegish — ko'rinmas tugma chegarasi (1.5.0 F2). Android'siz — test qilinadi.
 *
 * Bosish tugma markazining ichki qismiga ("langar", Gunawardana 2010) tushsa — doim o'sha harf: foydalanuvchi istagan harfni
 * har doim yoza oladi. Chetga tushsa — qo'shni harflar orasidan argmax [log N(x,y | markaz + qator siljishi, σ·tugma) +
 * λ·log P(harf | so'z boshi)] (Goodman 2002: tegish modeli + harf modeli). Qator siljishi — sessiyadagi o'rtacha xato
 * (Henze 2012, Sivek & Riley 2022: faqat o'rtacha, kovariatsiyasiz).
 *
 * Maxfiylik: hech narsa diskka yozilmaydi; xotirada faqat har qator uchun (n, Σdx, Σdy) — qaysi harf bosilgani va tartibi yo'q.
 * Kutilayotgan bosishlar (≤ 24, so'z tugaguncha) ham faqat (qator, dx, dy). ⌫ bosilgan so'z o'rganilmaydi.
 */
final class TouchDecoder {
    static final float ANCHOR = 0.70f, SIGMA = 0.40f, LAMBDA = 0.25f;
    /** Qo'shni deb hisoblanadigan masofa (tugma o'lchamida, markazdan). */
    static final float REACH = 1.5f;
    static final int MAX_N = 800, SHRINK = 50;
    /** O'rtacha siljish nolga tortiladi: off = Σd / (n + PRIOR_N) — oz bosishda tuzatish kichik. */
    static final int PRIOR_N = 20;
    static final int MAX_PENDING = 24, ROWS = 4;

    // TouchEval panjarasi uchun o'zgaruvchan (ilovada — standart qiymatlar)
    float anchor = ANCHOR, sigma = SIGMA, lambda = LAMBDA;

    private float[] cx = new float[0], cy = new float[0], w = new float[0], h = new float[0];
    private char[] ch = new char[0];
    private int[] row = new int[0];
    private float[] logPrior;                 // ch[] tartibida; null — dekoder o'chiq
    private boolean undone;                   // shu so'zda ⌫ bosildi — so'z oxirigacha eng yaqin tugma
    private boolean learn;                    // siljish o'rganiladimi (parol/inkognito/o'rganilmaydigan maydonda — yo'q)

    private final int[] n = new int[ROWS];
    private final double[] sx = new double[ROWS], sy = new double[ROWS];

    private final int[] pRow = new int[MAX_PENDING];
    private final float[] pDx = new float[MAX_PENDING], pDy = new float[MAX_PENDING];
    private int pending;

    /** Faqat harf tugmalari: markaz, o'lcham, harf (kichik), qator raqami (0 — yuqori harf qatori). */
    void setKeys(float[] cx, float[] cy, float[] w, float[] h, char[] ch, int[] row) {
        this.cx = cx; this.cy = cy; this.w = w; this.h = h; this.ch = ch; this.row = row;
        logPrior = null;
        pending = 0;
    }

    int size() { return ch.length; }
    char charAt(int k) { return ch[k]; }

    /** Harf ehtimollari ch[] tartibida; null — dekoder o'chiq (oddiy eng yaqin tugma). */
    void setPrior(float[] p) {
        if (p == null || p.length != ch.length) { logPrior = null; return; }
        float[] lp = new float[p.length];
        for (int i = 0; i < p.length; i++) lp[i] = (float) Math.log(Math.max(p[i], 1e-6f));
        logPrior = lp;
    }

    /** Ehtimollar `alphabet` tartibida (LetterModel.next) — tugmalar tartibiga o'tkaziladi; alifboda yo'q harf — tekis. */
    void setPrior(float[] p, String alphabet) {
        if (p == null || alphabet == null) { logPrior = null; return; }
        float[] q = new float[ch.length];
        float flat = 1f / Math.max(1, alphabet.length());
        for (int k = 0; k < ch.length; k++) {
            int i = alphabet.indexOf(ch[k]);
            q[k] = i >= 0 && i < p.length ? p[i] : flat;
        }
        setPrior(q);
    }

    boolean active() { return logPrior != null && !undone; }

    void setLearn(boolean on) {
        learn = on;
        if (!on) pending = 0;
    }

    /**
     * Bosish (x, y) ni hal qilish. nearest — oddiy eng yaqin harf tugmasi indeksi (harf bo'lmasa −1 — o'zgarmaydi).
     * Langar ichida yoki dekoder o'chiq bo'lsa — nearest.
     */
    int resolve(float x, float y, int nearest) {
        if (nearest < 0 || nearest >= ch.length || !active()) return nearest;
        if (Math.abs(x - cx[nearest]) <= anchor * w[nearest] / 2 && Math.abs(y - cy[nearest]) <= anchor * h[nearest] / 2)
            return nearest;
        int best = nearest;
        double bestS = score(nearest, x, y);
        for (int k = 0; k < ch.length; k++) {
            if (k == nearest) continue;
            float nx = (x - cx[k]) / w[k], ny = (y - cy[k]) / h[k];
            if (nx * nx + ny * ny > REACH * REACH) continue;
            double s = score(k, x, y);
            if (s > bestS) { bestS = s; best = k; }
        }
        return best;
    }

    private double score(int k, float x, float y) {
        int r = row[k];
        double dx = (x - cx[k]) / w[k] - offX(r), dy = (y - cy[k]) / h[k] - offY(r);
        return -(dx * dx + dy * dy) / (2.0 * sigma * sigma) + lambda * logPrior[k];
    }

    /** O'rganilgan o'rtacha siljish (tugma eni/bo'yi ulushida). */
    double offX(int r) { return r < 0 || r >= ROWS ? 0 : sx[r] / (n[r] + PRIOR_N); }
    double offY(int r) { return r < 0 || r >= ROWS ? 0 : sy[r] / (n[r] + PRIOR_N); }
    int count(int r) { return n[r]; }

    /** Siljishni o'rganish: (key) tugmasi aynan shu bosish bilan yozilgan va so'z ⌫ siz tugagan. */
    void observe(int key, float x, float y) {
        if (key < 0 || key >= ch.length) return;
        add(row[key], (x - cx[key]) / w[key], (y - cy[key]) / h[key]);
    }

    private void add(int r, float dx, float dy) {
        if (r < 0 || r >= ROWS) return;
        // Juda uzoq bosish (boshqa tugmani ko'zlagan bo'lishi mumkin) — siljishga kirmaydi
        if (Math.abs(dx) > 1 || Math.abs(dy) > 1) return;
        n[r]++;
        sx[r] += dx;
        sy[r] += dy;
        if (n[r] >= MAX_N + SHRINK) {            // eski bosishlar asta unutiladi: n ≤ 800
            double f = (double) MAX_N / n[r];
            sx[r] *= f;
            sy[r] *= f;
            n[r] = MAX_N;
        }
    }

    /** Bosish yozildi — so'z tugaganda (⌫ siz bo'lsa) observe qilinadi. Harf saqlanmaydi: faqat qator va siljish. */
    void record(int key, float x, float y) {
        if (!learn || undone || key < 0 || key >= ch.length) return;
        if (pending >= MAX_PENDING) { pending = 0; undone = true; return; }   // juda uzun "so'z" — o'rganilmaydi
        pRow[pending] = row[key];
        pDx[pending] = (x - cx[key]) / w[key];
        pDy[pending] = (y - cy[key]) / h[key];
        pending++;
    }

    /** ⌫: shu so'z oxirigacha dekoder o'chiq (foydalanuvchi xohlaganini yozsin), so'z bosishlari o'rganilmaydi. */
    void undoInWord() {
        undone = true;
        pending = 0;
    }

    /** So'z tugadi (bo'sh joy, tinish belgisi, Enter): ⌫ siz bo'lsa — siljish o'rganiladi; dekoder yana yoqiladi. */
    void wordBoundary() {
        if (learn && !undone) for (int i = 0; i < pending; i++) add(pRow[i], pDx[i], pDy[i]);
        pending = 0;
        undone = false;
    }

    /** Kutilayotgan bosishlarni tashlash (maydon almashdi, kursor ko'chdi) — o'rganmasdan. */
    void dropPending() {
        pending = 0;
        undone = false;
    }

    void resetOffsets() {
        for (int r = 0; r < ROWS; r++) { n[r] = 0; sx[r] = 0; sy[r] = 0; }
        pending = 0;
    }

    int pendingCount() { return pending; }

    /** Testlar va TouchEval uchun: Lang.rows/rowShift bo'yicha to'r (tugma eni keyW, bo'yi keyH, qatorlar ustma-ust). */
    static TouchDecoder grid(Lang lang, float keyW, float keyH) {
        int total = 0;
        for (String r : lang.rows) total += r.length();
        float[] cx = new float[total], cy = new float[total], w = new float[total], h = new float[total];
        char[] ch = new char[total];
        int[] row = new int[total];
        int k = 0;
        for (int r = 0; r < lang.rows.length; r++) {
            String s = lang.rows[r];
            for (int i = 0; i < s.length(); i++, k++) {
                cx[k] = (lang.rowShift[r] + i + 0.5f) * keyW;
                cy[k] = (r + 0.5f) * keyH;
                w[k] = keyW;
                h[k] = keyH;
                ch[k] = s.charAt(i);
                row[k] = r;
            }
        }
        TouchDecoder d = new TouchDecoder();
        d.setKeys(cx, cy, w, h, ch, row);
        return d;
    }

    /** To'rdagi oddiy eng yaqin harf tugmasi (chegara — tugmalar orasi; to'rdan tashqarisi — eng yaqin to'rtburchak). */
    int nearest(float x, float y) {
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int k = 0; k < ch.length; k++) {
            float dx = Math.max(Math.abs(x - cx[k]) - w[k] / 2, 0), dy = Math.max(Math.abs(y - cy[k]) - h[k] / 2, 0);
            float d = dx * dx + dy * dy;
            if (d == 0) return k;
            if (d < bestD) { bestD = d; best = k; }
        }
        return best;
    }
}
