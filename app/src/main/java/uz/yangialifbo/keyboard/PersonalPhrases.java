package uz.yangialifbo.keyboard;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Foydalanuvchining ko'p yozadigan iboralari: "qaysi so'zdan keyin qaysi so'zni yozadi".
 * Saqlanadi: bigram (so'z1 → so'z2) va trigram (so'z1 so'z2 → so'z3) va ularning soni.
 * To'liq gaplar, vaqt, ilova nomi saqlanmaydi.
 *
 * Fayl shifrlangan (KeystoreCodec), "no_backup" papkasida — zaxiraga ham, boshqa telefonga ham chiqmaydi.
 */
public final class PersonalPhrases {

    static final int MAX_ENTRIES = 20000;
    /** Ibora kamida shuncha marta yozilgandan keyin taklif qilinadi (bir martalik gaplar emas, odatiy iboralar). */
    static final int MIN_COUNT = 2;

    static final class Next { int count; long last; }

    // kontekst ("<s>", "so'z" yoki "so'z1 so'z2") -> keyingi so'z -> soni
    private final HashMap<String, HashMap<String, Next>> map = new HashMap<>();
    private int entries;
    private long clock;
    private int dirty;
    private File file;
    String suffix = "";            // qaysi tilniki (Lang.personalSuffix)
    private SecureFile.Codec codec = SecureFile.PLAIN;
    private boolean loadFailed;
    private int generation;

    private static final java.util.HashMap<String, PersonalPhrases> instances = new java.util.HashMap<>();

    /** O'zbek lotin (1.0.x bilan bir xil fayl). */
    public static PersonalPhrases get(File dir, SecureFile.Codec codec) { return get(dir, codec, ""); }

    /** Har til uchun alohida shifrlangan fayl: "" — shaxsiy_iboralar.dat, "ru" — shaxsiy_iboralar_ru.dat. */
    public static synchronized PersonalPhrases get(File dir, SecureFile.Codec codec, String suffix) {
        PersonalPhrases instance = instances.get(suffix);
        if (instance == null) {
            instance = new PersonalPhrases();
            instances.put(suffix, instance);
            instance.suffix = suffix;
            instance.codec = codec;
            instance.file = new File(dir, suffix.isEmpty() ? "shaxsiy_iboralar.dat" : "shaxsiy_iboralar_" + suffix + ".dat");
            instance.load();
        }
        return instance;
    }

    static PersonalPhrases inMemory() { return new PersonalPhrases(); }

    /**
     * So'zni kontekst bilan o'rganadi.
     * @param prev2 ikki oldingi so'z (yo'q bo'lsa null)
     * @param prev1 oldingi so'z yoki "<s>" (gap boshi)
     * @param word  yozilgan so'z (kalit shaklida: kichik harf)
     */
    public synchronized void learn(String prev2, String prev1, String word) {
        if (prev1 == null || word == null || word.isEmpty()) return;
        add(prev1, word);
        if (prev2 != null) add(prev2 + " " + prev1, word);
        if (entries > MAX_ENTRIES) evict();
        dirty++;
    }

    private void add(String ctx, String word) {
        HashMap<String, Next> m = map.get(ctx);
        if (m == null) { m = new HashMap<>(); map.put(ctx, m); }
        Next n = m.get(word);
        if (n == null) { n = new Next(); m.put(word, n); entries++; }
        n.count++;
        n.last = ++clock;
    }

    /** Hajm oshsa: avval bir marta yozilgan eng eski iboralar o'chiriladi. */
    private void evict() {
        final List<long[]> all = new ArrayList<>();   // [count, last]
        for (HashMap<String, Next> m : map.values()) for (Next n : m.values()) all.add(new long[]{n.count, n.last});
        Collections.sort(all, new Comparator<long[]>() {
            @Override public int compare(long[] a, long[] b) { return a[0] != b[0] ? Long.compare(a[0], b[0]) : Long.compare(a[1], b[1]); }
        });
        long[] cut = all.get(Math.min(all.size() - 1, all.size() / 5));   // eng kam qadrli 20%
        for (Iterator<Map.Entry<String, HashMap<String, Next>>> it = map.entrySet().iterator(); it.hasNext(); ) {
            HashMap<String, Next> m = it.next().getValue();
            for (Iterator<Map.Entry<String, Next>> j = m.entrySet().iterator(); j.hasNext(); ) {
                Next n = j.next().getValue();
                if (n.count < cut[0] || (n.count == cut[0] && n.last <= cut[1])) { j.remove(); entries--; }
            }
            if (m.isEmpty()) it.remove();
        }
    }

    /** Kontekstdan keyin foydalanuvchi ko'p yozgan so'zlar (kamida MIN_COUNT marta), ko'pdan kamga. */
    public synchronized List<String> next(String ctx) {
        List<String> out = new ArrayList<>();
        HashMap<String, Next> m = map.get(ctx);
        if (m == null) return out;
        List<Map.Entry<String, Next>> es = new ArrayList<>();
        for (Map.Entry<String, Next> e : m.entrySet()) if (e.getValue().count >= MIN_COUNT) es.add(e);
        Collections.sort(es, new Comparator<Map.Entry<String, Next>>() {
            @Override public int compare(Map.Entry<String, Next> a, Map.Entry<String, Next> b) {
                Next x = a.getValue(), y = b.getValue();
                return x.count != y.count ? y.count - x.count : Long.compare(y.last, x.last);
            }
        });
        for (Map.Entry<String, Next> e : es) out.add(e.getKey());
        return out;
    }

    /** "kontekst → so'z" necha marta yozilgan (yo'q bo'lsa 0). */
    public synchronized int count(String ctx, String word) {
        HashMap<String, Next> m = map.get(ctx);
        Next n = m == null ? null : m.get(word);
        return n == null ? 0 : n.count;
    }

    /** Kontekstdan keyin yozilgan barcha so'zlar soni (bir martaliklar ham) — shaxsiy n-gram maxraji. */
    public synchronized int total(String ctx) {
        HashMap<String, Next> m = map.get(ctx);
        if (m == null) return 0;
        int t = 0;
        for (Next n : m.values()) t += n.count;
        return t;
    }

    /** Oxirgi marta yozilgan payt (tartib raqami, vaqt emas; yo'q bo'lsa 0) — yaqinda ishlatilganlik (ContextRanker). */
    public synchronized long last(String ctx, String word) {
        HashMap<String, Next> m = map.get(ctx);
        Next n = m == null ? null : m.get(word);
        return n == null ? 0 : n.last;
    }

    /** Hozirgi tartib raqami (har iborada +1). */
    public synchronized long clock() { return clock; }

    /** So'z yashirilganda — u ishtirok etgan barcha iboralar ham o'chiriladi. */
    public synchronized void forget(String word) {
        for (Iterator<Map.Entry<String, HashMap<String, Next>>> it = map.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, HashMap<String, Next>> e = it.next();
            String ctx = e.getKey();
            if (ctx.equals(word) || ctx.startsWith(word + " ") || ctx.endsWith(" " + word)) {
                entries -= e.getValue().size(); it.remove(); continue;
            }
            if (e.getValue().remove(word) != null) entries--;
            if (e.getValue().isEmpty()) it.remove();
        }
        dirty++;
    }

    public synchronized int size() { return entries; }

    public void clear() {
        synchronized (this) {
            map.clear();
            entries = 0;
            clock = 0;
            dirty = 0;
            generation++;
            loadFailed = false;
        }
        SecureFile.flush();                       // qulfsiz kutamiz — fon oqimi ham shu qulfni oladi
        synchronized (this) { SecureFile.delete(file); }
    }

    public synchronized int generation() { return generation; }

    public synchronized void saveIfDirty(int threshold) { if (dirty >= threshold) save(); }

    /** Fon oqimida saqlaydi (shifrlash UI'ni sekinlashtirmaydi). */
    public synchronized void save() {
        if (file == null || dirty == 0 || loadFailed) return;
        StringBuilder sb = new StringBuilder(entries * 24);
        sb.append("v1\t").append(clock).append('\n');
        for (Map.Entry<String, HashMap<String, Next>> e : map.entrySet())
            for (Map.Entry<String, Next> n : e.getValue().entrySet())
                sb.append(e.getKey()).append('\t').append(n.getKey()).append('\t')
                  .append(n.getValue().count).append('\t').append(n.getValue().last).append('\n');
        final int gen = generation;
        dirty = 0;
        SecureFile.writeAsync(file, sb.toString(), codec, new SecureFile.Done() {
            @Override public void done(boolean ok) { if (!ok) synchronized (PersonalPhrases.this) { if (gen == generation) dirty++; } }
        });
    }

    private void load() {
        String text = SecureFile.read(file, codec);
        if (text == null) { loadFailed = file != null && file.exists(); return; }
        loadFailed = false;
        try {
            for (String line : text.split("\n")) {
                String[] f = line.split("\t");
                if (f[0].equals("v1") && f.length > 1) { clock = Long.parseLong(f[1]); continue; }
                if (f.length < 4) continue;
                HashMap<String, Next> m = map.get(f[0]);
                if (m == null) { m = new HashMap<>(); map.put(f[0], m); }
                Next n = new Next();
                n.count = Integer.parseInt(f[2]);
                n.last = Long.parseLong(f[3]);
                if (m.put(f[1], n) == null) entries++;
            }
        } catch (Exception ex) {
            map.clear();
            entries = 0;
        }
    }

    // test uchun
    void setFile(File f) { file = f; }
    void setCodec(SecureFile.Codec c) { codec = c; }
    void reload() { map.clear(); entries = 0; load(); }

    // ---------- "Klaviatura nimani biladi" (1.8.0 F3, LearnedList): faqat ekranda ko'rsatish va bittalab o'chirish ----------
    /** Ko'rsatish uchun nusxa: kontekst ("<s>", "so'z" yoki "so'z1 so'z2"), keyingi so'z, soni. */
    static final class Item {
        final String ctx, word;
        final int count;
        Item(String ctx, String word, int count) { this.ctx = ctx; this.word = word; this.count = count; }
    }

    /** Iboralar nusxasi — soni bo'yicha kamayib (teng sonda alifbo), ko'pi bilan max ta. */
    synchronized List<Item> items(int max) {
        List<Item> out = new ArrayList<>(entries);
        for (Map.Entry<String, HashMap<String, Next>> e : map.entrySet())
            for (Map.Entry<String, Next> n : e.getValue().entrySet()) out.add(new Item(e.getKey(), n.getKey(), n.getValue().count));
        Collections.sort(out, new Comparator<Item>() {
            @Override public int compare(Item a, Item b) {
                if (a.count != b.count) return b.count - a.count;
                int c = a.ctx.compareTo(b.ctx);
                return c != 0 ? c : a.word.compareTo(b.word);
            }
        });
        return out.size() > max ? new ArrayList<>(out.subList(0, Math.max(0, max))) : out;
    }

    /** Fayl bor, lekin o'qilmadi (Keystore) — o'zgartirish taqiqlanadi. */
    synchronized boolean loadFailed() { return loadFailed; }

    /** Bitta iborani o'chiradi; bo'sh qolgan kontekst ham o'chadi. Saqlash — save(). Fayl o'qilmagan bo'lsa — false. */
    synchronized boolean remove(String ctx, String word) {
        if (loadFailed || ctx == null || word == null) return false;
        HashMap<String, Next> m = map.get(ctx);
        if (m == null || m.remove(word) == null) return false;
        entries--;
        if (m.isEmpty()) map.remove(ctx);
        dirty++;
        return true;
    }

    /** Kontekstlar soni (test uchun: bo'sh kontekst o'chganini tekshirish). */
    synchronized int contexts() { return map.size(); }
}
