package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.Random;

public class KillAuraModule extends Module {
    // --- Настройки для GUI ---
    public boolean showSettings = false;
    public double range = 3.0;
    public boolean onlyCrits = false;
    public boolean smartCrits = true;
    public boolean onlyWeapon = false;

    // Две скорости доворота (Smooth / Legit)
    public enum RotationMode { SMOOTH, LEGIT }
    public RotationMode rotationMode = RotationMode.LEGIT; // По умолчанию легитный

    // Цели (PLAYERS / MOBS / ALL)
    public enum TargetType { PLAYERS, MOBS, ALL }
    public TargetType targetType = TargetType.PLAYERS;

    public static LivingEntity currentTarget = null;
    private final Random random = new Random();

    public KillAuraModule() { super("LegitAura"); }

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
        if (mc.player == null || mc.world == null || mc.currentScreen != null) return;

        // 1. Кулдаун атаки (1.9+)
        if (mc.player.getAttackCooldownProgress(0.5f) < 1.0f) return;

        // 2. Проверка оружия
        if (onlyWeapon && !(mc.player.getMainHandStack().getItem() instanceof SwordItem
                || mc.player.getMainHandStack().getItem() instanceof AxeItem)) {
            return;
        }

        // 3. Липкая цель
        if (currentTarget == null || !currentTarget.isAlive()
                || mc.player.distanceTo(currentTarget) > range
                || currentTarget.isRemoved()) {
            currentTarget = findBestTarget(mc);
        }

        if (currentTarget == null) return;

        // 4. Умный хитбокс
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

        // 5. Плавный физический доворот камеры (LEGIT)
        float yawDiff = MathHelper.wrapDegrees(targetYaw - mc.player.getYaw());
        float pitchDiff = targetPitch - mc.player.getPitch();

        // Скорость доворота: SMOOTH быстрее, LEGIT медленнее и человечнее
        float maxYawStep = (rotationMode == RotationMode.SMOOTH) ? 18.0f : 10.0f;
        float maxPitchStep = (rotationMode == RotationMode.SMOOTH) ? 12.0f : 6.0f;

        float fixedYaw = applyGCD(yawDiff);
        float fixedPitch = applyGCD(pitchDiff);

        mc.player.setYaw(mc.player.getYaw() + MathHelper.clamp(fixedYaw, -maxYawStep, maxYawStep));
        mc.player.setPitch(mc.player.getPitch() + MathHelper.clamp(fixedPitch, -maxPitchStep, maxPitchStep));

        // Микро-шум (имитация дрожи руки)
        mc.player.setYaw(mc.player.getYaw() + (random.nextFloat() - 0.5f) * 0.25f);
        mc.player.setPitch(mc.player.getPitch() + (random.nextFloat() - 0.5f) * 0.25f);

        // 6. Проверка рейтрейса (прицел должен реально попадать в хитбокс)
        Vec3d lookVec = mc.player.getRotationVec(1.0F);
        boolean rayHits = box.raycast(eyePos, eyePos.add(lookVec.multiply(range))).isPresent();

        // 7. Удар
        if (rayHits && Math.abs(yawDiff) <= 8.0f && Math.abs(pitchDiff) <= 8.0f) {
            boolean isCrit = mc.player.fallDistance > 0.0F
                    && !mc.player.isOnGround()
                    && !mc.player.isClimbing()
                    && !mc.player.isTouchingWater();

            boolean canHit = true;
            if (onlyCrits && !isCrit) canHit = false;
            if (smartCrits && !isCrit && mc.player.isOnGround()) canHit = false;

            if (canHit) {
                mc.interactionManager.attackEntity(mc.player, currentTarget);
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    private LivingEntity findBestTarget(MinecraftClient mc) {
        Box searchBox = mc.player.getBoundingBox().expand(range);
        return mc.world.getEntitiesByClass(LivingEntity.class, searchBox, e -> {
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

    private float applyGCD(float delta) {
        float sens = MinecraftClient.getInstance().options.getMouseSensitivity().getValue().floatValue();
        float f = sens * 0.6f + 0.2f;
        float gcd = f * f * f * 1.2f;
        return delta - (delta % gcd);
    }
}
