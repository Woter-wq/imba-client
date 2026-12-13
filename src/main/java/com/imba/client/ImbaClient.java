package com.imba.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ImbaClient implements ClientModInitializer {
    public static KeyBinding openMenuKey;
    
    // Переменная для отслеживания нажатия
    private static boolean isShiftDown = false;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();

        // Оставляем стандартную регистрацию для настроек
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.imba.client.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.imba.client"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getWindow() == null) return;

            // ПРЯМОЙ ОПРОС КЛАВИАТУРЫ (в обход стандартных настроек)
            // Проверяем, зажат ли Right Shift прямо сейчас
            boolean currentShiftState = GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;

            // Если клавиша только что была нажата (а в прошлом тике не была)
            if (currentShiftState && !isShiftDown) {
                if (client.currentScreen == null) {
                    client.setScreen(new ImbaMenuScreen());
                }
            }
            
            // Обновляем состояние
            isShiftDown = currentShiftState;

            // Тик модулей
            ModuleManager.onTick(client);
        });
    }
}
