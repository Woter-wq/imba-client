package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;

public class HitSoundModule extends Module {
    private int lastAttackTime = 0;

    public HitSoundModule() { super("Hit-Sound"); }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) return;
        
        if (mc.player.handSwinging && mc.player.age - lastAttackTime > 10) {
            mc.player.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 0.8f, 1.2f);
            lastAttackTime = mc.player.age;
        }
    }
}
