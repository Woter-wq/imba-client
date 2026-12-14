package com.imba.client.modules;

import com.imba.client.Module;
import com.imba.client.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity; // Изменили импорт

public class AntiBotModule extends Module {
    public AntiBotModule() { super("Anti-Bot"); }

    // Изменили AbstractClientPlayerEntity на PlayerEntity
    public static boolean isBot(MinecraftClient mc, PlayerEntity player) {
        if (!ModuleManager.isEnabled("Anti-Bot")) return false;
        
        // Проверка на ботов по нику
        String name = player.getName().getString().toLowerCase();
        return name.contains("bot") || name.contains("npc") || name.contains("cit-");
    }
}
