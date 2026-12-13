package com.imba.client;

import com.imba.client.modules.*;
import net.minecraft.client.MinecraftClient;
import java.util.ArrayList;
import java.util.List;

public class ModuleManager {
    public static final List<Module> MODULES = new ArrayList<>();

    public static void init() {
        // Загружаем модули из их отдельных файлов
        MODULES.add(new KillAuraModule());
        MODULES.add(new AntiBotModule());
        MODULES.add(new TargetStrafeModule());
        MODULES.add(new HitSoundModule());

        // Остальные заглушки для интерфейса
        MODULES.add(new Module("FOV") {});
        MODULES.add(new Module("Distance") {});
        MODULES.add(new Module("Rotation") {});
        MODULES.add(new Module("Ignore Walls") {});
        MODULES.add(new Module("Shield-Breaker") {});
        MODULES.add(new Module("Criticals") {});
        MODULES.add(new Module("Backtrack") {});
        MODULES.add(new Module("BedAura") {});
        MODULES.add(new Module("Target-Particles") {});
        MODULES.add(new Module("Auto-Gapple") {});
        MODULES.add(new Module("No-Friend-Damage") {});
    }

    public static void onTick(MinecraftClient mc) {
        for (Module m : MODULES) if (m.isEnabled()) m.onTick(mc);
    }

    // ВОТ ЭТОТ МЕТОД ПОТЕРЯЛСЯ!
    public static boolean isEnabled(String name) {
        for (Module m : MODULES) {
            if (m.getName().equalsIgnoreCase(name)) return m.isEnabled();
        }
        return false;
    }
}
