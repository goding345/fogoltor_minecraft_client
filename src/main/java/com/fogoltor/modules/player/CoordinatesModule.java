package com.fogoltor.modules.player;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.NumberSetting;
import net.minecraft.client.entity.EntityPlayerSP;

import java.util.Locale;

/** Координати та напрямок погляду в інформаційному блоці HUD. */
public final class CoordinatesModule extends Module {
    private final NumberSetting decimals = add(new NumberSetting("Decimals", 1, 0, 2, 1));
    private final BooleanSetting direction = add(new BooleanSetting("Direction", true));

    public CoordinatesModule() {
        super("Coordinates", "Shows XYZ and facing direction", Category.PLAYER);
    }

    @Override
    public String getHudText() {
        EntityPlayerSP player = mc.thePlayer;
        if (player == null) {
            return null;
        }
        String part = "%." + decimals.getInt() + "f";
        String text = String.format(Locale.ROOT, "XYZ: " + part + " " + part + " " + part,
                player.posX, player.posY, player.posZ);
        if (direction.isEnabled()) {
            String facing = player.getHorizontalFacing().getName();
            text += " (" + Character.toUpperCase(facing.charAt(0)) + facing.substring(1) + ")";
        }
        return text;
    }
}
