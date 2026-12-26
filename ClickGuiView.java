package com.example.clickgui.gui;

import com.example.clickgui.Modules;
import com.example.clickgui.Modules.Category;
import com.example.clickgui.Modules.Module;
import com.example.clickgui.render.Painter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Разметка и управление ClickGUI. Все числа сняты с макета 1672x900. */
public final class ClickGuiView {
    public static final int WIDTH = 1672, HEIGHT = 900;

    private static final int PANEL_X = 78, PANEL_Y = 89, PANEL_W = 287, PANEL_H = 659, PANEL_STEP = 307;
    private static final int HEADER_H = 57, ROW_Y = 155, ROW_H = 40, ROW_STEP = 48, ROW_PAD = 13;

    private static final int HEADER = 0xE8131418, BODY = 0xD818191D, TITLE = 0xFF9EA0A5;
    private static final int TEXT_OFF = 0xFF616368, TEXT_ON = 0xFFFFFFFF, MUTED = 0xFF55585C;
    private static final int ROW_OFF = 0x02FFFFFF, ROW_ON = 0x12B4BEFF;

    private record Row(Module module, float x, float y) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + PANEL_W - 2 * ROW_PAD && my >= y && my < y + ROW_H;
        }
    }

    private String query = "";
    private boolean searching;
    private Module binding;
    private long lastFrame = System.nanoTime();

    private List<Row> rows() {
        List<Row> out = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT);
        for (Category c : Category.values()) {
            float y = ROW_Y;
            for (Module m : Modules.ALL) {
                if (m.category != c || !m.name.toLowerCase(Locale.ROOT).contains(q)) continue;
                out.add(new Row(m, PANEL_X + c.ordinal() * PANEL_STEP + ROW_PAD, y));
                y += ROW_STEP;
            }
        }
        return out;
    }

    public void render(Painter p, double mx, double my) {
        long now = System.nanoTime();
        float step = Math.min(1f, (now - lastFrame) / 1e9f * 14f);
        lastFrame = now;

        p.dim(0x38000000);
        for (Category c : Category.values()) {
            float x = PANEL_X + c.ordinal() * PANEL_STEP;
            p.shadow(x, PANEL_Y, PANEL_W, PANEL_H, 18, 22, 0x70000000);
            p.rect(x, PANEL_Y, PANEL_W, HEADER_H, 18, HEADER, true, false);
            p.rect(x, PANEL_Y + HEADER_H, PANEL_W, PANEL_H - HEADER_H, 18, BODY, false, true);

            float group = 27 + p.textWidth(c.label, "poppins", 24);
            float left = x + PANEL_W / 2f - group / 2f;
            p.icon(c.icon, left + 9, PANEL_Y + 29, 21, TITLE);
            p.text(c.label, "poppins", 24, left + 27, PANEL_Y + 28, TITLE);
        }

        for (Row row : rows()) {
            Module m = row.module();
            m.anim += ((m.enabled ? 1 : 0) - m.anim) * step;
            m.hover += ((row.contains(mx, my) ? 1 : 0) - m.hover) * step;

            float w = PANEL_W - 2 * ROW_PAD, cx = row.x() + w / 2, cy = row.y() + ROW_H / 2f;
            int bg = mix(ROW_OFF, ROW_ON, m.anim);
            bg = mix(bg, 0x18FFFFFF, m.hover * 0.35f);
            p.rect(row.x(), row.y(), w, ROW_H, 12, bg);
            if (m.anim < 0.5f) p.outline(row.x(), row.y(), w, ROW_H, 12, 0x04FFFFFF);

            int color = mix(mix(TEXT_OFF, 0xFF8B8D92, m.hover), TEXT_ON, m.anim);
            String label = m == binding ? "Press a key..." : m.name;
            p.text(label, "poppins", 18, cx - p.textWidth(label, "poppins", 18) / 2, cy, color);
            if (m.arrow) p.icon("arrow_drop_down", row.x() + w - 21, cy, 20, mix(0xFF4F5156, color, m.anim));
        }

        p.shadow(716, 777, 239, 48, 14, 14, 0x50000000);
        p.rect(716, 777, 239, 48, 14, 0xD8101114);
        p.icon("search", 740, 801, 20, MUTED);
        boolean caret = searching && System.currentTimeMillis() / 500 % 2 == 0;
        String shown = !searching && query.isEmpty() ? "Поиск (Ctrl + F)" : query + (caret ? "|" : "");
        while (p.textWidth(shown, "inter", 16) > 182) shown = shown.substring(1);
        p.text(shown, "inter", 16, 759, 801, searching ? 0xFFE6E7EA : MUTED);
    }

    public void click(double mx, double my, int button) {
        binding = null;
        searching = mx >= 716 && mx < 955 && my >= 777 && my < 825;
        for (Row row : rows()) {
            if (!row.contains(mx, my)) continue;
            if (button == 0) row.module().enabled ^= true;
            if (button == 2) binding = row.module();   // средняя кнопка — бинд
        }
    }

    /** Коды клавиш GLFW. @return true, если нажатие обработано. */
    public boolean key(int code, boolean ctrl) {
        final int esc = 256, enter = 257, backspace = 259, delete = 261;
        if (binding != null) {
            binding.key = code == esc || code == delete || code == backspace ? -1 : code;
            binding = null;
            return true;
        }
        if (ctrl && code == 'F') {
            searching = true;
            return true;
        }
        if (!searching) return false;
        if (code == esc) {
            query = "";
            searching = false;
        } else if (code == enter) {
            searching = false;
        } else if (code == backspace && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
        }
        return true;
    }

    public void type(String s) {
        if (searching && query.length() < 32) query += s;
    }

    static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int ca = (a >>> shift) & 255, cb = (b >>> shift) & 255;
            out |= Math.round(ca + (cb - ca) * t) << shift;
        }
        return out;
    }
}
