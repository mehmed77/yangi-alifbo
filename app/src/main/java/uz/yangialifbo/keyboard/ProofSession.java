package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Tekşiriş sessiyasi (2.0 F1): Proofreader topgan masalalar bo'ylab yurish — ‹ oldingi, › keyingi (o'tkazish), tuzatishni
 * qo'llash va oxirgisini qaytarish (⌫). Matnning o'zi bu yerda YO'Q — faqat masalalar (found bo'lagi, o'rni, takliflar) va
 * qo'llangan tuzatish matni; har qo'llashdan keyin keyingi masalalar o'rni delta ga suriladi, ustma-ust tushgani bekor bo'ladi.
 * MAXFIYLIK (D-058): faqat xotirada, sessiya yopilguncha (IME ✕, maydon almashishi, klaviatura yopilishi — obyekt tashlanadi).
 * Android'siz — test qilinadi.
 */
final class ProofSession {
    private static final int PENDING = 0, APPLIED = 1, SKIPPED = 2, GONE = 3;

    private final Proofreader.Issue[] items;
    private final int[] start, end, state;
    private final String[] now;              // matndagi hozirgi bo'lak (qo'llangandan keyin — tuzatish)
    private int pos;
    private final List<Rec> undo = new ArrayList<>();

    /** Bitta qo'llash — teskari qilish uchun. */
    private static final class Rec {
        int index, prevState, delta;
        String prevNow;
        int[] shifted, gone, goneStates;
    }

    ProofSession(List<Proofreader.Issue> issues) {
        int n = issues == null ? 0 : issues.size();
        items = new Proofreader.Issue[n];
        start = new int[n]; end = new int[n]; state = new int[n]; now = new String[n];
        for (int i = 0; i < n; i++) {
            Proofreader.Issue it = issues.get(i);
            items[i] = it; start[i] = it.start; end[i] = it.end; now[i] = it.found;
        }
    }

    int size() { return items.length; }

    /** 0..size-1; size — tugadi. */
    int position() { return pos; }

    /** Joriy masala hozirgi o'rni bilan; qo'llangani — found = qo'llangan tuzatish, fixes bo'sh. null — tugadi. */
    Proofreader.Issue current() {
        if (pos >= items.length) return null;
        Proofreader.Issue it = items[pos];
        return new Proofreader.Issue(start[pos], end[pos], it.kind, now[pos], state[pos] == APPLIED ? new String[0] : it.fixes);
    }

    /** Joriy masala qo'llanganmi (prev bilan qaytilgan). */
    boolean currentApplied() { return pos < items.length && state[pos] == APPLIED; }

    /** Keyingisiga (qo'llanmagan joriy — o'tkazildi). @return false — allaqachon oxirida */
    boolean next() {
        if (pos >= items.length) return false;
        if (state[pos] == PENDING) state[pos] = SKIPPED;
        pos++;
        while (pos < items.length && state[pos] == GONE) pos++;
        return true;
    }

    /** Oldingisiga (qo'llangan/o'tkazilganlar ham). @return false — oldinda hech narsa yo'q */
    boolean prev() {
        int j = pos - 1;
        while (j >= 0 && state[j] == GONE) j--;
        if (j < 0) return false;
        pos = j;
        return true;
    }

    /**
     * Joriy masalaning fixes[i] qo'llandi: keyingi masalalar delta ga siljiydi, ustma-ust tushganlari bekor. Joriy masala o'z
     * o'rnida qoladi (keyingisiga — next). @return yangi [start, end]; qo'llab bo'lmaydi (tugagan, allaqachon qo'llangan) — null
     */
    int[] apply(int i) {
        if (pos >= items.length || state[pos] == APPLIED || state[pos] == GONE) return null;
        String[] fx = items[pos].fixes;
        if (i < 0 || i >= fx.length) return null;
        String fix = fx[i];
        Rec r = new Rec();
        r.index = pos; r.prevState = state[pos]; r.prevNow = now[pos];
        int s = start[pos], e = end[pos];
        r.delta = fix.length() - (e - s);
        List<Integer> sh = new ArrayList<>(), gn = new ArrayList<>();
        for (int j = 0; j < items.length; j++) {
            if (j == pos || state[j] == GONE) continue;
            if (start[j] < e && s < end[j]) { gn.add(j); continue; }          // ustma-ust — bekor
            if (start[j] >= e) { start[j] += r.delta; end[j] += r.delta; sh.add(j); }
        }
        r.shifted = toArray(sh); r.gone = toArray(gn);
        // bekor bo'lganlarning eski holati — teskari qilishda qaytadi
        r.goneStates = new int[r.gone.length];
        for (int k = 0; k < r.gone.length; k++) { r.goneStates[k] = state[r.gone[k]]; state[r.gone[k]] = GONE; }
        end[pos] = s + fix.length();
        now[pos] = fix;
        state[pos] = APPLIED;
        undo.add(r);
        return new int[]{s, end[pos]};
    }

    /** Oxirgi apply qaytariladi (⌫): siljishlar teskari, joriy — o'sha masala. @return asl [start, end] yoki null */
    int[] undo() {
        if (undo.isEmpty()) return null;
        Rec r = undo.remove(undo.size() - 1);
        int i = r.index;
        for (int j : r.shifted) { start[j] -= r.delta; end[j] -= r.delta; }
        for (int k = 0; k < r.gone.length; k++) state[r.gone[k]] = r.goneStates[k];
        now[i] = r.prevNow;
        end[i] = start[i] + r.prevNow.length();
        state[i] = r.prevState;
        pos = i;
        return new int[]{start[i], end[i]};
    }

    boolean canUndo() { return !undo.isEmpty(); }

    /** Oxirgi qo'llash teskari ko'rinishda: found — hozir matndagi tuzatish (o'rni bilan), fixes[0] — asl bo'lak. null — yo'q. */
    Proofreader.Issue lastApplied() {
        if (undo.isEmpty()) return null;
        Rec r = undo.get(undo.size() - 1);
        int i = r.index;
        return new Proofreader.Issue(start[i], end[i], items[i].kind, now[i], new String[]{r.prevNow});
    }

    int applied() { return count(APPLIED); }

    int skipped() { return count(SKIPPED); }

    private int count(int st) {
        int n = 0;
        for (int s : state) if (s == st) n++;
        return n;
    }

    private static int[] toArray(List<Integer> l) {
        int[] a = new int[l.size()];
        for (int i = 0; i < a.length; i++) a[i] = l.get(i);
        return a;
    }
}
