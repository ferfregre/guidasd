package com.example.clickgui.render;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Сглаженные прямоугольники, текст и иконки. Всё растеризуется через Java2D ровно в пиксели экрана,
 * кэшируется текстурой и рисуется 1:1 — поэтому края и шрифты чёткие при любом разрешении.
 * Координаты на входе — пиксели оригинального макета (скриншота).
 */
public abstract class Painter {
    public float scale = 1, offX, offY;
    public int screenW, screenH;

    protected record Tex(Object handle, int w, int h) {}

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private final Map<String, Font> fonts = new HashMap<>();
    private final Map<String, Tex> cache = new LinkedHashMap<>(256, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Tex> e) {
            if (size() <= 700) return false;
            release(e.getValue().handle());
            return true;
        }
    };

    protected abstract Object upload(BufferedImage image);
    protected abstract void release(Object handle);
    protected abstract void pxFill(int x, int y, int w, int h, int argb);
    protected abstract void pxBlit(Tex tex, int x, int y, int u, int v, int w, int h, int argb);

    /** Вписать макет designW x designH в экран по центру. */
    public void fit(int fbW, int fbH, float designW, float designH, boolean center) {
        screenW = fbW;
        screenH = fbH;
        scale = Math.min(fbW / designW, fbH / designH);
        offX = center ? (fbW - designW * scale) / 2 : 0;
        offY = center ? (fbH - designH * scale) / 2 : 0;
    }

    public int X(float x) { return Math.round(offX + x * scale); }
    public int Y(float y) { return Math.round(offY + y * scale); }

    public void dim(int argb) { pxFill(0, 0, screenW, screenH, argb); }

    public void rect(float x, float y, float w, float h, float r, int argb) {
        rect(x, y, w, h, r, argb, true, true);
    }

    public void rect(float x, float y, float w, float h, float r, int argb, boolean top, boolean bottom) {
        int x0 = X(x), y0 = Y(y), x1 = X(x + w), y1 = Y(y + h);
        int pr = Math.max(0, Math.min(Math.round(r * scale), Math.min(x1 - x0, y1 - y0) / 2));
        int rt = top ? pr : 0, rb = bottom ? pr : 0;
        if (pr > 0) corners(shape("disc", pr, 0), x0, y0, x1, y1, pr, argb, top, bottom);
        fill(x0 + pr, y0, x1 - x0 - 2 * pr, rt, argb);
        fill(x0 + pr, y1 - rb, x1 - x0 - 2 * pr, rb, argb);
        fill(x0, y0 + rt, x1 - x0, y1 - y0 - rt - rb, argb);
    }

    public void outline(float x, float y, float w, float h, float r, int argb) {
        int x0 = X(x), y0 = Y(y), x1 = X(x + w), y1 = Y(y + h);
        int pr = Math.max(1, Math.round(r * scale)), t = Math.max(1, Math.round(scale));
        corners(shape("ring", pr, t), x0, y0, x1, y1, pr, argb, true, true);
        fill(x0 + pr, y0, x1 - x0 - 2 * pr, t, argb);
        fill(x0 + pr, y1 - t, x1 - x0 - 2 * pr, t, argb);
        fill(x0, y0 + pr, t, y1 - y0 - 2 * pr, argb);
        fill(x1 - t, y0 + pr, t, y1 - y0 - 2 * pr, argb);
    }

    /** Скругляет углы уже нарисованного квадрата (лицо игрока), закрашивая их цветом фона. */
    public void cutCorners(float x, float y, float w, float h, float r, int argb) {
        int pr = Math.max(1, Math.round(r * scale));
        corners(shape("inverse", pr, 0), X(x), Y(y), X(x + w), Y(y + h), pr, argb, true, true);
    }

    private void corners(Tex t, int x0, int y0, int x1, int y1, int r, int argb, boolean top, boolean bottom) {
        if (top) {
            pxBlit(t, x0, y0, 0, 0, r, r, argb);
            pxBlit(t, x1 - r, y0, r, 0, r, r, argb);
        }
        if (bottom) {
            pxBlit(t, x0, y1 - r, 0, r, r, r, argb);
            pxBlit(t, x1 - r, y1 - r, r, r, r, r, argb);
        }
    }

    private void fill(int x, int y, int w, int h, int argb) {
        if (w > 0 && h > 0) pxFill(x, y, w, h, argb);
    }

    private Tex shape(String kind, int r, int t) {
        return cached(kind + ':' + r + ':' + t, () -> {
            BufferedImage img = new BufferedImage(r * 2, r * 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = graphics(img);
            Ellipse2D disc = new Ellipse2D.Float(0, 0, r * 2, r * 2);
            Area area = new Area(disc);
            if (kind.equals("ring")) area.subtract(new Area(new Ellipse2D.Float(t, t, (r - t) * 2, (r - t) * 2)));
            if (kind.equals("inverse")) {
                area = new Area(new Rectangle2D.Float(0, 0, r * 2, r * 2));
                area.subtract(new Area(disc));
            }
            g.fill(area);
            g.dispose();
            return img;
        });
    }

    public void shadow(float x, float y, float w, float h, float r, float blur, int argb) {
        int pw = X(x + w) - X(x), ph = Y(y + h) - Y(y);
        int b = Math.max(1, Math.round(blur * scale)), pr = Math.round(r * scale);
        Tex tex = cached("shadow:" + pw + ':' + ph + ':' + pr + ':' + b, () -> {
            BufferedImage img = new BufferedImage(pw + 2 * b, ph + 2 * b, BufferedImage.TYPE_INT_ARGB);
            for (int j = 0; j < img.getHeight(); j++) {
                for (int i = 0; i < img.getWidth(); i++) {
                    float qx = Math.abs(i + 0.5f - b - pw / 2f) - (pw / 2f - pr);
                    float qy = Math.abs(j + 0.5f - b - ph / 2f) - (ph / 2f - pr);
                    float d = (float) Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - pr;
                    float a = d <= 0 ? 0 : Math.max(0, 1 - d / b);
                    img.setRGB(i, j, ((int) (a * a * 255) << 24) | 0xFFFFFF);
                }
            }
            return img;
        });
        pxBlit(tex, X(x) - b, Y(y) - b, 0, 0, tex.w(), tex.h(), argb);
    }

    public float textWidth(String s, String face, float size) {
        return (float) font(s, face).deriveFont(size).getStringBounds(s, FRC).getWidth();
    }

    /** x — левый край, cy — вертикальный центр заглавных букв. */
    public void text(String s, String face, float size, float x, float cy, int argb) {
        if (s.isEmpty()) return;
        float px = size * scale;
        int baseline = Math.round(px * 1.15f);
        Tex tex = cached("text:" + face + ':' + px + ':' + s, () -> {
            Font f = font(s, face).deriveFont(px);
            int w = (int) Math.ceil(f.getStringBounds(s, FRC).getWidth()) + 4;
            BufferedImage img = new BufferedImage(w, (int) Math.ceil(px * 1.6f), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = graphics(img);
            g.setFont(f);
            g.drawString(s, 2f, (float) baseline);
            g.dispose();
            return img;
        });
        int top = Math.round(offY + cy * scale + px * 0.36f) - baseline;
        pxBlit(tex, X(x) - 2, top, 0, 0, tex.w(), tex.h(), argb);
    }

    public void icon(String name, float cx, float cy, float size, int argb) {
        int px = Math.max(1, Math.round(size * scale));
        Tex tex = cached("icon:" + name + ':' + px, () -> {
            try (InputStream in = resource("icons/" + name + ".png")) {
                BufferedImage img = ImageIO.read(in);
                while (img.getWidth() / 2 >= px) img = resize(img, img.getWidth() / 2);
                return resize(img, px);
            } catch (Exception e) {
                throw new IllegalStateException("Нет иконки " + name, e);
            }
        });
        pxBlit(tex, X(cx) - px / 2, Y(cy) - px / 2, 0, 0, px, px, argb);
    }

    private Tex cached(String key, Supplier<BufferedImage> maker) {
        Tex tex = cache.get(key);
        if (tex == null) {
            BufferedImage img = maker.get();
            tex = new Tex(upload(img), img.getWidth(), img.getHeight());
            cache.put(key, tex);
        }
        return tex;
    }

    /** Poppins без кириллицы, поэтому для русских строк берётся Inter. */
    private Font font(String s, String face) {
        Font f = load(face);
        return f.canDisplayUpTo(s) == -1 ? f : load("inter");
    }

    private Font load(String face) {
        return fonts.computeIfAbsent(face, n -> {
            try (InputStream in = resource("font/" + n + ".ttf")) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            } catch (Exception e) {
                throw new IllegalStateException("Нет шрифта " + n, e);
            }
        });
    }

    private static InputStream resource(String path) {
        return Painter.class.getResourceAsStream("/assets/clickgui/" + path);
    }

    private static BufferedImage resize(BufferedImage src, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(out);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, size, size, null);
        g.dispose();
        return out;
    }

    private static Graphics2D graphics(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Color.WHITE);
        return g;
    }
}
