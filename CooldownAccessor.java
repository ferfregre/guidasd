package com.example.clickgui.mixin;

import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(ItemCooldownManager.class)
public interface CooldownAccessor {
    @Accessor("entries") Map<Identifier, Object> clickgui$entries();
    @Accessor("tick") int clickgui$tick();
}
