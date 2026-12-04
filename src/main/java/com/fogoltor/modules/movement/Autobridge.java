// language: Java 8, file: src/main/java/com/fogoltor/modules/movement/AutoBridge.java
// target: Minecraft Forge 1.8.9
package com.fogoltor.modules.movement;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.NumberSetting;
import net.minecraft.block.Block;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;

/**
 * AutoBridge - ставить блок під ноги при русі з затиснутою ПКМ.
 * Класичний "scaffold"-стиль: підкладає блок під ноги, рухаючись назад/вбік.
 * Не керує рухом, тільки ставить блок.
 */
public final class AutoBridge extends Module {

    private final NumberSetting delay = add(new NumberSetting("Delay", 1.0D, 0.0D, 5.0D, 1.0D));
    private final BooleanSetting autoSwitch = add(new BooleanSetting("AutoSwitch", true));
    private final BooleanSetting placeUnder = add(new BooleanSetting("PlaceUnder", true));

    private boolean rightClickDown;
    private int tickCounter;

    public AutoBridge() {
        super("AutoBridge", "Ставить блок під ноги при затиснутій ПКМ", Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        rightClickDown = false;
        tickCounter = 0;
    }

    @Override
    public void onMouse(MouseEvent event) {
        if (event.button == 1) {
            rightClickDown = event.buttonstate;
        }
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null || mc.theWorld == null || mc.playerController == null) {
            return;
        }
        if (mc.currentScreen != null) {
            return;
        }

        boolean holdingRight = rightClickDown
                || GameSettings.isKeyDown(mc.gameSettings.keyBindUseItem);
        if (!holdingRight) {
            return;
        }

        tickCounter++;
        if (tickCounter < delay.getInt()) {
            return;
        }
        tickCounter = 0;

        // блок під ногами
        int blockX = (int) Math.floor(mc.thePlayer.posX);
        int blockY = (int) Math.floor(mc.thePlayer.posY - 1.0D);
        int blockZ = (int) Math.floor(mc.thePlayer.posZ);
        BlockPos under = new BlockPos(blockX, blockY, blockZ);

        if (!mc.theWorld.isAirBlock(under)) {
            return;
        }
        if (mc.thePlayer.posY - (double) blockY < 0.001D) {
            return;
        }

        // якщо треба - перемикаємось на блок у хотбарі
        int originalSlot = mc.thePlayer.inventory.currentItem;
        int blockSlot = findBlockSlot();
        if (blockSlot == -1) {
            return;
        }

        if (autoSwitch.isEnabled() && blockSlot != originalSlot) {
            mc.thePlayer.inventory.currentItem = blockSlot;
        }

        try {
            // хитвектор у центр верхньої грані блока під нами
            Vec3 hit = new Vec3(blockX + 0.5D, blockY + 1.0D, blockZ + 0.5D);
            mc.playerController.onPlayerRightClick(
                    mc.thePlayer,
                    mc.theWorld,
                    mc.thePlayer.getHeldItem(),
                    under,
                    EnumFacing.UP,
                    hit
            );
            mc.thePlayer.swingItem();
        } finally {
            if (autoSwitch.isEnabled() && blockSlot != originalSlot) {
                mc.thePlayer.inventory.currentItem = originalSlot;
            }
        }
    }

    private int findBlockSlot() {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(i);
            if (stack == null || stack.stackSize <= 0) {
                continue;
            }
            if (stack.getItem() instanceof ItemBlock) {
                Block block = ((ItemBlock) stack.getItem()).getBlock();
                if (block != Blocks.air && block.isFullBlock()) {
                    return i;
                }
            }
        }
        return -1;
    }

    @Override
    public String getHudText() {
        return rightClickDown ? "Bridge" : null;
    }
}
