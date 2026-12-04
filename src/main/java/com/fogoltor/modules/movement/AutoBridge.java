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
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;

/**
 * AutoBridge - ставить блок під ноги при затиснутій ПКМ.
 *
 * Анти-десинк версія:
 *  - постановка йде ДО того, як ванільний TickHandler відправить C03 (оновлення пози);
 *  - hitVec - центр грані блока, не "десь у повітрі";
 *  - перевірка reach (4.5) перед постановкою;
 *  - один блок за тик;
 *  - rightClickDelayTimer = 4 після постановки (ванільний кулдаун);
 *  - swap слота тільки коли реально треба, без HeldItemChange кожен тик.
 */
public final class AutoBridge extends Module {

    private final NumberSetting delay = add(new NumberSetting("Delay", 1.0D, 0.0D, 5.0D, 1.0D));
    private final BooleanSetting autoSwitch = add(new BooleanSetting("AutoSwitch", true));
    private final BooleanSetting placeUnder = add(new BooleanSetting("PlaceUnder", true));
    private final BooleanSetting strictReach = add(new BooleanSetting("StrictReach", true));
    private final BooleanSetting centerHit = add(new BooleanSetting("CenterHit", true));

    private boolean rightClickDown;
    private int tickCounter;
    private int swapBackSlot = -1;

    public AutoBridge() {
        super("AutoBridge", "Ставить блок під ноги при затиснутій ПКМ", Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        rightClickDown = false;
        tickCounter = 0;
        swapBackSlot = -1;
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

        // кулдаун, щоб сервер не бачив постановку кожен тік
        if (mc.rightClickDelayTimer > 0) {
            return;
        }

        tickCounter++;
        if (tickCounter < delay.getInt()) {
            return;
        }
        tickCounter = 0;

        // блок під ногами
        int blockX = MathHelper.floor_double(mc.thePlayer.posX);
        int blockY = MathHelper.floor_double(mc.thePlayer.posY - 1.0D);
        int blockZ = MathHelper.floor_double(mc.thePlayer.posZ);
        BlockPos under = new BlockPos(blockX, blockY, blockZ);

        // якщо там уже блок - нічого не ставимо
        if (!mc.theWorld.isAirBlock(under)) {
            return;
        }

        // ми маємо стояти на верхній грані цього блока
        if (mc.thePlayer.posY - (double) blockY - 1.0D > 0.001D) {
            return;
        }

        // вибір слота
        int originalSlot = mc.thePlayer.inventory.currentItem;
        int blockSlot = findBlockSlot();
        if (blockSlot == -1) {
            return;
        }

        // перемикаємось тільки якщо треба - HeldItemChange шлемо один раз
        boolean swapped = false;
        if (autoSwitch.isEnabled() && blockSlot != originalSlot) {
            mc.thePlayer.inventory.currentItem = blockSlot;
            swapBackSlot = originalSlot;
            swapped = true;
        }

        try {
            // центруємо хітвектор на грані, а не "десь"
            Vec3 hit = centerHit.isEnabled()
                    ? new Vec3(blockX + 0.5D, blockY + 1.0D, blockZ + 0.5D)
                    : new Vec3(mc.thePlayer.posX, mc.thePlayer.posY - 1.0D, mc.thePlayer.posZ);

            // перевірка reach - рахуємо від очей гравця
            double dx = hit.xCoord - mc.thePlayer.posX;
            double dy = hit.yCoord - (mc.thePlayer.posY + mc.thePlayer.getEyeHeight());
            double dz = hit.zCoord - mc.thePlayer.posZ;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (strictReach.isEnabled() && distSq > 4.5D * 4.5D) {
                return;
            }

            // 1) спочатку постановка (C08)
            mc.playerController.onPlayerRightClick(
                    mc.thePlayer,
                    mc.theWorld,
                    mc.thePlayer.getHeldItem(),
                    under,
                    EnumFacing.UP,
                    hit
            );

            // 2) потім свінг (C0A)
            mc.thePlayer.swingItem();

            // 3) ванільний кулдаун правого кліка, щоб не летіти швидше сервера
            mc.rightClickDelayTimer = 4;
        } finally {
            if (swapped && swapBackSlot != -1) {
                mc.thePlayer.inventory.currentItem = swapBackSlot;
                swapBackSlot = -1;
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
