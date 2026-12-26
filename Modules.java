package com.example.clickgui;

import java.util.ArrayList;
import java.util.List;

/** Список модулей. "*" в начале — включён по умолчанию, ">" в конце — стрелка справа. */
public final class Modules {
    public enum Category {
        COMBAT("combat", "destruction"), MOVEMENT("movement", "sprint"), RENDER("render", "format_color_fill"),
        PLAYER("player", "dumbbell"), MISC("misc", "widgets");

        public final String label, icon;
        Category(String label, String icon) { this.label = label; this.icon = icon; }
    }

    public static final class Module {
        public final String name;
        public final Category category;
        public final boolean arrow;
        public boolean enabled;
        public int key = -1;           // код GLFW, -1 — нет бинда
        public float anim, hover;      // состояние анимаций

        Module(Category category, String spec) {
            this.category = category;
            this.enabled = spec.startsWith("*");
            this.arrow = spec.endsWith(">");
            this.name = spec.replace("*", "").replace(">", "");
            this.anim = enabled ? 1 : 0;
        }
    }

    public static final List<Module> ALL = new ArrayList<>();

    static {
        add(Category.COMBAT, "No Friend Damage", "Crystal Aura", "Tape Mouse>", "*Auto Totem>", "No Interact>",
                "Auto Swap>", "Shift Tap", "*Hit Box>", "*Aura>");
        add(Category.MOVEMENT, "*No Jump Delay", "Free Camera>", "Screen Walk>", "Wall Climb>", "Safe Walk",
                "Wind Hop", "Air Stuck", "*No Push>", "No Web", "*Sprint", "Flight>");
        add(Category.RENDER, "Swing Animation>", "Shulker Preview", "Ammo Overlay", "See Invisibles",
                "Aspect Ratio>", "Board Editor>", "Item Physic", "Animations>", "View Model", "Motion Blur>",
                "*Predictions>", "Saturation");
        add(Category.PLAYER, "Auto Respawn>", "Death Coords", "Chest Stealer>", "Elytra Helper>",
                "*Item Scroller>", "Auto Accept>", "Third Person>", "Auc Reissue", "Click Action>", "Open Walls",
                "Auto Leave>", "Fast Break>");
        add(Category.MISC, "*Server Assistant>", "Captcha Solver", "No Commands", "*No Server Pack",
                "Potion Thrower>", "Portal Tweaks", "*Chat Tweaks>", "Mine Tweaks>", "Dual Session", "Sounds>",
                "Nuker>", "X Ray");
        get("Predictions").key = 'P';
        get("Hit Box").key = 'H';
        get("Aura").key = 'R';
    }

    private static void add(Category c, String... specs) {
        for (String s : specs) ALL.add(new Module(c, s));
    }

    public static Module get(String name) {
        for (Module m : ALL) if (m.name.equals(name)) return m;
        return null;
    }
}
