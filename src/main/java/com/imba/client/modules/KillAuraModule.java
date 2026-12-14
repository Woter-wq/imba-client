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
    // --- Настройки ---
    public boolean showSettings = false;
    public double range = 3.0;               // ← НЕ поднимай выше 3.0 на FunTime/DexLand
    public boolean onlyCrits = false;
    public boolean smartCrits = true;
    public boolean onlyWeapon = false;

    public enum RotationMode { SMOOTH, LEGIT }
    public RotationMode rotationMode = RotationMode.LEGIT;

    public enum TargetType { PLAYERS, MOBS, ALL }
    public TargetType targetType = TargetType.PLAYERS;

    public static LivingEntity currentTarget = null;
    private final Random random = new Random();

    // --- Переменные для плавного поворота (как в ThunderHack/LiquidBounce) ---
    private float lastYaw = 0f;
    private float lastPitch = 0f;
    private boolean hasLastRotation = false;

    // ── Кулдаун атаки (тики) — отсекает пакетный спам ──────────
    private int attackCooldown;
    private static final int COOLDOWN_TICKS = 6;      // FunTime/DexLand: 6–8, не 0–2
    private static final int POST_ATTACK_DELAY = 2;   // пауза после удара (HolyWorld)

    // ── Счётчики для нерегулярного ритма (SpookyTime) ──────────
    private int tickCounter = 0;
    private int nextAttackAt = 6 + random.nextInt(4); // первый удар — через 6–9 тиков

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
        if (mc.player.getAttackCooldownProgress(0.5f) < 1.0f) return;

        // ── 1. Тиковый кулдаун (FunTime/DexLand — главный детект) ──
        if (attackCooldown > 0) { attackCooldown--; return; }

        // ── 2. Нерегулярный ритм (SpookyTime — детектит ровный интервал) ──
        tickCounter++;
        if (tickCounter < nextAttackAt) return;
        tickCounter = 0;
        nextAttackAt = 6 + random.nextInt(4); // следующий удар — через 6–9 тиков

        if (onlyWeapon && !(mc.player.getMainHandStack().getItem() instanceof SwordItem
                || mc.player.getMainHandStack().getItem() instanceof AxeItem)) {
            currentTarget = null;
            return;
        }

        // ── 3. Фиксация цели (HolyWorld — детектит перескок между тиками) ──
        if (currentTarget == null || !isValidTarget(mc, currentTarget)) {
            currentTarget = findBestTarget(mc);
        } else if (!isValidTarget(mc, currentTarget)) {
            currentTarget = null;
        }
        if (currentTarget == null) return;

        // Умный хитбокс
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

        // ── 4. FOV-фильтр жёстче (DexLand — детектит доворот >60°) ──
        float yawDiff = MathHelper.wrapDegrees(targetYaw - mc.player.getYaw());
        float pitchDiff = targetPitch - mc.player.getPitch();
        if (Math.abs(yawDiff) > 60.0f) return;   // было 90 — на DexLand палится

        if (!hasLastRotation) {
            lastYaw = mc.player.getYaw();
            lastPitch = mc.player.getPitch();
            hasLastRotation = true;
        }

        // ── 5. Шаги поворота — медленнее (FunTime/HolyWorld) ──
        float maxYawStep = (rotationMode == RotationMode.SMOOTH) ? 12.0f : 6.0f;   // было 18/10
        float maxPitchStep = (rotationMode == RotationMode.SMOOTH) ? 8.0f : 4.0f;  // было 12/6

        // GCD-фикс — твой, без изменений
        float fixedYaw = applyGCD(yawDiff);
        float fixedPitch = applyGCD(pitchDiff);

        lastYaw += MathHelper.clamp(fixedYaw, -maxYawStep, maxYawStep);
        lastPitch += MathHelper.clamp(fixedPitch, -maxPitchStep, maxPitchStep);

        // ── 6. Микро-шум — оставлен, но амплитуда 0.15 (не 0.25) ──
        mc.player.setYaw(lastYaw + (random.nextFloat() - 0.5f) * 0.15f);
        mc.player.setPitch(lastPitch + (random.nextFloat() - 0.5f) * 0.15f);

        // ── 7. Проверка видимости сквозь стены (все античиты) ──
        if (!canSeeTarget(mc, mc.player, currentTarget)) return;

        // Рейтрейс по хитбоксу
        Vec3d lookVec = mc.player.getRotationVec(1.0F);
        boolean rayHits = box.raycast(eyePos, eyePos.add(lookVec.multiply(range))).isPresent();

        // ── 8. Порог удара — уже (HolyWorld — детектит удар при 8°) ──
        if (rayHits && Math.abs(yawDiff) <= 5.0f && Math.abs(pitchDiff) <= 5.0f) {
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
                attackCooldown = COOLDOWN_TICKS + POST_ATTACK_DELAY; // 6+2 = 8 тиков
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

    // ── Единая проверка «жива и в радиусе» ──────────────────────
    private boolean isValidTarget(MinecraftClient mc, LivingEntity e) {
        if (e == mc.player || e.isDead() || e.getHealth() <= 0 || e.isRemoved()) return false;
        return mc.player.distanceTo(e) <= range;
    }

    // ── Рейкаст от глаз до центра хитбокса (отсекает стены) ────
    private boolean canSeeTarget(MinecraftClient mc, PlayerEntity from, LivingEntity to) {
        Vec3d eye = from.getEyePos();
        Vec3d end = to.getBoundingBox().getCenter();
        // Если между глазом и центром цели есть блок — не бьём
        return mc.world.raycast(new net.minecraft.util.hit.HitContext(eye, end, net.minecraft.util.hit.HitResult.Type.BLOCK)).getType() == net.minecraft.util.hit.HitResult.Type.MISS;
    }

    private float applyGCD(float delta) {
        float sens = MinecraftClient.getInstance().options.getMouseSensitivity().getValue().floatValue();
        float f = sens * 0.6f + 0.2f;
        float gcd = f * f * f * 1.2f;
        return delta - (delta % gcd);
    }
            }
