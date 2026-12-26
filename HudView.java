package com.example.clickgui.gui;

import com.example.clickgui.render.Painter;

import java.util.List;
import java.util.Locale;

/** Разметка HUD по макету 1672x940. */
public final class HudView {
    public static final int WIDTH = 1672, HEIGHT = 940;

    private static final int CARD = 0xD20E0F13, WHITE = 0xFFF1F2F4, GRAY = 0xFF8A8C93;
    private static final int ACCENT = 0xFF8494DE, RED = 0xFFD35457, VALUE = 0xFFAFB2BA;

    /** Картинка из игры (предмет, эффект, лицо). Координаты — в пикселях экрана. */
    public interface Sprite { void draw(int x, int y, int size); }

    public record Bind(String name, String key) {}
    public record Cooldown(String name, float seconds, Sprite icon) {}
    public record Target(String name, float health, float maxHealth, Sprite face, List<Sprite> items) {}
    public record Effect(String name, int ticks, float fraction, boolean harmful, Sprite icon) {}
    public record Data(int fps, int ping, List<Bind> binds, List<Cooldown> cooldowns, Target target,
                       List<Effect> effects) {}

    private record Line(String name, String value, Sprite icon) {}

    public static void render(Painter p, Data d) {
        float bottom = 51;
        bottom = list(p, "keyboard_command_key", "hot keys",
                d.binds().stream().map(b -> new Line(b.name(), b.key(), null)).toList(), bottom);
        bottom = list(p, "history", "cooldowns", d.cooldowns().stream()
                .map(c -> new Line(c.name(), String.format(Locale.ROOT, "%.1fs", c.seconds()), c.icon())).toList(), bottom);

        if (d.target() != null) target(p, d.target(), Math.max(474, bottom + 64));
        effects(p, d.effects());
        badges(p, d.fps(), d.ping());
    }

    /** @return нижняя граница списка. */
    private static float list(Painter p, String icon, String title, List<Line> lines, float previousBottom) {
        if (lines.isEmpty()) return previousBottom;
        float top = previousBottom + 34, x = 28;
        float name = 0, value = 0;
        for (Line l : lines) {
            name = Math.max(name, p.textWidth(l.name(), "inter", 18));
            value = Math.max(value, p.textWidth(l.value(), "inter", 18));
        }
        float w = 44 + name + 28 + value + 11;

        card(p, x, top, w, 34, 12);
        p.icon(icon, 50, top + 17, 22, ACCENT);
        p.rect(65, top + 9, 1, 16, 0, 0x30FFFFFF);
        p.text(title, "inter", 18, 72, top + 17, WHITE);

        float y = top + 54;
        for (Line l : lines) {
            if (l.icon() == null) p.icon("toggle_on", 50, y, 21, WHITE);
            else l.icon().draw(p.X(41), p.Y(y - 9), Math.round(18 * p.scale));
            p.text(l.name(), "inter", 18, 72, y, WHITE);
            p.text(l.value(), "inter", 18, x + w - 10 - p.textWidth(l.value(), "inter", 18), y, VALUE);
            y += 32;
        }
        return y - 32 + 12;
    }

    private static void target(Painter p, Target t, float y) {
        for (int i = 0; i < t.items().size(); i++) {
            t.items().get(i).draw(p.X(45 + i * 25), p.Y(y - 23), Math.round(18 * p.scale));
        }
        card(p, 30, y, 274, 65, 12);
        t.face().draw(p.X(42), p.Y(y + 8), Math.round(50 * p.scale));
        p.cutCorners(42, y + 8, 50, 50, 7, 0xFF0E0F13);

        String hp = String.valueOf((int) Math.ceil(t.health()));
        float hpX = 292 - p.textWidth(hp, "inter", 20);
        String name = t.name();
        while (name.length() > 1 && p.textWidth(name, "inter", 20) > hpX - 114) name = name.substring(0, name.length() - 1);
        p.text(name, "inter", 20, 106, y + 20, WHITE);
        p.text(hp, "inter", 20, hpX, y + 20, ACCENT);

        float fill = Math.max(0, Math.min(1, t.health() / Math.max(1, t.maxHealth())));
        p.rect(106, y + 43, 186, 8, 4, 0xFF282E4C);
        if (fill > 0) p.rect(106, y + 43, 186 * fill, 8, 4, 0xFF6377C0);
    }

    private static void effects(Painter p, List<Effect> effects) {
        float step = Math.min(58.5f, 300f / Math.max(1, effects.size()));
        float y = 611;
        for (Effect e : effects) {
            int s = e.ticks() / 20;
            String time = e.ticks() < 0 ? "∞" : s >= 60 ? (s / 60) + "м" : s + "с";
            float name = p.textWidth(e.name(), "inter", 19);
            float w = 48 + name + 12 + p.textWidth(time, "inter", 16) + 13;

            card(p, 10, y, w, 45, 11);
            e.icon().draw(p.X(22), p.Y(y + 10), Math.round(24 * p.scale));
            p.text(e.name(), "inter", 19, 58, y + 22, e.harmful() ? RED : WHITE);
            p.text(time, "inter", 16, 70 + name, y + 23, e.ticks() >= 0 && s < 10 ? RED : GRAY);

            float bar = w - 8;
            p.rect(14, y + 45, bar, 3, 0, e.harmful() ? 0x55D35457 : 0x668494DE);
            p.rect(14, y + 45, bar * e.fraction(), 3, 0, e.harmful() ? RED : ACCENT);
            y += step;
        }
    }

    private static void badges(Painter p, int fps, int ping) {
        float right = p.screenW / p.scale - 172;
        String fpsText = fps + " fps", pingText = ping + " ms";
        float pingW = 54 + p.textWidth(pingText, "inter", 20) + 12;
        float fpsW = 54 + p.textWidth(fpsText, "inter", 20) + 12;

        float pingX = right - pingW, logoX = pingX - 12 - 52, fpsX = logoX - 14 - fpsW;
        badge(p, fpsX, fpsW, "speed", fpsText);
        card(p, logoX, 14, 52, 43, 12);
        p.icon("diamond", logoX + 26, 36, 24, ACCENT);   // место под свой логотип
        badge(p, pingX, pingW, "wifi", pingText);
    }

    private static void badge(Painter p, float x, float w, String icon, String text) {
        card(p, x, 14, w, 43, 12);
        p.icon(icon, x + 26, 36, 23, ACCENT);
        p.rect(x + 45, 27, 1, 18, 0, 0x30FFFFFF);
        p.text(text, "inter", 20, x + 54, 36, WHITE);
    }

    private static void card(Painter p, float x, float y, float w, float h, float r) {
        p.shadow(x, y, w, h, r, 10, 0x40000000);
        p.rect(x, y, w, h, r, CARD);
    }
}
