package com.imba.client.modules;

import com.imba.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Hand;
import java.util.Comparator;
import java.util.Optional;
import java.util.Random;

public class KillAuraModule extends Module {
    private final double range = 3.0;
    private final double aimHeight = 1.5; // Бьет в грудь
    public static AbstractClientPlayerEntity currentTarget = null;
    
    // Режимы ротации
    public enum RotationMode { SILENT, NORMAL, FUNTIME, HOLY_WORLD }
    public RotationMode currentRotation = RotationMode.SILENT;
    
    private final Random random = new Random();

    public KillAuraModule() { super("KillAura"); }

    // ЭТИ ДВА МЕТОДА ИСКАЛО МЕНЮ
    public String getRotationName() {
        return currentRotation.name();
    }

    public void cycleRotation() {
        if (currentRotation == RotationMode.SILENT) currentRotation = RotationMode.NORMAL;
        else if (currentRotation == RotationMode.NORMAL) currentRotation = RotationMode.FUNTIME;
        else if (currentRotation == RotationMode.FUNTIME) currentRotation = RotationMode.HOLY_WORLD;
        else currentRotation = RotationMode.SILENT;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;

        double rangeSq = range * range;
        Optional<AbstractClientPlayerEntity> targetOpt = mc.world.getPlayers().stream()
                .filter(p -> p != mc.player)
                .filter(AbstractClientPlayerEntity::isAlive)
                .filter(p -> !p.isSpectator() && !p.isCreative())
                .filter(p -> !AntiBotModule.isBot(mc, p)) // Связь с AntiBot
                .filter(p -> mc.player.squaredDistanceTo(p) <= rangeSq)
                .min(Comparator.comparingDouble(mc.player::squaredDistanceTo));

        if (targetOpt.isEmpty()) {
            currentTarget = null;
            return;
        }
        
        currentTarget = targetOpt.get();

        float originalYaw = mc.player.getYaw();
        float originalPitch = mc.player.getPitch();

        double dx = currentTarget.getX() - mc.player.getX();
        double dy = (currentTarget.getY() + aimHeight) - mc.player.getEyeY(); 
        double dz = currentTarget.getZ() - mc.player.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));

        // Применяем ротацию в зависимости от выбранного режима
        switch (currentRotation) {
            case SILENT:
                mc.player.setYaw(targetYaw); mc.player.setPitch(targetPitch); break;
            case NORMAL:
                mc.player.setYaw((float) (originalYaw + (targetYaw - originalYaw) * 0.5));
                mc.player.setPitch((float) (originalPitch + (targetPitch - originalPitch) * 0.5)); break;
            case FUNTIME:
                mc.player.setYaw(targetYaw + (random.nextFloat() - 0.5f) * 2.0f);
                mc.player.setPitch(targetPitch + (random.nextFloat() - 0.5f) * 2.0f); break;
            case HOLY_WORLD:
                mc.player.setYaw(targetYaw); mc.player.setPitch(targetPitch + 3.0f); break;
        }

        // Атака
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            mc.interactionManager.attackEntity(mc.player, currentTarget);
            mc.player.swingHand(Hand.MAIN_HAND);
        }

        // Возврат камеры (только для Silent)
        if (currentRotation == RotationMode.SILENT) {
            mc.player.setYaw(originalYaw); mc.player.setPitch(originalPitch);
        }
    }
}
