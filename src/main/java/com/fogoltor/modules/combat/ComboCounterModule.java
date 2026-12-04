package com.fogoltor.modules.combat;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.NumberSetting;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

/** Лічильник ваших ударів підряд (скидається при отриманні удару або за таймаутом). */
public final class ComboCounterModule extends Module {
    private final NumberSetting timeout = add(new NumberSetting("Timeout (s)", 3, 1, 5, 0.5));
    private int combo;
    private long lastHit;

    public ComboCounterModule() {
        super("Combo Counter", "Counts your consecutive hits (display only)", Category.COMBAT);
    }

    @Override
    public void onAttack(AttackEntityEvent event) {
        if (event.target instanceof EntityLivingBase) {
            combo++;
            lastHit = System.currentTimeMillis();
        }
    }

    @Override
    public void onTick() {
        boolean expired = System.currentTimeMillis() - lastHit > (long) (timeout.getValue() * 1000.0);
        boolean gotHit = mc.thePlayer.maxHurtTime > 0 && mc.thePlayer.hurtTime == mc.thePlayer.maxHurtTime;
        if (combo > 0 && (expired || gotHit)) {
            combo = 0;
        }
    }

    @Override
    protected void onDisable() {
        combo = 0;
    }

    @Override
    public String getHudText() {
        return combo > 0 ? "Combo: " + combo : null;
    }
}
