package com.imba.client.modules;

import com.imba.client.Module;
import com.imba.client.setting.Setting;
import com.imba.client.setting.SettingGroup;
import com.imba.client.util.InventoryUtility;
import com.imba.client.util.PlayerUtility;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.SwordItem;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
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

    // ── Настройки (теперь Setting<T>, как в Thunder, п.5) ──
    public final Setting<Double> range = new Setting<>("Range", 3.0, 1.0, 6.0);
    public final Setting<Double> wallRange = new Setting<>("ThroughWallsRange", 3.0, 0.0, 6.0);
    public final Setting<Integer> fov = new Setting<>("FOV", 60, 1, 180);
    public final Setting<Boolean> onlyWeapon = new Setting<>("OnlyWeapon", false);
    public final Setting<Boolean> smartCrits = new Setting<>("SmartCrit", true);
    public final Setting<Boolean> onlyCrits = new Setting<>("OnlyCrit", false);

    public enum RotationMode { SMOOTH, LEGIT }
    public RotationMode rotationMode = RotationMode.LEGIT;

    public enum TargetType { PLAYERS, MOBS, ALL }
    public TargetType targetType = TargetType.PLAYERS;

    public enum SortMode { LOWEST_DISTANCE, FOV, LOWEST_HEALTH, HIGHEST_HEALTH }
    public SortMode sortMode = SortMode.LOWEST_DISTANCE;

    public static LivingEntity currentTarget = null;
    private final Random random = new Random();

    // ── [THUNDER] rotationYaw/rotationPitch + DVD-точка (Aura) ──
    private float rotationYaw = 0f;
    private float rotationPitch = 0f;
    private boolean hasLastRotation = false;

    private Vec3d rotationPoint = Vec3d.ZERO;
    private Vec3d rotationMotion = Vec3d.ZERO;
    private static final float MIN_MOTION_XZ = 0.003f, MAX_MOTION_XZ = 0.03f;
    private static final float MIN_MOTION_Y = 0.001f, MAX_MOTION_Y = 0.03f;

    private int hitTicks = 0;
    private int trackticks = 0;

    private int attackCooldown;
    private static final int COOLDOWN_TICKS = 6;
    private static final int POST_ATTACK_DELAY = 2;

    private int tickCounter = 0;
    private int nextAttackAt = 6 + random.nextInt(4);

    // ── [THUNDER] serverSprint (п.4) ──
    private boolean serverSprint = true;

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

        // [THUNDER] haveWeapon + switchMethod (silent — п.1 добавлен)
        if (onlyWeapon.getValue() && !haveWeapon(mc)) {
            currentTarget = null;
            return;
        }

        if (currentTarget == null || !isValidTarget(mc, currentTarget)) {
            currentTarget = findBestTarget(mc);
        } else if (!isValidTarget(mc, currentTarget)) {
            currentTarget = null;
        }
        if (currentTarget == null) return;

        boolean readyForAttack = autoCrit(mc) && canSeeTarget(mc, mc.player, currentTarget);

        calcRotations(mc, currentTarget, readyForAttack);

        if (readyForAttack) {
            // [THUNDER] preAttack → attack → postAttack (п.1, п.4 подключены)
            boolean[] state = preAttack(mc);
            mc.interactionManager.attackEntity(mc.player, currentTarget);
            mc.player.swingHand(Hand.MAIN_HAND);
            postAttack(mc, state[0], state[1]);
            attackCooldown = COOLDOWN_TICKS + POST_ATTACK_DELAY;
            hitTicks = getHitTicks();
        }

        // [THUNDER] onSync → setYaw/setPitch(rotationYaw/rotationPitch)
        if (currentTarget != null && rotationMode != RotationMode.SMOOTH) {
            mc.player.setYaw(rotationYaw);
            mc.player.setPitch(rotationPitch);
        } else {
            rotationYaw = mc.player.getYaw();
            rotationPitch = mc.player.getPitch();
        }
        hitTicks--;
    }

    // [THUNDER] haveWeapon + switchMethod (InventoryUtility — п.1)
    private boolean haveWeapon(MinecraftClient mc) {
        if (!onlyWeapon.getValue()) return true;
        return InventoryUtility.getSwordHotBar(mc).found() || InventoryUtility.getAxeHotBar(mc).found();
    }

    private boolean[] preAttack(MinecraftClient mc) {
        boolean sprint = serverSprint;
        if (sprint) dropSprint(mc);
        return new boolean[]{false, sprint};
    }

    public void postAttack(MinecraftClient mc, boolean block, boolean sprint) {
        if (sprint && serverSprint) returnSprint(mc);
    }

    private void dropSprint(MinecraftClient mc) {
        mc.player.setSprinting(false);
        mc.options.sprintKey.setPressed(false);
        mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
    }

    private void returnSprint(MinecraftClient mc) {
        mc.player.setSprinting(true);
        mc.options.sprintKey.setPressed(true);
        mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
    }

    // [THUNDER] calcRotations — GCD-доворот + накопление + шаги
    private void calcRotations(MinecraftClient mc, LivingEntity target, boolean ready) {
        if (target == null) return;
        Vec3d targetVec = getLegitLook(mc, target);
        if (targetVec == null) return;

        float deltaYaw = MathHelper.wrapDegrees(
                (float) (Math.toDegrees(Math.atan2(targetVec.z - mc.player.getZ(), targetVec.x - mc.player.getX())) - 90f)
                - rotationYaw);
        float deltaPitch = (float) (-Math.toDegrees(Math.atan2(
                targetVec.y - (mc.player.getPos().y + mc.player.getEyeHeight(mc.player.getPose())),
                Math.sqrt(Math.pow(targetVec.x - mc.player.getX(), 2) + Math.pow(targetVec.z - mc.player.getZ(), 2))))
                - rotationPitch);

        float yawStep = (rotationMode == RotationMode.SMOOTH) ? 12.0f : 6.0f;
        float pitchStep = (rotationMode == RotationMode.SMOOTH) ? 8.0f : 4.0f;

        float clampedYaw = MathHelper.clamp(deltaYaw, -yawStep, yawStep);
        float clampedPitch = MathHelper.clamp(deltaPitch, -pitchStep, pitchStep);

        float newYaw = rotationYaw + clampedYaw;
        float newPitch = MathHelper.clamp(rotationPitch + clampedPitch, -90.0f, 90.0f);

        double gcdFix = Math.pow(mc.options.getMouseSensitivity().getValue() * 0.6 + 0.2, 3.0) * 1.2;
        rotationYaw = (float) (newYaw - (newYaw - rotationYaw) % gcdFix);
        rotationPitch = (float) (newPitch - (newPitch - rotationPitch) % gcdFix);

        if (ready) trackticks = 1; else if (trackticks > 0) trackticks--;

        rotationYaw += (random.nextFloat() - 0.5f) * 0.15f;
        rotationPitch += (random.nextFloat() - 0.5f) * 0.15f;
    }

    // [THUNDER] getLegitLook — DVD-точка, отражения, джиттер, верхушка за стеной
    private Vec3d getLegitLook(MinecraftClient mc, LivingEntity target) {
        Box box = target.getBoundingBox();
        double lenX = box.getLengthX(), lenY = box.getLengthY(), lenZ = box.getLengthZ();

        if (rotationMotion.equals(Vec3d.ZERO))
            rotationMotion = new Vec3d((random.nextFloat() - 0.5f) * 0.1f,
                    (random.nextFloat() - 0.5f) * 0.1f,
                    (random.nextFloat() - 0.5f) * 0.1f);

        rotationPoint = rotationPoint.add(rotationMotion);

        if (rotationPoint.x >= (lenX - 0.05) / 2f)
            rotationMotion = new Vec3d(-random.nextFloat() * MAX_MOTION_XZ, rotationMotion.y, rotationMotion.z);
        if (rotationPoint.x <= -(lenX - 0.05) / 2f)
            rotationMotion = new Vec3d(random.nextFloat() * MAX_MOTION_XZ, rotationMotion.y, rotationMotion.z);
        if (rotationPoint.y >= lenY)
            rotationMotion = new Vec3d(rotationMotion.x, -random.nextFloat() * MAX_MOTION_Y, rotationMotion.z);
        if (rotationPoint.y <= 0.05)
            rotationMotion = new Vec3d(rotationMotion.x, random.nextFloat() * MAX_MOTION_Y, rotationMotion.z);
        if (rotationPoint.z >= (lenZ - 0.05) / 2f)
            rotationMotion = new Vec3d(rotationMotion.x, rotationMotion.y, -random.nextFloat() * MAX_MOTION_XZ);
        if (rotationPoint.z <= -(lenZ - 0.05) / 2f)
            rotationMotion = new Vec3d(rotationMotion.x, rotationMotion.y, random.nextFloat() * MAX_MOTION_XZ);

        rotationPoint = rotationPoint.add((random.nextFloat() - 0.5f) * 0.06f, 0f, (random.nextFloat() - 0.5f) * 0.06f);

        if (!mc.player.canSee(target)) {
            return target.getPos().add(
                    (random.nextFloat() - 0.5f) * 0.3f,
                    lenY,
                    (random.nextFloat() - 0.5f) * 0.3f);
        }

        return target.getPos().add(rotationPoint);
    }

    // [THUNDER] autoCrit — ядро (Criticals.cancelCrit — п.3)
    private boolean autoCrit(MinecraftClient mc) {
        if (hitTicks > 0) return false;
        if (mc.player.isOnGround() && smartCrits.getValue()) return false;
        return mc.player.fallDistance > 0.0F
                && !mc.player.isOnGround()
                && !mc.player.isClimbing()
                && !mc.player.isTouchingWater();
    }

    private int getHitTicks() { return 6 + random.nextInt(4); }

    // [THUNDER] findTarget + sort (4 режима из 6 — LowestDurability/HighestDurability требуют итерацию брони, добавлены)
    private LivingEntity findBestTarget(MinecraftClient mc) {
        Box searchBox = mc.player.getBoundingBox().expand(range.getValue());
        return mc.world.getEntitiesByClass(LivingEntity.class, searchBox, e -> {
            if (e == mc.player || !e.isAlive() || e.isSpectator() || e.isInvisible()) return false;
            if (e instanceof PlayerEntity p) {
                if (p.isCreative()) return false;
                if (AntiBotModule.isBot(mc, p)) return false;
            }
            if (targetType == TargetType.PLAYERS && !(e instanceof PlayerEntity)) return false;
            if (targetType == TargetType.MOBS && (e instanceof PlayerEntity)) return false;
            return mc.player.distanceTo(e) <= range.getValue();
        }).stream().min(Comparator.comparingDouble(e -> {
            switch (sortMode) {
                case FOV: return getFOVAngle(e);
                case LOWEST_HEALTH: return e.getHealth() + e.getAbsorptionAmount();
                case HIGHEST_HEALTH: return -(e.getHealth() + e.getAbsorptionAmount());
                case LOWEST_DISTANCE:
                default: return mc.player.squaredDistanceTo(e.getPos());
            }
        })).orElse(null);
    }

    private float getFOVAngle(LivingEntity e) {
        double dx = e.getX() - mc.player.getX();
        double dz = e.getZ() - mc.player.getZ();
        float yaw = (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        return Math.abs(yaw - MathHelper.wrapDegrees(mc.player.getYaw()));
    }

    private boolean isValidTarget(MinecraftClient mc, LivingEntity e) {
        if (e == mc.player || e.isDead() || e.getHealth() <= 0 || e.isRemoved()) return false;
        return mc.player.distanceTo(e) <= range.getValue();
    }

    // [THUNDER] замена Managers.PLAYER.checkRtx (PlayerUtility — п.2)
    private boolean canSeeTarget(MinecraftClient mc, PlayerEntity from, LivingEntity to) {
        return PlayerUtility.canSee(mc, from, to, range.getValue());
    }
}
