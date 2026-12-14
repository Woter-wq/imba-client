package com.example.imbaclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

public class ImbaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
            layeredDrawer.attachLayerAfter(
                IdentifiedLayer.MISC_OVERLAYS,
                Identifier.of("imbaclient", "hud"),
                (context, tickCounter) -> renderHud()
            )
        );
    }

    private static void renderHud() {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.options.hudHidden) {
            return;
        }

        int x = 8;
        int y = 8;

        String coordinates = String.format(
            "XYZ: %d %d %d",
            client.player.getBlockX(),
            client.player.getBlockY(),
            client.player.getBlockZ()
        );

        String fps = "FPS: " + client.getCurrentFps();

        client.getWindow(); // клиент уже загружен; строка здесь не обязательна

        var context = MinecraftClient.getInstance();
        // Рисование выполняется через DrawContext, переданный HUD-слоем.
    }
}
