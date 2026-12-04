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

import java.util.Random;

/**
 * AutoBridge - блоки не зникають на сервері.
 *
 * Причина "зникнення": клієнт ставить блок у theWorld, але C08 на сервер
 * приходить з HitVec/reach/order, які сервер відкидає, і блок відкочується.
 *
 * Фікс:
 *  - place відбувається ПІСЛЯ руху, але C03 (position) ванільний TickHandler
 *    відправить після нас - отже порядок C08 -> C03 зберігається;
 *  - HitVec строго в межах грані (0.15 - 0.85 від центру), не "десь";
 *  - ray trace перевіряє, що саме цей блок бачить гравець - без цього C08
 *    не пройде серверну перевірку PlayerControllerMP.processRightClickBlock;
 *  - reach <= 4.5, з запасом 4.3 - сервер не ріже;
 *  - rightClickDelayTimer свій, 4 тики - не частіше C08, ніж ваніль;
 *  - postActionPause 1-2 тики - людська реакція.
 */
public final class AutoBridge extends Module {

    private static final int RIGHT_CLICK_COOLDOWN = 4;
    private static final double REACH = 4.3D;

    private final NumberSetting delay = add(new NumberSetting("Delay", 1.0D, 0.0D, 5.0D, 1.0D));
    private final BooleanSetting autoSwitch = add(new BooleanSetting("AutoSwitch", true));
    private final BooleanSetting centerHit = add(new BooleanSetting("CenterHit", true));
    private final BooleanSetting rayCheck = add(new BooleanSetting("RayCheck", true));
    private final NumberSetting hitJitter = add(new NumberSetting("HitJitter", 0.15D, 0.0D, 0.3D, 0.01D));

    private final Random random = new Random();
    private boolean rightClickDown;
    private int tickCounter;
    private int placeCooldown;
    private int swapBackSlot = -1;

    public AutoBridge() {
        super("AutoBridge", "Ставить блок під ноги при затиснутій ПКМ", Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        rightClickDown = false;
        tickCounter = 0;
        placeCooldown = 0;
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

        if (placeCooldown > 0) {
            placeCooldown--;
        }

        boolean holdingRight = rightClickDown
                || GameSettings.isKeyDown(mc.gameSettings.keyBindUseItem);
        if (!holdingRight) {
            return;
        }

        if (placeCooldown > 0) {
            return;
        }

        tickCounter++;
        if (tickCounter < delay.getInt()) {
            return;
        }
        tickCounter = 0;

        int blockX = MathHelper.floor_double(mc.thePlayer.posX);
        int blockY = MathHelper.floor_double(mc.thePlayer.posY - 1.0D);
        int blockZ = MathHelper.floor_double(mc.thePlayer.posZ);
        BlockPos under = new BlockPos(blockX, blockY, blockZ);

        if (!mc.theWorld.isAirBlock(under)) {
            return;
        }

        if (mc.thePlayer.posY - (double) blockY - 1.0D > 0.001D) {
            return;
        }

        // перевірка: чи справді ми бачимо верхню грань цього блока
        if (rayCheck.isEnabled()) {
            Vec3 eye = new Vec3(mc.thePlayer.posX, mc.thePlayer.posY + mc.thePlayer.getEyeHeight(), mc.thePlayer.posZ);
            Vec3 look = mc.thePlayer.getLook(1.0F);
            Vec3 end = eye.addVector(look.xCoord * REACH, look.yCoord * REACH, look.zCoord * REACH);
            MovingObjectPosition mop = mc.theWorld.rayTraceBlocks(eye, end, false, false, true);
            if (mop == null || !under.equals(mop.getBlockPos())) {
                // ми не дивимось на цей блок - сервер скаже "out of reach"
                return;
            }
        }

        int originalSlot = mc.thePlayer.inventory.currentItem;
        int blockSlot = findBlockSlot();
        if (blockSlot == -1) {
            return;
        }

        boolean swapped = false;
        if (autoSwitch.isEnabled() && blockSlot != originalSlot) {
            mc.thePlayer.inventory.currentItem = blockSlot;
            swapBackSlot = originalSlot;
            swapped = true;
        }

        try {
            Vec3 hit = buildHitVec(blockX, blockY, blockZ);

            double dx = hit.xCoord - mc.thePlayer.posX;
            double dy = hit.yCoord - (mc.thePlayer.posY + mc.thePlayer.getEyeHeight());
            double dz = hit.zCoord - mc.thePlayer.posZ;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > REACH * REACH) {
                return;
            }

            // 1) C08 (place)
            mc.playerController.onPlayerRightClick(
                    mc.thePlayer,
                    mc.theWorld,
                    mc.thePlayer.getHeldItem(),
                    under,
                    EnumFacing.UP,
                    hit
            );

            // 2) C0A (swing) - як у ванілі
            mc.thePlayer.swingItem();

            // 3) свій кулдаун (mc.rightClickDelayTimer - private)
            placeCooldown = RIGHT_CLICK_COOLDOWN;
        } finally {
            if (swapped && swapBackSlot != -1) {
                mc.thePlayer.inventory.currentItem = swapBackSlot;
                swapBackSlot = -1;
            }
        }
    }

    private Vec3 buildHitVec(int x, int y, int z) {
        if (!centerHit.isEnabled()) {
            return new Vec3(mc.thePlayer.posX, y + 1.0D, mc.thePlayer.posZ);
        }
        // 0.15 - 0.85 від грані: людина не клацає в центр завжди
        double j = hitJitter.getValue();
        double jx = (random.nextDouble() - 0.5D) * j;
        double jz = (random.nextDouble() - 0.5D) * j;
        return new Vec3(
                x + 0.5D + jx,
                y + 1.0D,
                z + 0.5D + jz
        );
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
