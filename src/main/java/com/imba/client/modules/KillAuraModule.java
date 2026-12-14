package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import java.util.Comparator;
import java.util.Optional;
import java.util.Random;

public class KillAuraModule extends Module {
    private final double range = 3.0;
    public static AbstractClientPlayerEntity currentTarget = null;
    
    public boolean showSettings = false;

    // Настройки прицеливания
    public AimPoint aimPoint = AimPoint.BODY;
    public enum AimPoint { HEAD, BODY, FEET }

    // ДВА РЕЖИМА РОТАЦИИ
    public RotationMode rotationMode = RotationMode.SMOOTH;
    public enum RotationMode { SMOOTH, LEGIT }
    
    private final Random random = new Random();
    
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

        // 2. Атака срабатывает ТОЛЬКО когда готов кулдаун удара
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            
            // Получаем 3D-хитбокс цели
            Box box = currentTarget.getBoundingBox();
            
            // Выбираем случайную точку внутри хитбокса
            double targetX = box.minX + (box.maxX - box.minX) * random.nextDouble();
            double targetY = box.minY + (box.maxY - box.minY) * random.nextDouble();
            double targetZ = box.minZ + (box.maxZ - box.minZ) * random.nextDouble();

            // Корректировка по AimPoint
            if (aimPoint == AimPoint.HEAD) {
                targetY = box.maxY - 0.1; 
            } else if (aimPoint == AimPoint.FEET) {
                targetY = box.minY + 0.1; 
            }

            // Считаем углы до выбранной точки
            double dx = targetX - mc.player.getX();
            double dy = targetY - mc.player.getEyeY();
            double dz = targetZ - mc.player.getZ();
            double horiz = Math.sqrt(dx * dx + dz * dz);

            float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
            float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

            // 3. ПРИМЕНЯЕМ РОТАЦИИ
            if (rotationMode == RotationMode.LEGIT) {
                // LEGIT: Имитация человеческой руки (разброс больше, иногда мажет, но попадает в хитбокс)
                targetYaw += (random.nextFloat() - 0.5f) * 5.0f;
                targetPitch += (random.nextFloat() - 0.5f) * 5.0f;
            } else {
                // SMOOTH: Идеально точный удар с минимальным разбросом
                targetYaw += (random.nextFloat() - 0.5f) * 0.5f;
                targetPitch += (random.nextFloat() - 0.5f) * 0.5f;
            }

            // Запоминаем твой настоящий взгляд
            float originalYaw = mc.player.getYaw();
            float originalPitch = mc.player.getPitch();

            // 4. Отправляем СЕРВЕРУ пакет, что мы смотрим на цель (ТВОЯ КАМЕРА СТОИТ НА МЕСТЕ!)
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                    targetYaw, targetPitch, mc.player.isOnGround(), mc.player.horizontalCollision));

            // 5. Бьем
            mc.interactionManager.attackEntity(mc.player, currentTarget);
            mc.player.swingHand(Hand.MAIN_HAND);

            // 6. Мгновенно возвращаем серверу твой взгляд, чтобы не было зависаний прицела
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                    originalYaw, originalPitch, mc.player.isOnGround(), mc.player.horizontalCollision));
        }
    }
}
