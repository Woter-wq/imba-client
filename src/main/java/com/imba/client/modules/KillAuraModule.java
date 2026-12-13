package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Hand;

import java.util.Comparator;
import java.util.Optional;

public class KillAuraModule extends Module {
    private final double range = 3.0;

    public KillAuraModule() {
        super("KillAura");
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;

        // Поиск цели (теперь используем AbstractClientPlayerEntity)
        double rangeSq = range * range;
        Optional<AbstractClientPlayerEntity> targetOpt = mc.world.getPlayers().stream()
                .filter(p -> p != mc.player)
                .filter(AbstractClientPlayerEntity::isAlive)
                .filter(p -> !p.isSpectator() && !p.isCreative())
                .filter(p -> mc.player.squaredDistanceTo(p) <= rangeSq)
                .min(Comparator.comparingDouble(mc.player::squaredDistanceTo));

        if (targetOpt.isEmpty()) return;
        AbstractClientPlayerEntity target = targetOpt.get();

        // Поворот камеры
        double dx = target.getX() - mc.player.getX();
        double dy = target.getY() - mc.player.getEyeY();
        double dz = target.getZ() - mc.player.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);

        mc.player.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f));
        mc.player.setPitch((float) -Math.toDegrees(Math.atan2(dy, horiz)));

        // Атака
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }
}
