package uz.yangialifbo.keyboard;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.textservice.SpellCheckerService;
import android.view.textservice.SentenceSuggestionsInfo;
import android.view.textservice.SuggestionsInfo;
import android.view.textservice.TextInfo;

/**
 * Butun tizim uchun imlo tekshiruvi (Telegram, Word… — boshqa klaviatura bilan yozilganda ham): xato so'z tagiga qizil chiziq
 * va bosilganda to'g'ri variantlar. Qoidalar — SpellLogic (konservativ), paketlar — PackStore (klaviatura bilan umumiy;
 * klaviatura yuklanmagan bo'lsa yengil paket o'zi yuklanadi).
 *
 * MAXFIYLIK (D-032): bu yerga BOSHQA ilovalarning matni keladi. U hech qayerga yozilmaydi, log qilinmaydi, shaxsiy
 * so'zlarga o'rgatilmaydi — faqat o'qib, javob qaytariladi. Session'da matn saqlanadigan maydon yo'q. Shaxsiy so'zlar
 * ("to'g'ri" deb qabul qilish uchun) faqat o'qiladi va faqat Keystore ishlayotgan bo'lsa. Tarmoq yo'q (ruxsat yo'q).
 */
public final class UzSpellCheckerService extends SpellCheckerService {

    private final Handler main = new Handler(Looper.getMainLooper());

    /** Yengil paket 2 daqiqa ishlatilmasa xotiradan tushadi; ishlatilgan bo'lsa — yana kutiladi. */
    private final Runnable release = new Runnable() {
        @Override public void run() {
            PackStore s = PackStore.INSTANCE;
            s.release(SystemClock.uptimeMillis());
            if (s.hasLight()) main.postDelayed(this, PackStore.LIGHT_TTL_MS);
        }
    };

    /** Lug'atlar ilova ichidan (assets) o'qiladi — tarmoq yo'q. */
    private final LanguagePack.Opener assets = new LanguagePack.Opener() {
        @Override public java.io.InputStream open(String name) throws java.io.IOException { return getAssets().open(name); }
    };

    @Override
    public Session createSession() { return new UzSession(); }

    @Override
    public void onDestroy() {
        main.removeCallbacks(release);
        PackStore.INSTANCE.release(Long.MAX_VALUE / 2);   // yengil paket darhol bo'shaydi (klaviaturaniki qoladi)
        super.onDestroy();
    }

    /**
     * Tizim tili → sessiya tili (uz, ru, en). Qaysi lug'atda tekshirish — so'z yozuvi bo'yicha (SpellLogic.route): ruscha
     * telefonda ham lotin so'z o'zbek lug'atida. Boshqa tizim tili — tekshirilmaydi (nemischa so'zlar yolg'on xato bo'lmasin).
     */
    static Lang langFor(String locale) {
        String l = locale == null ? "" : locale.toLowerCase(java.util.Locale.ROOT);
        if (l.startsWith("uz")) return Lang.UZ;            // uz_Cyrl ham: o'zbek sessiyasida kirill so'z tekshirilmaydi
        if (l.startsWith("ru")) return Lang.RU;
        if (l.startsWith("en")) return Lang.EN;
        return null;
    }

    private final class UzSession extends Session {
        private Lang lang;                    // sessiya tili; null — bu tilni tekshirmaymiz (hech narsa belgilanmaydi)
        private boolean personalOn;           // shaxsiy so'zlar ishlatiladimi (faqat o'qish)
        private final java.util.Map<Lang, SpellLogic.Known> personal = new java.util.HashMap<>();

        @Override
        public void onCreate() {
            lang = langFor(getLocale());
            // Shaxsiy so'zlar faqat "eslab qolish" yoqiq va Keystore ishlasa: boshqa ilova "bu so'z shaxsiy lug'atdami" degan
            // ha/yo'q signalini ko'ra oladi (so'zlarning o'zi hech qachon qaytmaydi) — foydalanuvchi o'chirsa, bu ham yo'q (D-032)
            personalOn = lang != null && Settings.prefs(UzSpellCheckerService.this).getBoolean(Settings.LEARN, true)
                    && KeystoreCodec.status() == 0;
        }

