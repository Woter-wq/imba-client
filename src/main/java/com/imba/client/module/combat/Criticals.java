package com.imba.client.module.combat;

import com.imba.client.Module;
import net.minecraft.entity.player.PlayerEntity;

public class Criticals extends Module {
    public static boolean cancelCrit = false;

    public Criticals() { super("Criticals"); }

    public void doCrit() {
        // Ядро крита из Thunder (Aura.attack → Criticals.doCrit).
        // cancelCrit ставится на время удара, чтобы не двойной крит.
        cancelCrit = true;
        // ... здесь твой крит-пакинг (fallDistance-условие уже в autoCrit ауры)
        cancelCrit = false;
    }
}
