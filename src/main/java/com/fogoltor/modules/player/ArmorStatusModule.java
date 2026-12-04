package com.fogoltor.modules.player;

import com.fogoltor.gui.Theme;
import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.NumberSetting;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

/** Броня гравця з міцністю поруч із предметом. */
public final class ArmorStatusModule extends Module {
    private final NumberSetting posX = add(new NumberSetting("X position %", 90, 0, 95, 1));
    private final NumberSetting posY = add(new NumberSetting("Y position %", 45, 0, 85, 1));
    private final BooleanSetting durability = add(new BooleanSetting("Durability", true));

    public ArmorStatusModule() {
        super("Armor Status", "Shows worn armor and its durability", Category.PLAYER);
    }

    @Override
    public void onRender2D(ScaledResolution resolution) {
        int x = resolution.getScaledWidth() * posX.getInt() / 100;
        int y = resolution.getScaledHeight() * posY.getInt() / 100;
        for (int i = 0; i < 4; i++) {
            ItemStack stack = mc.thePlayer.inventory.armorItemInSlot(3 - i);
            if (stack == null) {
                continue;
            }
            int rowY = y + i * 18;
            GlStateManager.pushMatrix();
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, rowY);
            mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, stack, x, rowY);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.popMatrix();
            GlStateManager.disableLighting();
            GlStateManager.enableAlpha();
            GlStateManager.enableBlend();

            if (durability.isEnabled() && stack.isItemStackDamageable()) {
                int max = stack.getMaxDamage();
                int left = max - stack.getItemDamage();
                double ratio = max <= 0 ? 1.0 : (double) left / max;
                int color = ratio > 0.5 ? 0xFF4ADE80 : (ratio > 0.2 ? 0xFFFACC15 : 0xFFE5534B);
                mc.fontRendererObj.drawStringWithShadow(String.valueOf(left), x + 18, rowY + 4, color);
            }
        }
    }
}
