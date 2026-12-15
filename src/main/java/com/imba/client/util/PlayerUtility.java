package com.imba.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public class PlayerUtility {

    public static double squaredDistanceFromEyes(Vec3d point, MinecraftClient mc) {
        if (mc.player == null) return Double.MAX_VALUE;
        Vec3d eye = mc.player.getEyePos();
        return eye.squaredDistanceTo(point);
    }

    public static float[] calcAngle(Vec3d from, Vec3d to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));
        return new float[]{yaw, pitch};
    }

    // [THUNDER] замена Managers.PLAYER.checkRtx — RaycastContext, есть в 1.20–1.21.x
    public static boolean canSee(MinecraftClient mc, ClientPlayerEntity from, LivingEntity to, double range) {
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
            if (bhr.getPos().squaredDistanceTo(eye) < end.squaredDistanceTo(eye)) return false;
        }

        Box box = to.getBoundingBox();
        Vec3d lookVec = from.getRotationVec(1.0F);
        return box.raycast(eye, eye.add(lookVec.multiply(range))).isPresent();
    }
}
