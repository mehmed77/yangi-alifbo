package uz.yangialifbo.keyboard;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Foydalanuvchi ko'p yozadigan so'zlar (shaxsiy lug'at).
 *
 * MAXFIYLIK:
 *  - Faqat alohida so'zlar va ularning soni saqlanadi — gaplar, tartib, qaysi ilovada yozilgani saqlanmaydi.
 *  - Fayl ilovaning yopiq papkasida (no_backup): bulutli zaxiraga va boshqa telefonga ko'chirishga chiqmaydi.
 *  - Parol, email, manzil maydonlarida va "inkognito" rejimda o'rganilmaydi (buni AlifboIME tekshiradi).
 *  - Istalgan payt butunlay o'chirish mumkin (sozlash ekrani).
 */
public final class PersonalWords {

    static final int MAX_WORDS = 3000;
    /** Bir marta yozilgan (balki xato) so'z taklif qilinmaydi — kamida shuncha marta yozilishi kerak. */
    static final int MIN_COUNT = 2;
    static final int MIN_LEN = 2, MAX_LEN = 24;

    static final class Entry {
        String key;       // kichik harf, yangi alifbo
        String form;      // ko'rsatiladigan shakl (atoqli otlar bosh harf bilan)
        int count;        // necha marta yozilgan
        int mid;          // gap o'rtasida necha marta
        int cap;          // gap o'rtasida bosh harf bilan necha marta
        long last;        // oxirgi marta (tartib raqami, vaqt emas)
    }

    private final Map<String, Entry> words = new HashMap<>();
    private final Set<String> hidden = new HashSet<>();    // foydalanuvchi "boshqa ko'rsatma" degan so'zlar
    private long clock;
    private int dirty;
    private File file;
    String suffix = "";            // qaysi tilniki (Lang.personalSuffix) — til almashish oralig'ida aralashmasin
    private SecureFile.Codec codec = SecureFile.PLAIN;
    private boolean loadFailed;
    private int generation;        // tozalashda oshadi — eski zanjirlar yangi ma'lumot bilan aralashmasin

    // ---------- yagona nusxa (klaviatura va sozlash ekrani bitta jarayonda) ----------
    private static final java.util.HashMap<String, PersonalWords> instances = new java.util.HashMap<>();

    /** O'zbek lotin (1.0.x bilan bir xil fayl). */
    public static PersonalWords get(File dir, SecureFile.Codec codec) { return get(dir, codec, ""); }

    /** Har til uchun alohida shifrlangan fayl: "" — shaxsiy_sozlar.dat, "ru" — shaxsiy_sozlar_ru.dat (Lang.personalSuffix). */
    public static synchronized PersonalWords get(File dir, SecureFile.Codec codec, String suffix) {
        PersonalWords instance = instances.get(suffix);
        if (instance == null) {
            instance = new PersonalWords();
            instances.put(suffix, instance);
            instance.suffix = suffix;
            instance.codec = codec;
            instance.file = new File(dir, suffix.isEmpty() ? "shaxsiy_sozlar.dat" : "shaxsiy_sozlar_" + suffix + ".dat");
            if (!suffix.isEmpty()) { instance.load(); return instance; }
            instance.load();
            // 1.0.3 dagi shifrlanmagan faylni o'tkazib, o'chiramiz
            File old = new File(dir, "shaxsiy_sozlar.txt");
            if (old.exists()) {
                PersonalWords legacy = new PersonalWords();
                legacy.file = old;
                legacy.load();
                for (Entry e : legacy.words.values()) if (!instance.words.containsKey(e.key)) instance.words.put(e.key, e);
                instance.hidden.addAll(legacy.hidden);
                instance.dirty++;
                if (instance.saveNow()) SecureFile.delete(old);   // faqat shifrlangan nusxa yozilgandan keyin
            }
        }
        return instance;
    }

    static PersonalWords inMemory() { return new PersonalWords(); }

    // ---------- o'rganish ----------
    /** Kalit: kichik harf + apostrof bir xil ko'rinishda. Alifbo o'zgartirilmaydi — maydondagi matn allaqachon
        yangi alifboda, ataylab saqlangan inglizcha "show" esa "şow" bo'lib qolmasligi kerak. */
    static String key(String w) {
        StringBuilder sb = new StringBuilder(w.length());
        for (int i = 0; i < w.length(); i++) sb.append(Suggester.norm(w.charAt(i)));
        return sb.toString();
    }

    static boolean learnable(String w) {
        if (w == null || w.length() < MIN_LEN || w.length() > MAX_LEN) return false;
        boolean letter = false;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (Character.isLetter(c)) letter = true;
            else if (Suggester.norm(c) != '\'') return false;
        }
        return letter;
    }

    /** @param sentenceStart so'z gap boshida yozilganmi (bosh harfi hisobga olinmaydi) */
    public synchronized void learn(String word, boolean sentenceStart) {
        if (!learnable(word)) return;
        String key = key(word);
        if (hidden.contains(key)) return;
        Entry e = words.get(key);
        if (e == null) {
            if (words.size() >= MAX_WORDS) evict();
            e = new Entry();
            e.key = key;
            words.put(key, e);
        }
        e.count++;
        e.last = ++clock;
        if (!sentenceStart) {
            e.mid++;
            // faqat "Ziyoda" ko'rinishidagi bosh harf hisoblanadi (CAPS LOCK yoki QISQARTMA emas)
            String rest = word.substring(1);
            if (Character.isUpperCase(word.charAt(0)) && rest.equals(rest.toLowerCase(Locale.ROOT))) e.cap++;
        }
        e.form = (e.mid > 0 && e.cap * 2 > e.mid) ? Character.toUpperCase(key.charAt(0)) + key.substring(1) : key;
        dirty++;
    }

    /** Eng kam va eng eski ishlatilgan 10% so'zni olib tashlaydi. */
    private void evict() {
        List<Entry> all = new ArrayList<>(words.values());
        Collections.sort(all, new Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) {
                if (a.count != b.count) return a.count - b.count;
                return Long.compare(a.last, b.last);
            }
        });
        int remove = Math.max(1, all.size() / 10);
        for (int i = 0; i < remove; i++) words.remove(all.get(i).key);
    }

    /** "Bu so'zni boshqa taklif qilma" */
    public synchronized void hide(String word) {
        String key = key(word);
        words.remove(key);
        hidden.add(key);
        dirty++;
    }

    public synchronized boolean isHidden(String word) { return hidden.contains(key(word)); }

    public synchronized int hiddenCount() { return hidden.size(); }

    /** Saqlangan ko'rinishi (atoqli ot bo'lsa bosh harf bilan). Bo'lmasa — null. */
    public synchronized String form(String key) {
        Entry e = words.get(key);
        return e == null ? null : e.form;
    }

    /** Necha marta yozilgan (yo'q bo'lsa 0). */
    public synchronized int count(String key) {
        Entry e = words.get(key);
        return e == null ? 0 : e.count;
    }

    /** Oxirgi marta yozilgan payt (tartib raqami, vaqt emas; yo'q bo'lsa 0) — yaqinda ishlatilganlik (ContextRanker). */
    public synchronized long last(String key) {
        Entry e = words.get(key);
        return e == null ? 0 : e.last;
    }

    /** Hozirgi tartib raqami (har o'rganilgan so'zda +1). */
    public synchronized long clock() { return clock; }

    /** Barcha shaxsiy so'zlar sonlari yig'indisi (shaxsiy unigram maxraji). */
    public synchronized long total() {
        long t = 0;
        for (Entry e : words.values()) t += e.count;
        return t;
    }

    public void clear() {
        synchronized (this) {
            words.clear();
            hidden.clear();
            clock = 0;
            dirty = 0;
            generation++;
            loadFailed = false;
        }
        // navbatdagi eski yozuvlar tugashini kutamiz (qulfsiz — fon oqimi ham shu qulfni oladi), keyin o'chiramiz
        SecureFile.flush();
        synchronized (this) {
            SecureFile.delete(file);
            // 1.0.3 dagi shifrlanmagan fayl — faqat o'zbek lotinniki (boshqa til tozalanganda tegilmaydi)
            if (file != null && suffix.isEmpty()) SecureFile.delete(new File(file.getParentFile(), "shaxsiy_sozlar.txt"));
        }
    }

    public synchronized int generation() { return generation; }

    public synchronized int size() { return words.size(); }

    // ---------- takliflar ----------
    public interface Known { boolean contains(String key); }

    /**
     * Prefiks bilan boshlanadigan shaxsiy so'zlar: ko'p yozilgani birinchi, teng bo'lsa — yaqinda yozilgani.
     * Asosiy lug'atda bor so'z 1 marta yozilsa ham, yo'q so'z esa kamida MIN_COUNT marta yozilsa taklif qilinadi.
     */
    public synchronized List<String> suggest(String typed, int n, Known known) {
        List<String> out = new ArrayList<>();
        if (typed == null || typed.isEmpty() || words.isEmpty()) return out;
        String p = key(typed);
        List<Entry> hits = new ArrayList<>();
        for (Entry e : words.values()) {
            if (e.key.length() <= p.length() || !e.key.startsWith(p)) continue;
            if (e.count < MIN_COUNT && (known == null || !known.contains(e.key))) continue;
            hits.add(e);
        }
        Collections.sort(hits, new Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) {
                if (a.count != b.count) return b.count - a.count;
                return Long.compare(b.last, a.last);
            }
        });
        for (int i = 0; i < hits.size() && out.size() < n; i++) out.add(Suggester.matchCase(hits.get(i).form, typed));
        return out;
    }

    // ---------- saqlash ----------
    public synchronized void saveIfDirty(int threshold) { if (dirty >= threshold) save(); }

    /** Fon oqimida saqlaydi (shifrlash UI'ni sekinlashtirmaydi). */
    public synchronized void save() {
        final String text = snapshot();
        if (text == null) return;
        final int gen = generation;
        dirty = 0;
        SecureFile.writeAsync(file, text, codec, new SecureFile.Done() {
            @Override public void done(boolean ok) { if (!ok) synchronized (PersonalWords.this) { if (gen == generation) dirty++; } }
        });
    }

    /** Darhol saqlaydi (ko'chirish uchun). */
    synchronized boolean saveNow() {
        String text = snapshot();
        if (text == null) return false;
        if (SecureFile.write(file, text, codec)) { dirty = 0; return true; }
        return false;
    }

    /** null — saqlash kerak emas yoki mumkin emas (fayl o'qilmagan bo'lsa, uni ustidan yozmaymiz). */
    private String snapshot() {
        if (file == null || dirty == 0 || loadFailed) return null;
        StringBuilder sb = new StringBuilder(words.size() * 32);
        sb.append("v1\t").append(clock).append('\n');
        for (String h : hidden) sb.append("h\t").append(h).append('\n');
        for (Entry e : words.values())
            sb.append("w\t").append(e.key).append('\t').append(e.form).append('\t').append(e.count).append('\t')
              .append(e.mid).append('\t').append(e.cap).append('\t').append(e.last).append('\n');
        return sb.toString();
    }

    private void load() {
        String text = SecureFile.read(file, codec);
        if (text == null) {
            // fayl bor, lekin o'qilmadi (Keystore ishlamayapti) — uni ustidan yozib yo'qotmaymiz
            loadFailed = file != null && file.exists();
            return;
        }
        loadFailed = false;
        try {
            for (String line : text.split("\n")) {
                String[] f = line.split("\t");
                if (f[0].equals("v1") && f.length > 1) clock = Long.parseLong(f[1]);
                else if (f[0].equals("h") && f.length > 1) hidden.add(f[1]);
                else if (f[0].equals("w") && f.length >= 7) {
                    Entry e = new Entry();
                    e.key = f[1]; e.form = f[2];
                    e.count = Integer.parseInt(f[3]); e.mid = Integer.parseInt(f[4]); e.cap = Integer.parseInt(f[5]);
                    e.last = Long.parseLong(f[6]);
                    words.put(e.key, e);
                }
            }
        } catch (Exception ex) {
            // buzilgan fayl — toza boshlaymiz
            words.clear();
            hidden.clear();
        }
    }

    // test uchun
    void setFile(File f) { file = f; }
    void setCodec(SecureFile.Codec c) { codec = c; }
    void reload() { words.clear(); hidden.clear(); load(); }
    static String lower(String s) { return s.toLowerCase(Locale.ROOT); }

    // ---------- "Klaviatura nimani biladi" (1.8.0 F3, LearnedList): faqat ekranda ko'rsatish va bittalab o'chirish ----------
    /** Ko'rsatish uchun nusxa: kalit, ko'rinish (atoqli ot bosh harf bilan), soni. */
    static final class Item {
        final String key, form;
        final int count;
        Item(String key, String form, int count) { this.key = key; this.form = form; this.count = count; }
    }

    /** Barcha so'zlar nusxasi — soni bo'yicha kamayib, teng sonda alifbo (ro'yxatni o'zgartirish ichki holatga ta'sir qilmaydi). */
    synchronized List<Item> items() {
        List<Item> out = new ArrayList<>(words.size());
        for (Entry e : words.values()) out.add(new Item(e.key, e.form == null ? e.key : e.form, e.count));
        Collections.sort(out, new Comparator<Item>() {
            @Override public int compare(Item a, Item b) { return a.count != b.count ? b.count - a.count : a.key.compareTo(b.key); }
        });
        return out;
    }

    /** Yashirilgan so'zlar nusxasi (alifbo tartibida). */
    synchronized List<String> hiddenList() {
        List<String> out = new ArrayList<>(hidden);
        Collections.sort(out);
        return out;
    }

    /** Fayl bor, lekin o'qilmadi (Keystore) — ro'yxat bo'sh ko'rinadi, o'zgartirish taqiqlanadi. */
    synchronized boolean loadFailed() { return loadFailed; }

    /** Bitta so'zni o'chiradi (yashirmaydi — yana yozilsa qayta o'rganiladi). Saqlash — save(). Fayl o'qilmagan bo'lsa — false. */
    synchronized boolean remove(String word) {
        if (loadFailed || word == null) return false;
        if (words.remove(key(word)) == null) return false;
        dirty++;
        return true;
    }

    /** Yashirilgan so'zni qaytaradi (yana taklif qilinadi). Saqlash — save(). Fayl o'qilmagan bo'lsa — false. */
    synchronized boolean unhide(String word) {
        if (loadFailed || word == null) return false;
        if (!hidden.remove(key(word))) return false;
        dirty++;
        return true;
    }

    /** Saqlanadigan matn (test uchun: o'chirilgan so'z faylga tushmasligini tekshirish). */
    synchronized String snapshotForTest() { return snapshot(); }
}
