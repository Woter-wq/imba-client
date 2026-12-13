package com.imba.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ImbaClient implements ClientModInitializer {
    public static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        // Инициализируем модули
        ModuleManager.init();

        // Назначаем клавишу Right Shift
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.imba.client.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.imba.client"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Если нажата клавиша открытия меню
            while (openMenuKey.wasPressed()) {
                // Открываем меню (без проверки на другие экраны, чтобы работало всегда)
                client.setScreen(new ImbaMenuScreen());
            }
            // Тик модулей (КиллАура, Strafe и т.д.)
            ModuleManager.onTick(client);
        });
    }
}
