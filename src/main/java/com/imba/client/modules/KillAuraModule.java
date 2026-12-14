package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.Random;

public class KillAuraModule extends Module {
    public boolean showSettings = false;
    public double range = 3.0;
    public boolean onlyCrits = false;
    public boolean smartCrits = true;
    public boolean onlyWeapon = false;

    // Две ротации
    public enum RotationMode { SMOOTH, LEGIT }
    public RotationMode rotationMode = RotationMode.SMOOTH;
    
    // Фейковые настройки для совместимости с меню
    public enum TargetType { PLAYERS }
    public TargetType targetType = TargetType.PLAYERS;

    public static PlayerEntity currentTarget = null;
    private final Random random = new Random();

    public KillAuraModule() { super("KillAura"); }

    public String getRotationName() { return rotationMode.name(); }
    public String getTargetName() { return "PLAYERS"; }
    public void cycleRotation() { rotationMode = (rotationMode == RotationMode.SMOOTH) ? RotationMode.LEGIT : RotationMode.SMOOTH; }
    public void cycleTarget() { /* Только игроки */ }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.currentScreen != null || mc.getNetworkHandler() == null) return;

        // 1. Липкая цель (ищем только игроков)
        if (currentTarget == null || !currentTarget.isAlive() || mc.player.distanceTo(currentTarget) > range || currentTarget.isRemoved()) {
            Box searchBox = mc.player.getBoundingBox().expand(range);
            currentTarget = mc.world.getEntitiesByClass(PlayerEntity.class, searchBox, e -> {
                if (e == mc.player || !e.isAlive() || e.isCreative() || e.isSpectator()) return false;
                if (AntiBotModule.isBot(mc, e)) return false;
                return true;
            }).stream().min(Comparator.comparingDouble(mc.player::squaredDistanceTo)).orElse(null);
        }

        if (currentTarget == null) return;

        // 2. Проверка оружия
        if (onlyWeapon && !(mc.player.getMainHandStack().getItem() instanceof net.minecraft.item.SwordItem || mc.player.getMainHandStack().getItem() instanceof net.minecraft.item.AxeItem)) {
            return;
        }

        // 3. Умный хитбокс (Ближайшая точка)
        Box box = currentTarget.getBoundingBox();
        Vec3d eyePos = mc.player.getEyePos();
        double targetX = MathHelper.clamp(eyePos.x, box.minX, box.maxX);
        double targetY = MathHelper.clamp(eyePos.y + 0.5, box.minY, box.maxY);
        double targetZ = MathHelper.clamp(eyePos.z, box.minZ, box.maxZ);

        double dx = targetX - eyePos.x;
        double dy = targetY - eyePos.y;
        double dz = targetZ - eyePos.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

        // 4. GCD FIX + Рандомизация (Anti-Detect)
        targetYaw = applyGCD(targetYaw, mc.player.getYaw());
        targetPitch = applyGCD(targetPitch, mc.player.getPitch());

        if (rotationMode == RotationMode.LEGIT) {
            // Сильный разброс для обхода Grim/Matrix
            targetYaw += (random.nextFloat() - 0.5f) * 4.0f;
            targetPitch += (random.nextFloat() - 0.5f) * 4.0f;
        } else {
            // SMOOTH: Минимальный разброс
            targetYaw += (random.nextFloat() - 0.5f) * 1.0f;
            targetPitch += (random.nextFloat() - 0.5f) * 1.0f;
        }

        // 5. РЕЙТРЕЙС (Чтобы не бить сквозь стены)
        Vec3d lookVec = getLookVector(targetYaw, targetPitch);
        if (box.raycast(eyePos, eyePos.add(lookVec.multiply(range))).isEmpty()) {
            return; // Цель за блоком
        }

        // 6. Удар строго по кулдауну
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            boolean isCrit = mc.player.fallDistance > 0.0F && !mc.player.isOnGround() && !mc.player.isClimbing() && !mc.player.isTouchingWater();
            boolean canHit = true;
            
            if (onlyCrits && !isCrit) canHit = false;
            if (smartCrits && !isCrit && mc.player.isOnGround()) canHit = false;

            if (canHit) {
                float originalYaw = mc.player.getYaw();
                float originalPitch = mc.player.getPitch();

                // ОТПРАВЛЯЕМ ПАКЕТ ПОВОРОТА
                mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                        targetYaw, targetPitch, mc.player.isOnGround(), mc.player.horizontalCollision));

                // БЬЕМ
                mc.interactionManager.attackEntity(mc.player, currentTarget);
                mc.player.swingHand(Hand.MAIN_HAND);

                // ВОЗВРАЩАЕМ КАМЕРУ
                mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                        originalYaw, originalPitch, mc.player.isOnGround(), mc.player.horizontalCollision));
            }
        }
    }

    // Математика GCD Fix
    private float applyGCD(float target, float current) {
        float sens = MinecraftClient.getInstance().options.getMouseSensitivity().getValue().floatValue();
        float f = sens * 0.6f + 0.2f;
        float gcd = f * f * f * 1.2f;
        float delta = target - current;
        delta -= (delta % gcd);
        return current + delta;
    }

    // Вектор взгляда
    private Vec3d getLookVector(float yaw, float pitch) {
        float f = pitch * 0.017453292F;
        float g = -yaw * 0.017453292F;
        float h = MathHelper.cos(g);
        float i = MathHelper.sin(g);
        float j = MathHelper.cos(f);
        float k = MathHelper.sin(f);
        return new Vec3d(i * j, -k, h * j);
    }
}
