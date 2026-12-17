import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Play Market grafikasi (D-061): ikona 512×512 va reklama banneri 1024×500.
 * Ilova ikonkasi bilan bir xil: moviy #1565C0 fon, oq "Ş". Play ikonka burchaklarini o'zi yumaloqlaydi —
 * shuning uchun 512 ikona to'liq kvadrat. Faqat JDK (AWT), ilovaga kirmaydi.
 *
 * Ishlatish: java tools/PlayGraphics.java play
 */
public class PlayGraphics {
    static final Color BLUE = new Color(0x1565C0);
    static final Color BLUE_DARK = new Color(0x0D47A1);

    public static void main(String[] args) throws Exception {
        File dir = new File(args.length > 0 ? args[0] : "play");
        dir.mkdirs();
        ImageIO.write(icon(512), "png", new File(dir, "icon-512.png"));
        ImageIO.write(feature(), "png", new File(dir, "feature-1024x500.png"));
        System.out.println("OK: " + dir.getPath() + "/icon-512.png, feature-1024x500.png");
    }

    static Graphics2D g(BufferedImage im) {
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g;
    }

    /** Ş va boshqa harflar uchun shrift: Segoe UI (Windows), bo'lmasa SansSerif. */
    static Font font(int style, float size) {
        Font f = new Font("Segoe UI", style, 10);
        if (!f.getFamily().equals("Segoe UI") || f.canDisplayUpTo("ŞşÇçÖöĞğ→·") >= 0) f = new Font(Font.SANS_SERIF, style, 10);
        return f.deriveFont(size);
    }

    /** Matnni (cx, cy) markazga — ko'rinadigan chegarasi bo'yicha (shrift qatori emas). */
    static void center(Graphics2D g, String s, double cx, double cy) {
        java.awt.geom.Rectangle2D b = g.getFont().createGlyphVector(g.getFontRenderContext(), s).getVisualBounds();
        g.drawString(s, (float) (cx - b.getCenterX()), (float) (cy - b.getCenterY()));
    }

    static BufferedImage icon(int n) {
        BufferedImage im = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = g(im);
        g.setColor(BLUE);
        g.fillRect(0, 0, n, n);
        g.setColor(Color.WHITE);
        g.setFont(font(Font.BOLD, n * 0.62f));
        center(g, "Ş", n / 2.0, n / 2.0);
        g.dispose();
        return im;
    }

    static BufferedImage feature() {
        int w = 1024, h = 500;
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = g(im);
        g.setPaint(new GradientPaint(0, 0, BLUE, w, h, BLUE_DARK));
        g.fillRect(0, 0, w, h);

        // Chap: nom va qoidalar
        g.setColor(Color.WHITE);
        g.setFont(font(Font.BOLD, 72f));
        g.drawString("Yangi Alifbo", 64, 190);
        g.setFont(font(Font.PLAIN, 34f));
        g.drawString("sh → ş   ch → ç   o' → ö   g' → ğ", 66, 262);
        g.setColor(new Color(255, 255, 255, 200));
        g.setFont(font(Font.PLAIN, 28f));
        g.drawString("Internetsiz · ruxsatsiz · 4 til", 66, 330);

        // O'ng: to'rtta tugma 2×2
        String[] keys = {"ş", "ç", "ö", "ğ"};
        int size = 118, gap = 22, x0 = w - 64 - 2 * size - gap, y0 = (h - 2 * size - gap) / 2;
        for (int i = 0; i < 4; i++) {
            int x = x0 + (i % 2) * (size + gap), y = y0 + (i / 2) * (size + gap);
            g.setColor(new Color(0, 0, 0, 60));
            g.fill(new RoundRectangle2D.Float(x + 3, y + 6, size, size, 28, 28));
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Float(x, y, size, size, 28, 28));
            g.setColor(BLUE);
            g.setFont(font(Font.BOLD, 76f));
            center(g, keys[i], x + size / 2.0, y + size / 2.0);
        }
        g.dispose();
        return im;
    }
}
