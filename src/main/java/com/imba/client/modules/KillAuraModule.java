package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import java.util.Comparator;
import java.util.Optional;

public class KillAuraModule extends Module {
    private final double range = 3.0;
    public static AbstractClientPlayerEntity currentTarget = null;
    
    // Настройки AimPoint
    public AimPoint aimPoint = AimPoint.BODY;
    public enum AimPoint { HEAD, BODY, FEET }
    
    public KillAuraModule() { super("KillAura"); }

    public String getAimPointName() { return aimPoint.name(); }

    public void cycleAimPoint() {
        if (aimPoint == AimPoint.HEAD) aimPoint = AimPoint.BODY;
        else if (aimPoint == AimPoint.BODY) aimPoint = AimPoint.FEET;
        else aimPoint = AimPoint.HEAD;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.getNetworkHandler() == null) return;

        // 1. Поиск цели
        double rangeSq = range * range;
        Optional<AbstractClientPlayerEntity> targetOpt = mc.world.getPlayers().stream()
                .filter(p -> p != mc.player)
                .filter(AbstractClientPlayerEntity::isAlive)
                .filter(p -> !p.isSpectator() && !p.isCreative())
                .filter(p -> !AntiBotModule.isBot(mc, p))
                .filter(p -> mc.player.squaredDistanceTo(p) <= rangeSq)
                .min(Comparator.comparingDouble(mc.player::squaredDistanceTo));

        if (targetOpt.isEmpty()) {
            currentTarget = null;
            return;
        }
        currentTarget = targetOpt.get();

        // 2. Точка прицеливания
        double aimHeight = 1.5; // BODY
        if (aimPoint == AimPoint.HEAD) aimHeight = 1.6;
        else if (aimPoint == AimPoint.FEET) aimHeight = 1.0;

        double dx = currentTarget.getX() - mc.player.getX();
        double dy = (currentTarget.getY() + aimHeight) - mc.player.getEyeY();
        double dz = currentTarget.getZ() - mc.player.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

        // Запоминаем куда ты реально смотришь
        float originalYaw = mc.player.getYaw();
        float originalPitch = mc.player.getPitch();

        // 3. ОТПРАВЛЯЕМ НЕВИДИМЫЙ ПАКЕТ СЕРВЕРУ
        // В 1.21.4 добавили 4-й параметр horizontalCollision (упор в стену)
        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                targetYaw, targetPitch, mc.player.isOnGround(), mc.player.horizontalCollision));

        // 4. Бьем
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            mc.interactionManager.attackEntity(mc.player, currentTarget);
            mc.player.swingHand(Hand.MAIN_HAND);
        }

        // 5. Возвращаем серверу твой настоящий взгляд
        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                originalYaw, originalPitch, mc.player.isOnGround(), mc.player.horizontalCollision));
    }
}