        /** Shu tilning shaxsiy so'zlari (faqat count o'qiladi); kerak bo'lganda bir marta ochiladi. */
        private synchronized SpellLogic.Known personalFor(Lang l) {
            // "Eslab qolish" ochiq sessiya davomida o'chirilsa ham darhol to'xtaydi (SharedPreferences xotirada — arzon)
            if (!personalOn || !Settings.prefs(UzSpellCheckerService.this).getBoolean(Settings.LEARN, true)) return null;
            SpellLogic.Known k = personal.get(l);
            if (k == null) {
                final PersonalWords pw = PersonalWords.get(getNoBackupFilesDir(), KeystoreCodec.get(), l.personalSuffix);
                k = new SpellLogic.Known() {
                    @Override public boolean contains(String key) { return pw.count(key) >= PersonalWords.MIN_COUNT; }
                };
                personal.put(l, k);
            }
            return k;
        }

        private SpellLogic.Result check(String word) { return check(word, false, true); }

        /** So'z yozuviga qarab tegishli paket(lar)da tekshiriladi (SpellLogic.route). */
        private SpellLogic.Result check(String word, boolean hyphen, boolean sentenceStart) {
            if (lang == null) return SpellLogic.OK;
            Lang[] langs = SpellLogic.route(lang, word);
            if (langs.length == 0) return SpellLogic.OK;
            LanguagePack[] packs = new LanguagePack[langs.length];
            SpellLogic.Known[] known = new SpellLogic.Known[langs.length];
            boolean[] flag = new boolean[langs.length];
            boolean light = false;
            for (int i = 0; i < langs.length; i++) {
                packs[i] = PackStore.INSTANCE.forSpell(langs[i], assets, SystemClock.uptimeMillis());
                known[i] = personalFor(langs[i]);
                flag[i] = SpellLogic.mayFlag(lang, langs[i]);
                light |= packs[i].light;
            }
            if (light) { main.removeCallbacks(release); main.postDelayed(release, PackStore.LIGHT_TTL_MS + 1000); }
            return SpellLogic.checkAll(word, packs, known, flag, hyphen, sentenceStart);
        }

        private SuggestionsInfo info(SpellLogic.Result r, int limit, int cookie, int seq) {
            if (!r.typo) return new SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY, new String[0], cookie, seq);
            int n = limit > 0 ? Math.min(limit, r.suggestions.length) : r.suggestions.length;
            String[] s = new String[n];
            System.arraycopy(r.suggestions, 0, s, 0, n);
            return new SuggestionsInfo(SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO
                    | SuggestionsInfo.RESULT_ATTR_HAS_RECOMMENDED_SUGGESTIONS, s, cookie, seq);
        }

        @Override
        public SuggestionsInfo onGetSuggestions(TextInfo ti, int limit) {
            return info(check(ti.getText()), limit, ti.getCookie(), ti.getSequence());
        }

        /** Gap(lar): so'zlarga ajratiladi (SpellLogic.tokens); javobda faqat xato so'zlar — matnning qolgani qaytarilmaydi. */
        @Override
        public SentenceSuggestionsInfo[] onGetSentenceSuggestionsMultiple(TextInfo[] tis, int limit) {
            SentenceSuggestionsInfo[] out = new SentenceSuggestionsInfo[tis.length];
            for (int i = 0; i < tis.length; i++) {
                String text = tis[i].getText();
                int[][] tok = SpellLogic.tokens(text);
                java.util.List<SuggestionsInfo> infos = new java.util.ArrayList<>();
                java.util.List<int[]> spans = new java.util.ArrayList<>();
                for (int[] t : tok) {
                    SpellLogic.Result r = check(text.substring(t[0], t[0] + t[1]),
                            SpellLogic.hyphenated(text, t[0], t[1]), SpellLogic.sentenceStart(text, t[0]));
                    if (!r.typo) continue;
                    infos.add(info(r, limit, tis[i].getCookie(), tis[i].getSequence()));
                    spans.add(t);
                }
                int[] offs = new int[spans.size()], lens = new int[spans.size()];
                for (int k = 0; k < offs.length; k++) { offs[k] = spans.get(k)[0]; lens[k] = spans.get(k)[1]; }
                out[i] = new SentenceSuggestionsInfo(infos.toArray(new SuggestionsInfo[0]), offs, lens);
            }
            return out;
        }
    }
}
