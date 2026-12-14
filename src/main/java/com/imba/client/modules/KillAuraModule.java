package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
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

    public enum RotationMode { SMOOTH, LEGIT }
    public RotationMode rotationMode = RotationMode.SMOOTH;
    
    public enum TargetType { PLAYERS }
    public TargetType targetType = TargetType.PLAYERS;

    public static PlayerEntity currentTarget = null;
    private final Random random = new Random();

    public KillAuraModule() { super("KillAura"); }

    public String getRotationName() { return rotationMode.name(); }
    public String getTargetName() { return "PLAYERS"; }
    public void cycleRotation() { rotationMode = (rotationMode == RotationMode.SMOOTH) ? RotationMode.LEGIT : RotationMode.SMOOTH; }
    public void cycleTarget() { }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.currentScreen != null) return;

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

        // 3. Умный хитбокс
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

        // 4. LEGIT ROTATION (Плавный физический доворот камеры)
        // Вычисляем разницу между текущим взглядом и целью
        float yawDiff = MathHelper.wrapDegrees(targetYaw - mc.player.getYaw());
        float pitchDiff = targetPitch - mc.player.getPitch();

        // Ограничиваем скорость поворота (Smooth быстрее, Legit медленнее и человечнее)
        float maxYawStep = (rotationMode == RotationMode.SMOOTH) ? 25.0f : 12.0f;
        float maxPitchStep = (rotationMode == RotationMode.SMOOTH) ? 15.0f : 8.0f;

        // GCD Fix (Привязка шага к чувствительности мыши)
        float fixedYawStep = applyGCD(yawDiff, mc.player.getYaw());
        float fixedPitchStep = applyGCD(pitchDiff, mc.player.getPitch());

        // Поворачиваем камеру
        mc.player.setYaw(mc.player.getYaw() + MathHelper.clamp(fixedYawStep, -maxYawStep, maxYawStep));
        mc.player.setPitch(mc.player.getPitch() + MathHelper.clamp(fixedPitchStep, -maxPitchStep, maxPitchStep));

        // Добавляем микро-шум для Legit режима
        if (rotationMode == RotationMode.LEGIT) {
            mc.player.setYaw(mc.player.getYaw() + (random.nextFloat() - 0.5f) * 0.5f);
            mc.player.setPitch(mc.player.getPitch() + (random.nextFloat() - 0.5f) * 0.5f);
        }

        // 5. Проверка рейтрейса (Бьем только если камера уже наведена)
        Vec3d lookVec = mc.player.getRotationVec(1.0F);
        boolean isLookingAtTarget = box.raycast(eyePos, eyePos.add(lookVec.multiply(range))).isPresent();

        // 6. Удар строго по кулдауну
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f && isLookingAtTarget) {
            
            // Если разница углов все еще большая (камера не довернулась), не бьем
            if (Math.abs(yawDiff) > 8.0f || Math.abs(pitchDiff) > 8.0f) return;

            boolean isCrit = mc.player.fallDistance > 0.0F && !mc.player.isOnGround() && !mc.player.isClimbing() && !mc.player.isTouchingWater();
            boolean canHit = true;
            
            if (onlyCrits && !isCrit) canHit = false;
            if (smartCrits && !isCrit && mc.player.isOnGround()) canHit = false;

            if (canHit) {
                mc.interactionManager.attackEntity(mc.player, currentTarget);
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    private float applyGCD(float delta, float current) {
        float sens = MinecraftClient.getInstance().options.getMouseSensitivity().getValue().floatValue();
        float f = sens * 0.6f + 0.2f;
        float gcd = f * f * f * 1.2f;
        return delta - (delta % gcd);
    }
}
