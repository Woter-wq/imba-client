package com.imba.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ImbaClient implements ClientModInitializer {
    public static KeyBinding openMenuKey;
    private static boolean shiftWasDown = false;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.imba.client.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.imba.client"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getWindow() != null) {
                boolean shiftDown = GLFW.glfwGetKey(
                        client.getWindow().getHandle(),
                        GLFW.GLFW_KEY_RIGHT_SHIFT
                ) == GLFW.GLFW_PRESS;

                if (shiftDown && !shiftWasDown && client.currentScreen == null) {
                    client.setScreen(new ImbaMenuScreen());
                }
                shiftWasDown = shiftDown;
            }

            while (openMenuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ImbaMenuScreen());
                }
            }

            ModuleManager.onTick(client);
        });

        // HUD слой (требует Fabric API 0.119+)
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerAfter(
                        IdentifiedLayer.MISC_OVERLAYS,
                        Identifier.of("imba-client", "hud"),
                        (context, tickCounter) -> renderHud(context)
                )
        );
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.options.hudHidden) return;

        int x = 8;
        int y = 8;

        String coordinates = String.format(
                "XYZ: %d %d %d",
                client.player.getBlockX(),
                client.player.getBlockY(),
                client.player.getBlockZ()
        );

        String fps = "FPS: " + client.getCurrentFps();

        context.drawTextWithShadow(client.textRenderer, coordinates, x, y, 0xFFFFFFFF);
        context.drawTextWithShadow(client.textRenderer, fps, x, y + 12, 0xFFFFFFFF);
        context.drawTextWithShadow(client.textRenderer, "Imba Client", x, y + 24, 0xFF9D4EDD);

        int modY = y + 42;
        for (Module m : ModuleManager.MODULES) {
            if (m.isEnabled()) {
                context.drawTextWithShadow(client.textRenderer, m.getName(), x, modY, 0xFF9D4EDD);
                modY += 11;
            }
        }
    }
}
