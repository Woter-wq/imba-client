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

    public enum RotationMode { SMOOTH, LEGIT }
    public RotationMode rotationMode = RotationMode.SMOOTH;
    
    public enum TargetType { PLAYERS }
    public TargetType targetType = TargetType.PLAYERS;

    public static PlayerEntity currentTarget = null;
    private final Random random = new Random();
    
    // === СИСТЕМА РОТАЦИИ (Как в ThunderHack) ===
    private float serverYaw = 0;
    private float serverPitch = 0;
    private boolean isRotating = false;

    public KillAuraModule() { super("KillAura"); }

    public String getRotationName() { return rotationMode.name(); }
    public String getTargetName() { return "PLAYERS"; }
    public void cycleRotation() { rotationMode = (rotationMode == RotationMode.SMOOTH) ? RotationMode.LEGIT : RotationMode.SMOOTH; }
    public void cycleTarget() { }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.currentScreen != null || mc.getNetworkHandler() == null) return;

        // 1. Липкая цель
        if (currentTarget == null || !currentTarget.isAlive() || mc.player.distanceTo(currentTarget) > range || currentTarget.isRemoved()) {
            Box searchBox = mc.player.getBoundingBox().expand(range);
            currentTarget = mc.world.getEntitiesByClass(PlayerEntity.class, searchBox, e -> {
                if (e == mc.player || !e.isAlive() || e.isCreative() || e.isSpectator()) return false;
                if (AntiBotModule.isBot(mc, e)) return false;
                return true;
            }).stream().min(Comparator.comparingDouble(mc.player::squaredDistanceTo)).orElse(null);
            isRotating = false;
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

        // 4. Плавный доворот серверной головы (Bypass Grim/Matrix)
        if (!isRotating) {
            serverYaw = mc.player.getYaw();
            serverPitch = mc.player.getPitch();
            isRotating = true;
        }

        // Вычисляем дельту (разницу углов) с учетом перехода через 360 градусов
        float yawDiff = MathHelper.wrapDegrees(targetYaw - serverYaw);
        float pitchDiff = targetPitch - serverPitch;

        // Ограничиваем скорость поворота (как будто мышь двигается)
        // Настраиваем скорость: Smooth = быстрее, Legit = медленнее и плавнее
        float maxYawStep = (rotationMode == RotationMode.SMOOTH) ? 60.0f : 35.0f; 
        float maxPitchStep = (rotationMode == RotationMode.SMOOTH) ? 40.0f : 20.0f;

        // Применяем GCD Fix к разнице (Очень важно для обхода Grim)
        float fixedYawDiff = applyGCD(yawDiff, 0);
        float fixedPitchDiff = applyGCD(pitchDiff, 0);

        // Двигаем серверный угол к цели
        serverYaw += MathHelper.clamp(fixedYawDiff, -maxYawStep, maxYawStep);
        serverPitch += MathHelper.clamp(fixedPitchDiff, -maxPitchStep, maxPitchStep);
        
        // Добавляем микро-шум (дрожание руки)
        float noiseYaw = (random.nextFloat() - 0.5f) * (rotationMode == RotationMode.LEGIT ? 1.0f : 0.2f);
        float noisePitch = (random.nextFloat() - 0.5f) * (rotationMode == RotationMode.LEGIT ? 1.0f : 0.2f);

        // Отправляем пакет с текущим (промежуточным) углом на сервер
        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                serverYaw + noiseYaw, serverPitch + noisePitch, mc.player.isOnGround(), mc.player.horizontalCollision));

        // 5. Проверка рейтрейса (Бьем только если серверная голова уже смотрит на цель)
        Vec3d lookVec = getLookVector(serverYaw, serverPitch);
        boolean isLookingAtTarget = box.raycast(eyePos, eyePos.add(lookVec.multiply(range))).isPresent();

        // 6. Удар (Строго по кулдауну И если голова уже довернута)
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f && isLookingAtTarget) {
            
            // Дополнительная проверка: не бьем, если разница углов все еще слишком большая
            if (Math.abs(yawDiff) > 10.0f || Math.abs(pitchDiff) > 10.0f) return;

            boolean isCrit = mc.player.fallDistance > 0.0F && !mc.player.isOnGround() && !mc.player.isClimbing() && !mc.player.isTouchingWater();
            boolean canHit = true;
            
            if (onlyCrits && !isCrit) canHit = false;
            if (smartCrits && !isCrit && mc.player.isOnGround()) canHit = false;

            if (canHit) {
                mc.interactionManager.attackEntity(mc.player, currentTarget);
                mc.player.swingHand(Hand.MAIN_HAND);
            }
        }

        // 7. Медленный возврат камеры (чтобы античит видел, что ты продолжаешь смотреть туда же)
        if (!isLookingAtTarget || mc.player.getAttackCooldownProgress(0.5f) < 1.0f) {
            float returnSpeed = 10.0f;
            float backYawDiff = MathHelper.wrapDegrees(mc.player.getYaw() - serverYaw);
            float backPitchDiff = mc.player.getPitch() - serverPitch;
            
            serverYaw += MathHelper.clamp(applyGCD(backYawDiff, 0), -returnSpeed, returnSpeed);
            serverPitch += MathHelper.clamp(applyGCD(backPitchDiff, 0), -returnSpeed, returnSpeed);
        }
    }

    // GCD Fix для разницы углов
    private float applyGCD(float delta, float base) {
        float sens = MinecraftClient.getInstance().options.getMouseSensitivity().getValue().floatValue();
        float f = sens * 0.6f + 0.2f;
        float gcd = f * f * f * 1.2f;
        return delta - (delta % gcd);
    }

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
