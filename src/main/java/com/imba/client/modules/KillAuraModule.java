package ru.redwire.module.combat;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import ru.redwire.api.event.events.PlayerTickEvent;
import ru.redwire.api.module.Category;
import ru.redwire.api.module.Module;
import ru.redwire.api.setting.BooleanSetting;
import ru.redwire.api.setting.ModeSetting;
import ru.redwire.api.setting.NumberSetting;
import ru.redwire.util.math.RotationUtil; // Убедись, что путь верный

public class LegitAura extends Module {

    public final NumberSetting range = new NumberSetting("Range", this, 4.5, 3.0, 6.0, 0.1);
    public final ModeSetting rotMode = new ModeSetting("Rotation", this, "Legit", "Legit", "Smooth");
    public final NumberSetting rotSpeed = new NumberSetting("Rot Speed", this, 10.0, 1.0, 20.0, 0.1);
    public final BooleanSetting onlyWeapon = new BooleanSetting("Only Weapon", this, true);

    private LivingEntity target;
    private int attackCooldown;
    private static final int COOLDOWN_TICKS = 6; // ~0.3 сек для версии 1.9+

    public LegitAura() {
        super("LegitAura", Category.COMBAT);
        addSettings(range, rotMode, rotSpeed, onlyWeapon);
    }

    @Override
    public void onDisable() {
        target = null;
        attackCooldown = 0;
    }

    // Этот метод должен вызываться каждый тик через твой EventBus или менеджер событий
    public void onTick(PlayerTickEvent event) {
        ClientPlayerEntity player = mc.player;
        if (player == null || !player.isAlive()) return;

        // Не работает в инвентаре, чате и GUI
        if (mc.currentScreen != null) return;

        // Проверка оружия
        ItemStack hand = player.getMainHandStack();
        if (onlyWeapon.getValue() && !(hand.getItem() instanceof SwordItem)) {
            target = null;
            return;
        }

        // Кулдаун атаки
        if (attackCooldown > 0) {
            attackCooldown--;
            return;
        }

        // Выбор и фиксация цели
        if (target == null || !isValidTarget(target)) {
            target = findNewTarget(); // Используй свой метод поиска цели
        } else if (!isValidTarget(target)) {
            target = null;
        }

        if (target == null) return;

        // Поворот к цели (Legit или Smooth)
        RotationUtil.rotateTo(target, rotMode.getValue(), rotSpeed.getValue().floatValue());

        // Проверка видимости и атака
        if (canSeeTarget(player, target)) {
            mc.interactionManager.attackEntity(player, target);
            player.swingHand(player.getActiveHand());
            attackCooldown = COOLDOWN_TICKS;
        }
    }

    // Вспомогательные методы — добавь их в конец класса

    private boolean isValidTarget(LivingEntity e) {
        if (e == mc.player || e.isDead() || e.getHealth() <= 0) return false;
        return mc.player.distanceTo(e) <= range.getValue();
    }

    private LivingEntity findNewTarget() {
        // Здесь должен быть твой код выбора ближайшего врага.
        // Если его нет, временно верни null, чтобы модуль не крашился.
        return null; 
    }

    private boolean canSeeTarget(ClientPlayerEntity from, LivingEntity to) {
        // Проверка рейкаста (видимости).
        // Если у тебя нет готового метода проверки видимости,
        // временно оставь return true, но лучше реализовать проверку через препятствия.
        return true; 
    }
}
