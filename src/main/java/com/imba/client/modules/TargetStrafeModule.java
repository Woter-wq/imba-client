package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity; // Изменили импорт
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class TargetStrafeModule extends Module {
    private int direction = 1;

    public TargetStrafeModule() { super("TargetStrafe"); }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        
        // Изменили тип на LivingEntity, так как КиллАура теперь берет в цель любых сущностей
        LivingEntity target = KillAuraModule.currentTarget;
        
        if (target == null || !target.isAlive() || mc.player.distanceTo(target) > 4.5) return;

        Vec3d toPlayer = mc.player.getPos().subtract(target.getPos()).normalize();
        Vec3d strafeDir = new Vec3d(-toPlayer.z, 0, toPlayer.x).multiply(direction);

        Vec3d nextPos = mc.player.getPos().add(strafeDir.multiply(0.2));
        BlockPos posUnder = BlockPos.ofFloored(nextPos.x, nextPos.y - 1.5, nextPos.z);
        
        if (mc.world.getBlockState(posUnder).isAir()) {
            direction *= -1;
            strafeDir = strafeDir.multiply(-1);
        }

        mc.player.addVelocity(strafeDir.x * 0.08, 0, strafeDir.z * 0.08);
        if (mc.player.age % 60 == 0) direction *= -1;
    }
}
