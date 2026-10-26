package uz.yangialifbo.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

/**
 * Klaviatura ustidagi shaffof qatlam: bosilgan harf ko'rinishi va uzoq bosish variantlari oynasi.
 * Takliflar qatori ustiga ham chiqa olishi uchun alohida View (KeyboardView o'z chegarasidan tashqariga chiza olmaydi).
 * Bosishlarni qabul qilmaydi — ular ostidagi View'larga o'tadi.
 */
final class KeyPopupView extends View {
    private final float dp;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private Theme theme;
    private float labelScale = 1f;          // klaviatura o'lchami (KeySize.labelScale) — harf chegarasi shunga mos

    private String preview;                 // bosilgan harf (null — ko'rinmaydi)
    private final RectF previewRect = new RectF();

    private String[] more;                  // variantlar oynasi (null — yopiq)
    private final RectF moreRect = new RectF();
    private float cellW;
    private int selected;

    KeyPopupView(Context ctx) {
        super(ctx);
        dp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1, ctx.getResources().getDisplayMetrics());
        text.setTextAlign(Paint.Align.CENTER);
        setWillNotDraw(false);
    }

    /**
     * Qatlam klaviatura oynasini kattalashtirmasligi kerak: FrameLayout avval "qancha kerak?" deb so'raganda — 0,
     * keyin klaviatura balandligini aniq (EXACTLY) berganda — shuncha.
     */
    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int h = MeasureSpec.getMode(hSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(hSpec) : 0;
        setMeasuredDimension(MeasureSpec.getSize(wSpec), h);
    }

    void setTheme(Theme t) { theme = t; invalidate(); }
    void setLabelScale(float s) { labelScale = s; invalidate(); }

    void showPreview(String label, float l, float t, float r, float b) {
        preview = label;
        previewRect.set(l, Math.max(0, t), r, b);
        invalidate();
    }

    void hidePreview() {
        if (preview != null) { preview = null; invalidate(); }
    }

    /** Variantlar oynasi: chap chekka, yuqori, katak kengligi va balandligi. */
    void showMore(String[] items, float left, float top, float cell, float height, int sel) {
        more = items;
        cellW = cell;
        selected = sel;
        preview = null;
        float w = cell * items.length;
        left = Math.max(2 * dp, Math.min(left, getWidth() - w - 2 * dp));
        moreRect.set(left, Math.max(0, top), left + w, Math.max(0, top) + height);
        invalidate();
    }

    boolean moreShown() { return more != null; }

    /** Barmoq x koordinatasi bo'yicha tanlangan variant. */
    int selectAt(float x) {
        if (more == null) return -1;
        int i = (int) Math.floor((x - moreRect.left) / cellW);
        i = Math.max(0, Math.min(more.length - 1, i));
        if (i != selected) { selected = i; invalidate(); }
        return i;
    }

    String selectedText() { return more == null ? null : more[selected]; }

    void hideMore() {
        if (more != null) { more = null; invalidate(); }
    }

    @Override
    protected void onDraw(Canvas c) {
        if (theme == null) return;
        float radius = 8 * dp;
        if (preview != null) {
            bubble(c, previewRect, radius);
            text.setColor(theme.text);
            text.setTextSize(Math.min(previewRect.height() * 0.55f, 30 * dp * labelScale));
            float cy = previewRect.centerY() - (text.descent() + text.ascent()) / 2;
            c.drawText(preview, previewRect.centerX(), cy, text);
        }
        if (more != null) {
            bubble(c, moreRect, radius);
            text.setTextSize(Math.min(moreRect.height() * 0.45f, 24 * dp * labelScale));
            float cy = moreRect.centerY() - (text.descent() + text.ascent()) / 2;
            for (int i = 0; i < more.length; i++) {
                float l = moreRect.left + i * cellW;
                if (i == selected) {
                    rect.set(l + 3 * dp, moreRect.top + 3 * dp, l + cellW - 3 * dp, moreRect.bottom - 3 * dp);
                    fill.setColor(theme.accent);
                    c.drawRoundRect(rect, radius - 2 * dp, radius - 2 * dp, fill);
                    text.setColor(theme.onAccent);
                } else text.setColor(theme.text);
                c.drawText(more[i], l + cellW / 2, cy, text);
            }
        }
    }

    private void bubble(Canvas c, RectF r, float radius) {
        rect.set(r.left, r.top + 1.5f * dp, r.right, r.bottom + 1.5f * dp);
        fill.setColor(theme.shadow);
        c.drawRoundRect(rect, radius, radius, fill);
        fill.setColor(theme.popup);
        c.drawRoundRect(r, radius, radius, fill);
        // Chegara chizig'i — oq oyna oq tugmalar ustida ajralib tursin
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(dp);
        fill.setColor(theme.divider);
        c.drawRoundRect(r, radius, radius, fill);
        fill.setStyle(Paint.Style.FILL);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) { return false; }
}
