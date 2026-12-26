package com.example.clickgui;

import com.example.clickgui.mc.ClickGuiScreen;
import com.example.clickgui.mc.McHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class ClickGuiMod implements ClientModInitializer {
    @Override public void onInitializeClient() {
        Config.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("clickgui", "main"));
        KeyBinding open = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.clickgui.open", GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new ClickGuiScreen());
            }
        });

        HudElementRegistry.addLast(Identifier.of("clickgui", "hud"), (context, tickCounter) -> McHud.render(context));
        // ванильные значки эффектов мешали бы плашкам fps/ping
        HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, vanilla -> (context, tickCounter) -> {});
    }

    /** Нажатие клавиши в игре (без открытых экранов). */
    public static void onKey(int code) {
        boolean changed = false;
        for (Modules.Module m : Modules.ALL) {
            if (m.key == code) {
                m.enabled ^= true;
                changed = true;
            }
        }
        if (changed) Config.save();
    }
}
