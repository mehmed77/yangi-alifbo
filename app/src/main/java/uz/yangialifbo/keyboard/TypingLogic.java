package uz.yangialifbo.keyboard;

/**
 * Yozish mantig'i: harf qo'shish, avtomatik almashtirish va Backspace bilan bekor qilish.
 * Android'ga bog'liq emas (Editor interfeysi orqali ishlaydi), shuning uchun alohida test qilinadi.
 *
 * Maxfiylik: kursordan oldingi faqat 1 ta belgini o'qiydi va hech narsani saqlamaydi.
 */
public final class TypingLogic {

    /** Matn maydoni bilan ishlash (Android'da InputConnection o'rami). */
    public interface Editor {
        CharSequence textBeforeCursor(int n);
        boolean hasSelection();
        void deleteBefore(int n);
        void commit(CharSequence s);
        void deleteKey();               // oddiy Backspace (tanlangan matn, emoji va h.k. to'g'ri o'chadi)
    }

    /** Kursor pozitsiyasi noma'lum bo'lsa — shu vaqt ichidagi xabarlar "bizniki" hisoblanadi. */
    static final long OWN_UPDATE_WINDOW_MS = 400;

    public boolean convert = true;        // avtomatik almashtirish yoqilganmi (maydon turiga qarab)
    public boolean backspaceUndo = true;  // sozlama

    private String undoOrig;              // bekor qilinganda qaytariladigan asl 2 belgi
    private char undoRes;                 // biz yozgan yangi harf
    private long undoTime;
    private int undoPos = -1;             // almashtirishdan keyin kursor qayerda bo'lishi kerak

    public void reset() { undoOrig = null; }

    /** @param cursorBefore kursor pozitsiyasi (noma'lum bo'lsa -1) */
    public void type(Editor ed, char ch, long now, int cursorBefore) {
        undoOrig = null;
        if (convert && !ed.hasSelection()) {
            CharSequence b = ed.textBeforeCursor(1);
            if (b != null && b.length() == 1) {
                char r = Engine.combine(b.charAt(0), ch);
                if (r != 0) {
                    ed.deleteBefore(1);
                    ed.commit(String.valueOf(r));
                    undoOrig = "" + b.charAt(0) + ch;
                    undoRes = r;
                    undoTime = now;
                    undoPos = cursorBefore;   // 1 ta o'chirib 1 ta yozdik — kursor joyida qoladi
                    return;
                }
            }
        }
        ed.commit(String.valueOf(ch));
    }

    /** Matn qo'shish (tugmadan bir nechta belgi, masalan smaylik yoki "ʼ") — almashtirishsiz. */
    public void typeText(Editor ed, CharSequence s) {
        undoOrig = null;
        ed.commit(s);
    }

    public void backspace(Editor ed) {
        if (backspaceUndo && undoOrig != null && !ed.hasSelection()) {
            CharSequence b = ed.textBeforeCursor(1);
            if (b != null && b.length() == 1 && b.charAt(0) == undoRes) {
                ed.deleteBefore(1);
                ed.commit(undoOrig);
                undoOrig = null;
                return;
            }
        }
        undoOrig = null;
        ed.deleteKey();
    }

    /** Kursor/tanlov o'zgardi. Foydalanuvchi kursorni ko'chirgan bo'lsa — bekor qilish imkoni yo'qoladi. */
    public void onSelectionChanged(long now, int selStart, int selEnd) {
        if (undoOrig == null) return;
        if (selStart != selEnd) { undoOrig = null; return; }
        if (undoPos < 0) {
            // Pozitsiya noma'lum edi: birinchi tez kelgan xabarni asos qilib olamiz
            if (now - undoTime <= OWN_UPDATE_WINDOW_MS) undoPos = selEnd; else undoOrig = null;
            return;
        }
        if (selEnd == undoPos) return;                        // tahririmiz kutilgan joyda
        if (selEnd == undoPos + 1) { undoPos = selEnd; return; } // eski (kechikkan) pozitsiya tuzatildi
        if (selEnd == undoPos - 1 && now - undoTime <= OWN_UPDATE_WINDOW_MS) return; // o'chirish va yozish orasidagi oraliq xabar
        undoOrig = null;                                      // foydalanuvchi kursorni ko'chirdi
    }

    public boolean canUndo() { return undoOrig != null; }
}
