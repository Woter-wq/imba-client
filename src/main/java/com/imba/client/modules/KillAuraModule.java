package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.Optional;
import java.util.Random;

public class KillAuraModule extends Module {
    private final double range = 3.0;
    public static AbstractClientPlayerEntity currentTarget = null;
    
    public boolean showSettings = false;
    public AimPoint aimPoint = AimPoint.BODY;
    public enum AimPoint { HEAD, BODY, FEET }

    public RotationMode rotationMode = RotationMode.SMOOTH;
    public enum RotationMode { SMOOTH, LEGIT }
    
    private final Random random = new Random();
    private long lastAttackTime = 0; // Для рандомизации задержки
    
    public KillAuraModule() { super("KillAura"); }

    public String getAimPointName() { return aimPoint.name(); }
    public String getRotationName() { return rotationMode.name(); }

    public void cycleAimPoint() {
        if (aimPoint == AimPoint.HEAD) aimPoint = AimPoint.BODY;
        else if (aimPoint == AimPoint.BODY) aimPoint = AimPoint.FEET;
        else aimPoint = AimPoint.HEAD;
    }

    public void cycleRotation() {
        if (rotationMode == RotationMode.SMOOTH) rotationMode = RotationMode.LEGIT;
        else rotationMode = RotationMode.SMOOTH;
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

        // 2. Проверка линии видимости (Raytrace) - аура не будет бить сквозь стены
        if (!mc.player.canSee(currentTarget)) return;

        // 3. Рандомизация задержки удара (имитация человеческого CPS)
        long currentTime = System.currentTimeMillis();
        long delay = 50 + random.nextInt(100); // Задержка от 50 до 150 мс
        if (currentTime - lastAttackTime < delay) return;

        // 4. Атака
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            Box box = currentTarget.getBoundingBox();
            
            // Выбираем точку внутри хитбокса
            double targetX = box.minX + (box.maxX - box.minX) * random.nextDouble();
            double targetY = box.minY + (box.maxY - box.minY) * random.nextDouble();
            double targetZ = box.minZ + (box.maxZ - box.minZ) * random.nextDouble();

            if (aimPoint == AimPoint.HEAD) targetY = box.maxY - 0.1;
            else if (aimPoint == AimPoint.FEET) targetY = box.minY + 0.1;

            // Расчет углов
            double dx = targetX - mc.player.getX();
            double dy = targetY - mc.player.getEyeY();
            double dz = targetZ - mc.player.getZ();
            double horiz = Math.sqrt(dx * dx + dz * dz);

            float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
            float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

            // 5. Применение ротации с GCD-фиксом (округление до 0.15°)
            float finalYaw, finalPitch;
            if (rotationMode == RotationMode.LEGIT) {
                // LEGIT: сильный разброс для имитации руки
                targetYaw += (random.nextFloat() - 0.5f) * 6.0f;
                targetPitch += (random.nextFloat() - 0.5f) * 6.0f;
                finalYaw = roundToGCD(targetYaw);
                finalPitch = roundToGCD(targetPitch);
            } else {
                // SMOOTH: минимальный разброс
                targetYaw += (random.nextFloat() - 0.5f) * 1.0f;
                targetPitch += (random.nextFloat() - 0.5f) * 1.0f;
                finalYaw = roundToGCD(targetYaw);
                finalPitch = roundToGCD(targetPitch);
            }

            // Запоминаем оригинальный взгляд
            float originalYaw = mc.player.getYaw();
            float originalPitch = mc.player.getPitch();

            // Отправляем пакет с поворотом (камера игрока не двигается)
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                    finalYaw, finalPitch, mc.player.isOnGround(), mc.player.horizontalCollision));

            // Наносим удар
            mc.interactionManager.attackEntity(mc.player, currentTarget);
            mc.player.swingHand(Hand.MAIN_HAND);
            lastAttackTime = currentTime; // Обновляем время последнего удара

            // Мгновенно возвращаем серверу оригинальный взгляд
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                    originalYaw, originalPitch, mc.player.isOnGround(), mc.player.horizontalCollision));
        }
    }

    // Вспомогательный метод: округление угла до шага сетки (0.15°)
    private float roundToGCD(float angle) {
        float gcd = 0.15f;
        return Math.round(angle / gcd) * gcd;
    }
}
