package com.imba.client.modules;

import com.imba.client.Module;
import com.imba.client.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;

public class AntiBotModule extends Module {
    public AntiBotModule() { super("Anti-Bot"); }

    public static boolean isBot(MinecraftClient mc, AbstractClientPlayerEntity player) {
        if (!ModuleManager.isEnabled("Anti-Bot")) return false;
        String name = player.getName().getString().toLowerCase();
        return name.contains("bot") || name.contains("npc") || name.contains("cit-");
    }
}
