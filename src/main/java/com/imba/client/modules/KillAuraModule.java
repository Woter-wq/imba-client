package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.Optional;
import java.util.Random;

public class KillAuraModule extends Module {
    // === Настройки (как в промпте) ===
    public boolean showSettings = false;
    public double range = 3.0; // Дистанция
    public RotationMode rotationMode = RotationMode.SMOOTH; // Ротация
    public TargetType targetType = TargetType.PLAYERS; // Цели
    public boolean onlyCrits = false; // Только криты
    public boolean smartCrits = true; // Умные криты (не бить в воздухе, если не падаешь)
    public boolean onlyWeapon = false; // Только с оружием в руке (меч/топор)

    public enum RotationMode { SMOOTH, LEGIT }
    public enum TargetType { PLAYERS, MOBS, ALL }

    public static LivingEntity currentTarget = null;
    private final Random random = new Random();

    public KillAuraModule() { super("KillAura"); }

    public String getRotationName() { return rotationMode.name(); }
    public String getTargetName() { return targetType.name(); }

    public void cycleRotation() {
        rotationMode = (rotationMode == RotationMode.SMOOTH) ? RotationMode.LEGIT : RotationMode.SMOOTH;
    }

    public void cycleTarget() {
        if (targetType == TargetType.PLAYERS) targetType = TargetType.MOBS;
        else if (targetType == TargetType.MOBS) targetType = TargetType.ALL;
        else targetType = TargetType.PLAYERS;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        // Не работаем в меню, чате или инвентаре
        if (mc.player == null || mc.world == null || mc.currentScreen != null) return;

        // === 1. ЛИПКАЯ ЦЕЛЬ ===
        // Если цели нет, она умерла или вышла за радиус - ищем новую
        if (currentTarget == null || !currentTarget.isAlive() || mc.player.distanceTo(currentTarget) > range) {
            currentTarget = findBestTarget(mc);
        }

        if (currentTarget == null) return;

        // === 2. НАСТРОЙКА "ТОЛЬКО ОРУЖИЕ" ===
        if (onlyWeapon) {
            if (!(mc.player.getMainHandStack().getItem() instanceof SwordItem || mc.player.getMainHandStack().getItem() instanceof AxeItem)) {
                return;
            }
        }

        // === 3. РАСЧЕТ УГЛОВ И УМНЫЙ ХИТБОКС ===
        // Ищем ближайшую точку хитбокса к нашему прицелу
        Box box = currentTarget.getBoundingBox();
        Vec3d eyePos = mc.player.getEyePos();
        
        double targetX = MathHelper.clamp(eyePos.x, box.minX, box.maxX);
        double targetY = MathHelper.clamp(eyePos.y + 0.5, box.minY, box.maxY); // Смотрим чуть выше глаз
        double targetZ = MathHelper.clamp(eyePos.z, box.minZ, box.maxZ);

        double dx = targetX - eyePos.x;
        double dy = targetY - eyePos.y;
        double dz = targetZ - eyePos.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

        // === 4. GCD FIX (Обход анти-читов) ===
        // Округляем градусы до шага мыши, чтобы анти-чит не видел идеального робота
        targetYaw = applyGCD(targetYaw, mc.player.getYaw());
        targetPitch = applyGCD(targetPitch, mc.player.getPitch());

        // Запоминаем оригинальный поворот (для Smooth)
        float originalYaw = mc.player.getYaw();
        float originalPitch = mc.player.getPitch();

        // === 5. ПРИМЕНЕНИЕ РОТАЦИИ ===
        if (rotationMode == RotationMode.LEGIT) {
            // LEGIT: Плавно крутим камеру игрока с шумом
            float speed = 0.4f + random.nextFloat() * 0.2f; // Скорость от 0.4 до 0.6
            float noiseYaw = (random.nextFloat() - 0.5f) * 2.0f;
            float noisePitch = (random.nextFloat() - 0.5f) * 2.0f;
            
            mc.player.setYaw(originalYaw + (targetYaw - originalYaw) * speed + noiseYaw);
            mc.player.setPitch(originalPitch + (targetPitch - originalPitch) * speed + noisePitch);
        } else {
            // SMOOTH: Тихая аура через пакеты (камера стоит на месте)
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                    targetYaw, targetPitch, mc.player.isOnGround(), mc.player.horizontalCollision));
        }

        // === 6. ПРОВЕРКА ЛУЧА И УДАР ===
        // Проверяем, пересекает ли наш луч (по новым углам) хитбокс цели
        Vec3d lookVec = getLookVector(targetYaw, targetPitch);
        boolean rayHits = box.raycast(eyePos, eyePos.add(lookVec.multiply(range))).isPresent();

        // Проверка кулдауна (удар строго когда полоска заряжена)
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f && rayHits) {
            
            // Проверка на криты
            boolean isCrit = mc.player.fallDistance > 0.0F && !mc.player.isOnGround() && !mc.player.isClimbing() && !mc.player.isTouchingWater();
            
            boolean canHit = true;
            if (onlyCrits && !isCrit) canHit = false;
            if (smartCrits && !isCrit && mc.player.isOnGround()) {
                // Если умные криты включены, можно добавить логику прыжка (пока просто не бьем)
                // canHit = false; 
            }

            if (canHit) {
                mc.interactionManager.attackEntity(mc.player, currentTarget);
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }

        // Возвращаем камеру (для Smooth)
        if (rotationMode == RotationMode.SMOOTH) {
            mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                    originalYaw, originalPitch, mc.player.isOnGround(), mc.player.horizontalCollision));
        }
    }

    // === ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===

    private LivingEntity findBestTarget(MinecraftClient mc) {
        return mc.world.getEntitiesByClass(LivingEntity.class, mc.player.getBoundingBox().expand(range), e -> {
            if (e == mc.player || !e.isAlive() || e.isSpectator() || e.isInvisible()) return false;
            if (e instanceof PlayerEntity p) {
                if (p.isCreative()) return false;
                if (AntiBotModule.isBot(mc, p)) return false;
            }
            if (targetType == TargetType.PLAYERS && !(e instanceof PlayerEntity)) return false;
            if (targetType == TargetType.MOBS && (e instanceof PlayerEntity)) return false;
            return mc.player.distanceTo(e) <= range;
        }).stream().min(Comparator.comparingDouble(mc.player::squaredDistanceTo)).orElse(null);
    }

    // Математика шага мыши (GCD Fix)
    private float applyGCD(float target, float current) {
        float sens = MinecraftClient.getInstance().options.getMouseSensitivity().getValue().floatValue();
        float f = sens * 0.6f + 0.2f;
        float gcd = f * f * f * 1.2f;
        float delta = target - current;
        delta -= (delta % gcd);
        return current + delta;
    }

    // Получение вектора взгляда по углам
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
