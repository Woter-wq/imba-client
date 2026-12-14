package com.imba.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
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
            if (client.player == null || client.world == null) return;

            // 1. Стандартная кнопка Minecraft (работает для обычных клавиш,
            //    для Right Shift — почти никогда; оставлен, не мешает)
            while (openMenuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ImbaMenuScreen());
                }
            }

            // 2. Прямая проверка Right Shift (основной путь)
            boolean shiftDown = false;
            if (client.getWindow() != null) {
                shiftDown = GLFW.glfwGetKey(
                        client.getWindow().getHandle(),
                        GLFW.GLFW_KEY_RIGHT_SHIFT
                ) == GLFW.GLFW_PRESS;
            }
            // Сбрасываем ВСЕГДА, даже если окна нет — иначе флаг залипнет навсегда
            if (!shiftDown) {
                shiftWasDown = false;
            }
            if (shiftDown && !shiftWasDown && client.currentScreen == null) {
                client.setScreen(new ImbaMenuScreen());
            }
            shiftWasDown = shiftDown;

            // 3. Fallback: Left Shift тоже открывает (для PojavLauncher,
            //    где Right Shift не приходит как press-событие)
            if (client.getWindow() != null) {
                boolean leftShift = GLFW.glfwGetKey(
                        client.getWindow().getHandle(),
                        GLFW.GLFW_KEY_LEFT_SHIFT
                ) == GLFW.GLFW_PRESS;
                if (leftShift && !shiftWasDown && client.currentScreen == null) {
                    client.setScreen(new ImbaMenuScreen());
                }
            }

            ModuleManager.onTick(client);
        });

        // HUD (XYZ, FPS, Imba Client, активные модули)
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerAfter(
                        IdentifiedLayer.MISC_OVERLAYS,
                        Identifier.of("imba-client", "hud"),
                        (context, tickCounter) -> renderHud(context, tickCounter)
                )
        );
    }

    private static void renderHud(DrawContext context, RenderTickCounter tickCounter) {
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
