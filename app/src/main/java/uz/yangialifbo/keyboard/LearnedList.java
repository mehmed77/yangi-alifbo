package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * "Klaviatura nimani biladi" (1.8.0 F3): eslab qolingan so'zlar, iboralar va yashirilganlar ro'yxati — sozlash ekranida
 * faqat ko'rsatish, qidirish va bittalab o'chirish/qaytarish uchun. Android'siz — test qilinadi.
 *
 * MAXFIYLIK: yangi o'qish yoki saqlash yo'q — PersonalWords/PersonalPhrases xotirasidagi nusxadan quriladi; natija faqat
 * oyna ochiqligida yashaydi (SetupActivity yopilganda tashlaydi). Log, eksport, nusxa yo'q.
 */
final class LearnedList {
    static final int WORD = 0, PHRASE = 1, HIDDEN = 2, MAX_PHRASES = 1000;
    static final String SENTENCE_START = "<s>";

    /** Bitta qator: turi, ko'rsatiladigan matn, so'z (kalit), kontekst (faqat ibora), soni. */
    static final class Row {
        final int kind;
        final String label, word, ctx;
        final int count;
        Row(int kind, String word, String ctx, int count, String form) {
            this.kind = kind; this.word = word; this.ctx = ctx; this.count = count;
            this.label = label(kind, form == null ? word : form, ctx, count);
        }
    }

    private LearnedList() {}

    /**
     * Ro'yxat: so'zlar (soni ↓, keyin alifbo), iboralar (soni ↓, ≤ MAX_PHRASES), yashirilganlar (alifbo).
     * filter — bo'sh/null yoki qidiruv: lang.canonical(kichik harf) so'z/ibora kalitining ichida (iboralarda kontekst ham, so'z ham).
     */
    static List<Row> build(List<PersonalWords.Item> words, List<PersonalPhrases.Item> phrases, List<String> hidden,
                           String filter, Lang lang) {
        String q = query(filter, lang);
        List<Row> out = new ArrayList<>();
        if (words != null) {
            List<PersonalWords.Item> ws = new ArrayList<>();
            for (PersonalWords.Item w : words) if (q == null || w.key.contains(q)) ws.add(w);
            Collections.sort(ws, new Comparator<PersonalWords.Item>() {
                @Override public int compare(PersonalWords.Item a, PersonalWords.Item b) {
                    return a.count != b.count ? b.count - a.count : a.key.compareTo(b.key);
                }
            });
            for (PersonalWords.Item w : ws) out.add(new Row(WORD, w.key, null, w.count, w.form));
        }
        if (phrases != null) {
            List<PersonalPhrases.Item> ps = new ArrayList<>();
            for (PersonalPhrases.Item p : phrases)
                if (q == null || p.word.contains(q) || ctxText(p.ctx).contains(q)) ps.add(p);
            Collections.sort(ps, new Comparator<PersonalPhrases.Item>() {
                @Override public int compare(PersonalPhrases.Item a, PersonalPhrases.Item b) {
                    if (a.count != b.count) return b.count - a.count;
                    int c = a.ctx.compareTo(b.ctx);
                    return c != 0 ? c : a.word.compareTo(b.word);
                }
            });
            for (int i = 0; i < ps.size() && i < MAX_PHRASES; i++) {
                PersonalPhrases.Item p = ps.get(i);
                out.add(new Row(PHRASE, p.word, p.ctx, p.count, p.word));
            }
        }
        if (hidden != null) {
            List<String> hs = new ArrayList<>();
            for (String h : hidden) if (q == null || h.contains(q)) hs.add(h);
            Collections.sort(hs);
            for (String h : hs) out.add(new Row(HIDDEN, h, null, 0, h));
        }
        return out;
    }

    /** "salom · 37", "katta → rahmat · 9", "▸ Assalomu → alaykum · 5" (▸ — gap boshi), yashirilgan — so'zning o'zi. */
    static String label(Row r) { return r.label; }

    private static String label(int kind, String form, String ctx, int count) {
        if (kind == HIDDEN) return form;
        if (kind == WORD) return form + " · " + count;
        StringBuilder sb = new StringBuilder();
        String rest = ctx;
        if (ctx.equals(SENTENCE_START) || ctx.startsWith(SENTENCE_START + " ")) {
            sb.append("▸ ");
            rest = ctx.substring(SENTENCE_START.length()).trim();
        }
        if (rest.isEmpty()) sb.append(capitalize(form));      // gap boshidagi so'z: "▸ Salom · 4"
        else sb.append(sb.length() > 0 ? capitalize(rest) : rest).append(" → ").append(form);
        return sb.append(" · ").append(count).toString();
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }

    /** Qidiruv uchun kontekst matni ("<s>" belgisi qidirilmaydi). */
    private static String ctxText(String ctx) {
        if (ctx.equals(SENTENCE_START)) return "";
        if (ctx.startsWith(SENTENCE_START + " ")) return ctx.substring(SENTENCE_START.length() + 1);
        return ctx;
    }

    /** null — filtr yo'q. */
    private static String query(String filter, Lang lang) {
        if (filter == null) return null;
        String f = filter.trim();
        if (f.isEmpty()) return null;
        f = f.toLowerCase(Locale.ROOT);
        return lang == null ? f : lang.canonical(f);
    }
}
