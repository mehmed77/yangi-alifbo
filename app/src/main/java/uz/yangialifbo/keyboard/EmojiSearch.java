package uz.yangialifbo.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Emoji panelidagi qidiruv (1.6.0 F3): so'z → emojilar, alohida assets/emoji_search_<til>.txt jadvali bo'yicha (CLDR
 * chastota filtrisiz + qo'lda; yuklanguncha emoji_kw_* — D-046).
 * Yangi va eski alifbo bir xil topiladi (o'pich → öpiç), diakritikasiz ham (ozbek → özbek — fold), Ўзбекча — lotinga
 * o'girilib o'zbek jadvalidan. Holatsiz sof funksiyalar — hech narsa saqlamaydi, Android'siz test qilinadi.
 * Qidiruv so'zi faqat AlifboIME xotirasida turadi (ilovaga yuborilmaydi, o'rganilmaydi).
 */
final class EmojiSearch {
    private EmojiSearch() {}

    static final int MAX_QUERY = 24, MAX_RESULTS = 24, MIN_PREFIX = 2;
    /** Ko'p so'zli qidiruvda har so'z uchun shuncha emojigacha yig'iladi (kesishma uchun). */
    private static final int WORD_POOL = 120;
    /** O'zak bo'yicha qidiruvda qolgan qism kamida shuncha harf. */
    static final int STEM_MIN = 4;
    private static final String[] NONE = new String[0];

    /**
     * Yagona ko'rinish: kichik harf, apostrof turlari → ', harf/raqam/apostrofdan boshqasi — bo'sh joy, bo'sh joylar bitta.
     * uz — Lang.UZ.canonical (o'pich → öpiç); uzc — Transliterator.convert → lotin, keyin uz; ru/en — lang.canonical.
     * MAX_QUERY belgidan uzuni kesiladi.
     */
    static String normalize(String query, Lang lang) {
        if (query == null) return "";
        String q = query.length() > MAX_QUERY ? query.substring(0, MAX_QUERY) : query;
        StringBuilder sb = new StringBuilder(q.length());
        for (int i = 0; i < q.length(); i++) {
            char c = Suggester.norm(q.charAt(i));        // kichik harf, ' ‘ ’ ʻ ʼ ` → ', ё → е
            if (Character.isLetterOrDigit(c) || c == '\'') sb.append(c);
            else if (sb.length() > 0 && sb.charAt(sb.length() - 1) != ' ') sb.append(' ');
        }
        String s = sb.toString().trim();
        if (s.isEmpty()) return "";
        if (lang == null) return s;
        if ("uzc".equals(lang.id)) return Lang.UZ.canonical(Transliterator.convert(s));
        return lang.canonical(s);
    }

    /** Diakritikasiz ko'rinish: ö→o ğ→g ş→s ç→c, apostrof va tutuq olib tashlanadi (öpiç → opic, maʼno → mano). */
    static String fold(String key) {
        StringBuilder sb = new StringBuilder(key.length());
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            switch (c) {
                case 'ö': sb.append('o'); break;
                case 'ğ': sb.append('g'); break;
                case 'ş': sb.append('s'); break;
                case 'ç': sb.append('c'); break;
                default: if (!Engine.isApostrophe(c)) sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Qidiruv natijasi, ko'pi bilan n ta (≤ MAX_RESULTS), takrorsiz, faqat filter o'tkazgan emojilar.
     * Bo'sh so'rov — oxirgi ishlatilganlar. Har so'z uchun tartib: aniq kalit → prefiks (≥ 2 harf; qisqa kalit, keyin fayl
     * tartibi) → diakritikasiz prefiks → o'zak (oxiridan 1–2 harf tashlab, qolgani ≥ 4) — keyingilari faqat avvalgilari
     * yetmasa; har darajada oxirgilar birinchi. Ko'p so'z — kesishma
     * (bo'sh bo'lsa — eng uzun so'z natijasi). kw null (til yuklanmoqda) — faqat bo'sh so'rovga oxirgilar.
     */
    static String[] search(EmojiKeywords kw, String normQuery, int n, EmojiData.Filter filter, List<String> recents) {
        n = Math.min(n, MAX_RESULTS);
        if (n <= 0) return NONE;
        String q = normQuery == null ? "" : normQuery.trim();
        if (q.isEmpty()) {
            List<String> out = new ArrayList<>();
            if (recents != null)
                for (String e : recents) {
                    if (out.size() >= n) break;
                    if (e != null && !e.isEmpty() && !out.contains(e) && (filter == null || filter.show(e))) out.add(e);
                }
            return out.toArray(new String[0]);
        }
        if (kw == null) return NONE;
        String[] words = q.split(" ");
        if (words.length == 1) return limit(word(kw, words[0], n, filter, recents), n);

        List<List<String>> lists = new ArrayList<>(words.length);
        int longest = -1;                   // natijasi bor eng uzun so'z (kesishma bo'sh bo'lsa — uning natijasi)
        for (int i = 0; i < words.length; i++) {
            List<String> l = word(kw, words[i], WORD_POOL, filter, recents);
            lists.add(l);
            if (!l.isEmpty() && (longest < 0 || words[i].length() > words[longest].length())) longest = i;
        }
        if (longest < 0) return NONE;
        // Kesishma: har so'zdagi o'rinlar yig'indisi bo'yicha (teng bo'lsa — birinchi so'z tartibi)
        List<Map<String, Integer>> pos = new ArrayList<>(lists.size());   // emoji → o'rni (indexOf o'rniga)
        for (List<String> l : lists) {
            Map<String, Integer> m = new java.util.HashMap<>(l.size() * 2);
            for (int p = 0; p < l.size(); p++) m.put(l.get(p), p);
            pos.add(m);
        }
        final Map<String, Integer> score = new LinkedHashMap<>();
        for (int p = 0; p < lists.get(0).size(); p++) {
            String e = lists.get(0).get(p);
            int sum = p;
            boolean all = true;
            for (int i = 1; i < lists.size() && all; i++) {
                Integer at = pos.get(i).get(e);
                if (at == null) all = false; else sum += at;
            }
            if (all) score.put(e, sum);
        }
        if (score.isEmpty()) return limit(lists.get(longest), n);
        List<String> out = new ArrayList<>(score.keySet());
        Collections.sort(out, new Comparator<String>() {   // barqaror saralash — teng ballda birinchi so'z tartibi qoladi
            @Override public int compare(String a, String b) { return score.get(a) - score.get(b); }
        });
        return limit(out, n);
    }

    private static String[] limit(List<String> l, int n) {
        return (l.size() > n ? l.subList(0, n) : l).toArray(new String[0]);
    }

    /** Bitta so'z uchun emojilar (aniq → prefiks → fold-prefiks), ko'pi bilan max ta. */
    private static List<String> word(EmojiKeywords kw, String w, int max, EmojiData.Filter filter, List<String> recents) {
        List<String> out = new ArrayList<>();
        // 1) aniq kalit (EmojiKeywords.lookup o'zi oxirgilarni birinchi qo'yadi)
        for (String e : kw.lookup(w, max, filter, recents)) add(out, e, max);
        if (w.length() < MIN_PREFIX || out.size() >= max) return out;   // 1 harf — prefiks portlashi yo'q

        // 2) prefiks: tartiblangan jadvalda oraliq (ikkilik qidiruv), qisqa kalit birinchi, keyin fayl tartibi
        List<Integer> keys = new ArrayList<>();
        for (int i = kw.lowerBound(w); i < kw.size() && kw.key(i).startsWith(w); i++)
            if (!kw.key(i).equals(w)) keys.add(i);
        level(kw, keys, out, max, filter, recents);
        if (out.size() >= max) return out;

        // 3) diakritikasiz prefiks (ozbek → özbek, opich → öpiç): chiziqli skan — faqat avvalgilari yetmasa
        String f = fold(w);
        if (f.length() < MIN_PREFIX) return out;
        keys.clear();
        for (int i = 0; i < kw.size(); i++) {
            String k = kw.key(i);
            if (foldStarts(k, f) && !k.startsWith(w)) keys.add(i);
        }
        level(kw, keys, out, max, filter, recents);

        // 4) o'zak: so'z oxiridan 1–2 harf tashlab prefiks (uxlaş → uxla… → uxlayman, грусть → грус… → грустно);
        //    faqat ≥ STEM_MIN harfli so'zda, avvalgilari yetmasa (agglyutinativ shakllar jadvalda boshqa qo'shimcha bilan)
        for (int cut = 1; cut <= 2 && out.size() < max; cut++) {
            int len = w.length() - cut;
            if (len < STEM_MIN) break;
            String stem = w.substring(0, len);
            keys.clear();
            for (int i = kw.lowerBound(stem); i < kw.size() && kw.key(i).startsWith(stem); i++)
                if (!kw.key(i).startsWith(w)) keys.add(i);
            level(kw, keys, out, max, filter, recents);
        }
        return out;
    }

    /** Bir daraja kalitlari: qisqasi birinchi; shu darajadagi emojilar ichida oxirgilar birinchi. */
    private static void level(final EmojiKeywords kw, List<Integer> keys, List<String> out, int max,
                              EmojiData.Filter filter, List<String> recents) {
        if (keys.isEmpty()) return;
        Collections.sort(keys, new Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) {
                int d = kw.key(a).length() - kw.key(b).length();
                return d != 0 ? d : a - b;
            }
        });
        // Navbat bilan: avval har kalitning 1-emojisi, keyin 2-si … — bitta kalit (head 🤕 🤯 🗣️) butun qatorni egallamasin
        int nk = Math.min(keys.size(), max * 2);           // ko'pi bilan shuncha kalit o'qiladi
        String[][] es = new String[nk][];
        int depth = 0;
        for (int j = 0; j < nk; j++) { es[j] = kw.emojis(keys.get(j)); depth = Math.max(depth, es[j].length); }
        List<String> lvl = new ArrayList<>();
        for (int r = 0; r < depth && out.size() + lvl.size() < max * 2; r++)
            for (int j = 0; j < nk; j++) {
                if (r >= es[j].length) continue;
                String e = es[j][r];
                if (!e.isEmpty() && !lvl.contains(e) && !out.contains(e) && (filter == null || filter.show(e))) lvl.add(e);
            }
        if (recents != null)
            for (String r : recents)
                if (lvl.contains(r)) add(out, r, max);
        for (String e : lvl) add(out, e, max);
    }

    /** fold(key).startsWith(f) — obyekt yaratmasdan (chiziqli skan har harfda ishlaydi). */
    private static boolean foldStarts(String key, String f) {
        int j = 0;
        for (int i = 0; i < key.length() && j < f.length(); i++) {
            char c = key.charAt(i);
            if (Engine.isApostrophe(c)) continue;
            char d = c == 'ö' ? 'o' : c == 'ğ' ? 'g' : c == 'ş' ? 's' : c == 'ç' ? 'c' : c;
            if (d != f.charAt(j++)) return false;
        }
        return j == f.length();
    }

    private static void add(List<String> out, String e, int max) {
        if (out.size() < max && !out.contains(e)) out.add(e);
    }
}
