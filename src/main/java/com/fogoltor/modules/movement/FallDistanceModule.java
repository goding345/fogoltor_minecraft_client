package com.fogoltor.modules.movement;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;

import java.util.Locale;

/** Показує пройдену висоту падіння (лише інформація). */
public final class FallDistanceModule extends Module {
    private final BooleanSetting hideZero = add(new BooleanSetting("Hide when zero", true));

    public FallDistanceModule() {
        super("Fall Distance", "Shows how far you have fallen", Category.MOVEMENT);
    }

    @Override
    public String getHudText() {
        if (mc.thePlayer == null) {
            return null;
        }
        float distance = mc.thePlayer.fallDistance;
        if (hideZero.isEnabled() && distance <= 0.0F) {
            return null;
        }
        return String.format(Locale.ROOT, "Fall: %.1f", distance);
    }
}
