package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Comparator;
import java.util.Random;

public class KillAuraModule extends Module {
    // --- Настройки ---
    public boolean showSettings = false;
    public double range = 3.0;
    public boolean onlyCrits = false;
    public boolean smartCrits = true;
    public boolean onlyWeapon = false;

    public enum RotationMode { SMOOTH, LEGIT }
    public RotationMode rotationMode = RotationMode.LEGIT;

    public enum TargetType { PLAYERS, MOBS, ALL }
    public TargetType targetType = TargetType.PLAYERS;

    public static LivingEntity currentTarget = null;
    private final Random random = new Random();

    // --- Плавный поворот с накоплением угла ---
    private float lastYaw = 0f;
    private float lastPitch = 0f;
    private boolean hasLastRotation = false;

    // --- Точка прицеливания внутри хитбокса цели (движется между ударами) ---
    private Vec3d aimPointOffset = Vec3d.ZERO;
    private Vec3d aimPointMotion = Vec3d.ZERO;
    private static final float MIN_MOTION_XZ = 0.003f, MAX_MOTION_XZ = 0.03f;
    private static final float MIN_MOTION_Y  = 0.001f, MAX_MOTION_Y  = 0.03f;

    // --- Кулдаун атаки (тики) ---
    private int attackCooldown;
    private static final int COOLDOWN_TICKS = 6;
    private static final int POST_ATTACK_DELAY = 2;

    // --- Нерегулярный ритм ударов ---
    private int tickCounter = 0;
    private int nextAttackAt = 6 + random.nextInt(4);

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

        if (attackCooldown > 0) { attackCooldown--; return; }

        tickCounter++;
        if (tickCounter < nextAttackAt) return;
        tickCounter = 0;
        nextAttackAt = 6 + random.nextInt(4);

        if (onlyWeapon && !(mc.player.getMainHandStack().getItem() instanceof SwordItem
                || mc.player.getMainHandStack().getItem() instanceof AxeItem)) {
            currentTarget = null;
            return;
        }

        if (currentTarget == null || !isValidTarget(mc, currentTarget)) {
            currentTarget = findBestTarget(mc);
        } else if (!isValidTarget(mc, currentTarget)) {
            currentTarget = null;
        }
        if (currentTarget == null) return;

        // Точка удара гуляет по хитбоксу, а не стоит в центре
        Vec3d aim = getMovingAimPoint(currentTarget, mc);
        Box box = currentTarget.getBoundingBox();
        Vec3d eyePos = mc.player.getEyePos();
        double targetX = aim.x;
        double targetY = aim.y;
        double targetZ = aim.z;

        double dx = targetX - eyePos.x;
        double dy = targetY - eyePos.y;
        double dz = targetZ - eyePos.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

        float yawDiff = MathHelper.wrapDegrees(targetYaw - mc.player.getYaw());
        float pitchDiff = targetPitch - mc.player.getPitch();
        if (Math.abs(yawDiff) > 60.0f) return;

        if (!hasLastRotation) {
            lastYaw = mc.player.getYaw();
            lastPitch = mc.player.getPitch();
            hasLastRotation = true;
        }

        float maxYawStep = (rotationMode == RotationMode.SMOOTH) ? 12.0f : 6.0f;
        float maxPitchStep = (rotationMode == RotationMode.SMOOTH) ? 8.0f : 4.0f;

        float fixedYaw = applyGCD(yawDiff);
        float fixedPitch = applyGCD(pitchDiff);

        lastYaw += MathHelper.clamp(fixedYaw, -maxYawStep, maxYawStep);
        lastPitch += MathHelper.clamp(fixedPitch, -maxPitchStep, maxPitchStep);

        mc.player.setYaw(lastYaw + (random.nextFloat() - 0.5f) * 0.15f);
        mc.player.setPitch(lastPitch + (random.nextFloat() - 0.5f) * 0.15f);

        if (!canSeeTarget(mc, mc.player, currentTarget)) return;

