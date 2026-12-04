package com.fogoltor.modules.render;

import com.fogoltor.gui.Theme;
import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.ModeSetting;
import com.fogoltor.setting.NumberSetting;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import java.util.ArrayList;
import java.util.List;

/** Власний приціл замість ванільного (суто візуальний). */
public final class CrosshairModule extends Module {
    private final ModeSetting style = add(new ModeSetting("Style", "Cross", "Cross", "Solid", "Dot"));
    private final ModeSetting color = add(new ModeSetting("Color", "Accent", "Accent", "White", "Red", "Green"));
    private final NumberSetting size = add(new NumberSetting("Size", 5, 1, 15, 1));
    private final NumberSetting gap = add(new NumberSetting("Gap", 2, 0, 10, 1));
    private final NumberSetting thickness = add(new NumberSetting("Thickness", 1, 1, 4, 1));
    private final BooleanSetting outline = add(new BooleanSetting("Outline", true));

    public CrosshairModule() {
        super("Crosshair", "Custom crosshair style, size and color", Category.RENDER);
    }

    @Override
    public void onOverlayPre(RenderGameOverlayEvent.Pre event) {
        if (event.type == RenderGameOverlayEvent.ElementType.CROSSHAIRS && mc.gameSettings.thirdPersonView == 0) {
            event.setCanceled(true);
        }
    }

    @Override
    public void onRender2D(ScaledResolution resolution) {
        if (mc.currentScreen != null || mc.gameSettings.thirdPersonView != 0) {
            return;
        }
        int cx = resolution.getScaledWidth() / 2;
        int cy = resolution.getScaledHeight() / 2;
        int t = thickness.getInt();
        int a = t / 2;
        int b = t - a;
        int s = size.getInt();
        int g = style.is("Solid") ? 0 : gap.getInt();

        List<int[]> rects = new ArrayList<int[]>();
        if (style.is("Dot")) {
            int d = Math.max(2, t + 1);
            int left = cx - d / 2;
            int top = cy - d / 2;
            rects.add(new int[]{left, top, left + d, top + d});
        } else {
            rects.add(new int[]{cx - g - s, cy - a, cx - g, cy + b});
            rects.add(new int[]{cx + g, cy - a, cx + g + s, cy + b});
            rects.add(new int[]{cx - a, cy - g - s, cx + b, cy - g});
            rects.add(new int[]{cx - a, cy + g, cx + b, cy + g + s});
        }

        if (outline.isEnabled()) {
            for (int[] r : rects) {
                Gui.drawRect(r[0] - 1, r[1] - 1, r[2] + 1, r[3] + 1, 0xFF000000);
            }
        }
        int argb = resolveColor();
        for (int[] r : rects) {
            Gui.drawRect(r[0], r[1], r[2], r[3], argb);
        }
    }

    private int resolveColor() {
        if (color.is("White")) {
            return 0xFFFFFFFF;
        }
        if (color.is("Red")) {
            return 0xFFE5534B;
        }
        if (color.is("Green")) {
            return 0xFF4ADE80;
        }
        return Theme.accent();
    }
}
