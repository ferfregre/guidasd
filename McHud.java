package com.example.clickgui.mc;

import com.example.clickgui.Modules;
import com.example.clickgui.gui.HudView;
import com.example.clickgui.mixin.CooldownAccessor;
import com.example.clickgui.mixin.CooldownEntryAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Собирает данные из игры и отдаёт их в HudView. */
public final class McHud {
    /** эффект -> {полная длительность, последнее значение} */
    private static final Map<RegistryEntry<StatusEffect>, int[]> DURATIONS = new HashMap<>();
    private static LivingEntity target;
    private static long targetSeen;

    public static void render(DrawContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof ClickGuiScreen) return;

        PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());

        McPainter painter = McPainter.INSTANCE;
        painter.begin(context, HudView.WIDTH, HudView.HEIGHT, false);
        HudView.render(painter, new HudView.Data(mc.getCurrentFps(), entry == null ? 0 : entry.getLatency(),
                binds(), cooldowns(context, mc.player), target(context, mc), effects(context, mc.player)));
        painter.end();
    }

    private static List<HudView.Bind> binds() {
        List<HudView.Bind> out = new ArrayList<>();
        for (Modules.Module m : Modules.ALL) {
            if (m.enabled && m.key >= 0) out.add(new HudView.Bind(m.name, keyName(m.key)));
        }
        return out;
    }

    private static String keyName(int code) {
        if (code >= 'A' && code <= 'Z' || code >= '0' && code <= '9') return String.valueOf((char) code);
        return InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
    }

    private static List<HudView.Cooldown> cooldowns(DrawContext context, PlayerEntity player) {
        ItemCooldownManager manager = player.getItemCooldownManager();
        CooldownAccessor access = (CooldownAccessor) manager;
        List<HudView.Cooldown> out = new ArrayList<>();
        for (Map.Entry<Identifier, Object> e : access.clickgui$entries().entrySet()) {
            int left = ((CooldownEntryAccessor) e.getValue()).clickgui$endTick() - access.clickgui$tick();
            if (left <= 0) continue;
            ItemStack stack = stackFor(player, manager, e.getKey());
            String name = stack.isEmpty() ? e.getKey().getPath() : stack.getName().getString();
            out.add(new HudView.Cooldown(name, left / 20f, item(context, stack)));
        }
        return out;
    }

    private static ItemStack stackFor(PlayerEntity player, ItemCooldownManager manager, Identifier group) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && manager.getGroup(stack).equals(group)) return stack;
        }
        return new ItemStack(Registries.ITEM.get(group));
    }

    private static HudView.Target target(DrawContext context, MinecraftClient mc) {
        long now = System.currentTimeMillis();
        if (mc.targetedEntity instanceof LivingEntity living && !(living instanceof ArmorStandEntity)) {
            target = living;
            targetSeen = now;
        } else if (mc.currentScreen instanceof ChatScreen) {
            target = mc.player;
            targetSeen = now;
        }
        if (target == null || !target.isAlive() || now - targetSeen > 2000) {
            target = null;
            return null;
        }

        List<HudView.Sprite> items = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            ItemStack stack = target.getEquippedStack(slot);
            if (!stack.isEmpty()) items.add(item(context, stack));
        }
        LivingEntity shown = target;
        HudView.Sprite face = (x, y, size) -> {
            if (shown instanceof AbstractClientPlayerEntity p) PlayerSkinDrawer.draw(context, p.getSkin(), x, y, size);
            else context.fill(x, y, x + size, y + size, 0xFF2B2E3A);
        };
        return new HudView.Target(shown.getName().getString(), shown.getHealth() + shown.getAbsorptionAmount(),
                shown.getMaxHealth(), face, items);
    }

    private static List<HudView.Effect> effects(DrawContext context, PlayerEntity player) {
        List<HudView.Effect> out = new ArrayList<>();
        Set<RegistryEntry<StatusEffect>> active = new HashSet<>();
        for (StatusEffectInstance instance : player.getStatusEffects()) {
            RegistryEntry<StatusEffect> type = instance.getEffectType();
            active.add(type);
            int ticks = instance.isInfinite() ? -1 : instance.getDuration();
            int[] seen = DURATIONS.computeIfAbsent(type, t -> new int[]{1, 0});
            if (ticks > seen[1]) seen[0] = ticks;   // эффект выдан или обновлён
            seen[1] = ticks;
            String name = type.value().getName().getString() + " " + (instance.getAmplifier() + 1);
            HudView.Sprite icon = (x, y, size) -> context.drawGuiTexture(RenderPipelines.GUI_TEXTURED,
                    InGameHud.getEffectTexture(type), x, y, size, size);
            out.add(new HudView.Effect(name, ticks, ticks < 0 ? 1 : (float) ticks / seen[0],
                    type.value().getCategory() == StatusEffectCategory.HARMFUL, icon));
        }
        DURATIONS.keySet().retainAll(active);
        return out;
    }

    private static HudView.Sprite item(DrawContext context, ItemStack stack) {
        return (x, y, size) -> {
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(x, y);
            context.getMatrices().scale(size / 16f, size / 16f);
            context.drawItem(stack, 0, 0);
            context.getMatrices().popMatrix();
        };
    }
}
