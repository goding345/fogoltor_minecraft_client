package com.fogoltor.modules.visuals;

import com.fogoltor.core.Fogoltor;
import com.fogoltor.gui.Theme;
import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Основний HUD: назва клієнта, FPS, інформаційні рядки модулів та список активних модулів. */
public final class HudModule extends Module {
    private final BooleanSetting watermark = add(new BooleanSetting("Watermark", true));
    private final BooleanSetting fps = add(new BooleanSetting("FPS", true));
    private final BooleanSetting info = add(new BooleanSetting("Info lines", true));
    private final BooleanSetting list = add(new BooleanSetting("Module list", true));
    private final ModeSetting listSide = add(new ModeSetting("List side", "Right", "Right", "Left"));
    private final BooleanSetting background = add(new BooleanSetting("Background", true));
    private final BooleanSetting bars = add(new BooleanSetting("Accent bar", true));

    public HudModule() {
        super("HUD", "Client name, FPS, info lines and active module list", Category.VISUALS);
        enableByDefault();
    }

    @Override
    public boolean showInList() {
        return false;
    }

    @Override
    public void onRender2D(ScaledResolution resolution) {
        if (mc.gameSettings.showDebugInfo) {
            return;
        }
        FontRenderer fr = mc.fontRendererObj;
        int accent = Theme.accent();
        int lineHeight = fr.FONT_HEIGHT + 3;
        int y = 4;

        if (watermark.isEnabled()) {
            drawEntry(Fogoltor.NAME, 6, y, accent, false);
            y += lineHeight;
        }
        if (fps.isEnabled()) {
            drawEntry("FPS: " + Minecraft.getDebugFPS(), 6, y, Theme.TEXT, false);
            y += lineHeight;
        }
        if (info.isEnabled()) {
            for (Module module : Fogoltor.getInstance().getModules().getAll()) {
                if (!module.isEnabled()) {
                    continue;
                }
                String text = module.getHudText();
                if (text != null) {
                    drawEntry(text, 6, y, Theme.TEXT, false);
                    y += lineHeight;
                }
            }
        }

        if (list.isEnabled()) {
            List<String> names = new ArrayList<String>();
            for (Module module : Fogoltor.getInstance().getModules().getAll()) {
                if (module.isEnabled() && module.showInList()) {
                    names.add(module.getName());
                }
            }
            final FontRenderer font = fr;
            Collections.sort(names, new Comparator<String>() {
                @Override
                public int compare(String first, String second) {
                    return font.getStringWidth(second) - font.getStringWidth(first);
                }
            });
            boolean right = listSide.is("Right");
            int listY = right ? 4 : y + 4;
            for (String name : names) {
                int x = right ? resolution.getScaledWidth() - fr.getStringWidth(name) - 7 : 6;
                drawEntry(name, x, listY, accent, right);
                listY += lineHeight;
            }
        }
    }

    private void drawEntry(String text, int x, int y, int color, boolean barOnRight) {
        FontRenderer fr = mc.fontRendererObj;
        int width = fr.getStringWidth(text);
        if (background.isEnabled()) {
            Gui.drawRect(x - 2, y - 1, x + width + 2, y + fr.FONT_HEIGHT + 1, 0x80000000);
        }
        if (bars.isEnabled()) {
            int barX = barOnRight ? x + width + 2 : x - 4;
            Gui.drawRect(barX, y - 1, barX + 2, y + fr.FONT_HEIGHT + 1, Theme.accent());
        }
        fr.drawStringWithShadow(text, x, y, color);
    }
}
