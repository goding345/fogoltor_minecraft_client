package com.fogoltor.modules.movement;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import net.minecraft.client.entity.EntityPlayerSP;

import java.util.Locale;

/** Показує поточну швидкість руху в блоках за секунду (лише інформація). */
public final class SpeedDisplayModule extends Module {
    private final BooleanSetting vertical = add(new BooleanSetting("Include vertical", false));
    private double speed;

    public SpeedDisplayModule() {
        super("Speed Display", "Shows your movement speed in blocks per second", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        EntityPlayerSP player = mc.thePlayer;
        double dx = player.posX - player.lastTickPosX;
        double dy = vertical.isEnabled() ? player.posY - player.lastTickPosY : 0.0;
        double dz = player.posZ - player.lastTickPosZ;
        speed = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
    }

    @Override
    public String getHudText() {
        return mc.thePlayer == null ? null : String.format(Locale.ROOT, "Speed: %.2f b/s", speed);
    }
}
