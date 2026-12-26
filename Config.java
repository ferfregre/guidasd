package com.example.clickgui;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** config/clickgui.json: что включено и какие бинды. */
public final class Config {
    private record State(boolean enabled, int key) {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("clickgui.json");
    }

    public static void load() {
        if (!Files.exists(file())) return;
        try {
            Map<String, State> saved = new Gson().fromJson(Files.readString(file()),
                    new TypeToken<Map<String, State>>() {}.getType());
            if (saved == null) return;
            saved.forEach((name, state) -> {
                Modules.Module m = Modules.get(name);
                if (m == null || state == null) return;
                m.enabled = state.enabled();
                m.key = state.key();
                m.anim = m.enabled ? 1 : 0;
            });
        } catch (IOException | RuntimeException e) {
            System.err.println("[clickgui] не удалось прочитать конфиг: " + e);
        }
    }

    public static void save() {
        Map<String, State> out = new LinkedHashMap<>();
        for (Modules.Module m : Modules.ALL) out.put(m.name, new State(m.enabled, m.key));
        try {
            Files.writeString(file(), new Gson().toJson(out));
        } catch (IOException e) {
            System.err.println("[clickgui] не удалось сохранить конфиг: " + e);
        }
    }
}