        Vec3d lookVec = mc.player.getRotationVec(1.0F);
        boolean rayHits = box.raycast(eyePos, eyePos.add(lookVec.multiply(range))).isPresent();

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
                attackCooldown = COOLDOWN_TICKS + POST_ATTACK_DELAY;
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

    private boolean isValidTarget(MinecraftClient mc, LivingEntity e) {
        if (e == mc.player || e.isDead() || e.getHealth() <= 0 || e.isRemoved()) return false;
        return mc.player.distanceTo(e) <= range;
    }

    // Точка прицеливания не стоит в центре хитбокса — она плавно движется
    // внутри него и отталкивается от стенок. Снаружи выглядит как живая наводка.
    private Vec3d getMovingAimPoint(LivingEntity target, MinecraftClient mc) {
        Box box = target.getBoundingBox();
        double lenX = box.getLengthX(), lenY = box.getLengthY(), lenZ = box.getLengthZ();

        if (aimPointMotion.equals(Vec3d.ZERO))
            aimPointMotion = new Vec3d((random.nextFloat() - 0.5f) * 0.1f,
                    (random.nextFloat() - 0.5f) * 0.1f,
                    (random.nextFloat() - 0.5f) * 0.1f);

        aimPointOffset = aimPointOffset.add(aimPointMotion);

        if (aimPointOffset.x >= (lenX - 0.05) / 2f)
            aimPointMotion = new Vec3d(-random.nextFloat() * MAX_MOTION_XZ, aimPointMotion.y, aimPointMotion.z);
        if (aimPointOffset.x <= -(lenX - 0.05) / 2f)
            aimPointMotion = new Vec3d(random.nextFloat() * MAX_MOTION_XZ, aimPointMotion.y, aimPointMotion.z);
        if (aimPointOffset.y >= lenY)
            aimPointMotion = new Vec3d(aimPointMotion.x, -random.nextFloat() * MAX_MOTION_Y, aimPointMotion.z);
        if (aimPointOffset.y <= 0.05)
            aimPointMotion = new Vec3d(aimPointMotion.x, random.nextFloat() * MAX_MOTION_Y, aimPointMotion.z);
        if (aimPointOffset.z >= (lenZ - 0.05) / 2f)
            aimPointMotion = new Vec3d(aimPointMotion.x, aimPointMotion.y, -random.nextFloat() * MAX_MOTION_XZ);
        if (aimPointOffset.z <= -(lenZ - 0.05) / 2f)
            aimPointMotion = new Vec3d(aimPointMotion.x, aimPointMotion.y, random.nextFloat() * MAX_MOTION_XZ);

        aimPointOffset = aimPointOffset.add((random.nextFloat() - 0.5f) * 0.06f, 0f, (random.nextFloat() - 0.5f) * 0.06f);

        // Цель за стеной — целимся в верх хитбокса
        if (!mc.player.canSee(target)) {
            return target.getPos().add(
                    (random.nextFloat() - 0.5f) * 0.3f,
                    lenY,
                    (random.nextFloat() - 0.5f) * 0.3f);
        }

        return target.getPos().add(aimPointOffset);
    }

    private boolean canSeeTarget(MinecraftClient mc, PlayerEntity from, LivingEntity to) {
        Vec3d eye = from.getEyePos();
        Vec3d end = to.getBoundingBox().getCenter();

        RaycastContext context = new RaycastContext(
                eye, end,
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                from
        );
        BlockHitResult bhr = mc.world.raycast(context);

        if (bhr.getType() == HitResult.Type.BLOCK) {
            Vec3d hitPos = bhr.getPos();
            if (hitPos.squaredDistanceTo(eye) < end.squaredDistanceTo(eye)) {
                return false;
            }
        }

        Box box = to.getBoundingBox();
        Vec3d lookVec = from.getRotationVec(1.0F);
        return box.raycast(eye, eye.add(lookVec.multiply(range))).isPresent();
    }

    private float applyGCD(float delta) {
        float sens = MinecraftClient.getInstance().options.getMouseSensitivity().getValue().floatValue();
        float f = sens * 0.6f + 0.2f;
        float gcd = f * f * f * 1.2f;
        return delta - (delta % gcd);
    }
            }
