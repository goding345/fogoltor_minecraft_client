package com.fogoltor.modules.visuals;

import com.fogoltor.gui.Theme;
import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.NumberSetting;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Mouse;

/** Відображення натиснутих клавіш руху та кнопок миші. */
public final class KeystrokesModule extends Module {
    private static final int KEY = 20;
    private static final int GAP = 2;

    private final NumberSetting posX = add(new NumberSetting("X position %", 2, 0, 95, 1));
    private final NumberSetting posY = add(new NumberSetting("Y position %", 55, 0, 85, 1));

    public KeystrokesModule() {
        super("Keystrokes", "Shows WASD, space and mouse buttons", Category.VISUALS);
    }

    @Override
    public void onRender2D(ScaledResolution resolution) {
        int x = resolution.getScaledWidth() * posX.getInt() / 100;
        int y = resolution.getScaledHeight() * posY.getInt() / 100;
        int step = KEY + GAP;
        int total = KEY * 3 + GAP * 2;
        int half = (total - GAP) / 2;

        drawKey("W", x + step, y, KEY, KEY, mc.gameSettings.keyBindForward.isKeyDown());
        drawKey("A", x, y + step, KEY, KEY, mc.gameSettings.keyBindLeft.isKeyDown());
        drawKey("S", x + step, y + step, KEY, KEY, mc.gameSettings.keyBindBack.isKeyDown());
        drawKey("D", x + step * 2, y + step, KEY, KEY, mc.gameSettings.keyBindRight.isKeyDown());
        drawKey("LMB", x, y + step * 2, half, KEY, Mouse.isButtonDown(0));
        drawKey("RMB", x + half + GAP, y + step * 2, half, KEY, Mouse.isButtonDown(1));
        drawKey("SPACE", x, y + step * 3, total, 12, mc.gameSettings.keyBindJump.isKeyDown());
    }

    private void drawKey(String label, int x, int y, int w, int h, boolean down) {
        Gui.drawRect(x, y, x + w, y + h, down ? Theme.accent() : 0x90000000);
        int textX = x + (w - mc.fontRendererObj.getStringWidth(label)) / 2;
        int textY = y + (h - mc.fontRendererObj.FONT_HEIGHT) / 2 + 1;
        mc.fontRendererObj.drawString(label, textX, textY, down ? 0xFF0E0E10 : Theme.TEXT);
    }
}
