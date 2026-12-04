// language: Java 8, file: src/main/java/com/fogoltor/modules/movement/AutoBridge.java
// target: Minecraft Forge 1.8.9
package com.fogoltor.modules.movement;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.ModeSetting;
import com.fogoltor.setting.NumberSetting;
import net.minecraft.block.Block;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;

import java.util.Random;

/**
 * AutoBridge - версія, де блоки НЕ пропадають на сервері.
 *
 * Ключові фікси:
 *  - LookDown обов'язковий (pitch = 90 в момент C08) - інакше серверний
 *    rayTrace не бачить грань і відкидає постановку;
 *  - REACH = 3.9 (а не 4.3/4.5) - сервер ріже на 4.0;
 *  - C09 (HeldItemChange) явно відправляється ПЕРЕД C08 - інакше сервер
 *    думає, що в руці "нічого", і відкидає;
 *  - isBlockLoaded(pos) - блок має бути в завантаженому чанку;
 *  - один C08 на 4 тіки (ванільний rightClickDelayTimer).
 */
public final class AutoBridge extends Module {

    private static final int RIGHT_CLICK_COOLDOWN = 4;
    private static final double REACH = 3.9D;

    private final ModeSetting mode = add(new ModeSetting("Mode", "Legit", "Legit", "Fast", "GodBridge"));
    private final NumberSetting delay = add(new NumberSetting("Delay", 1.0D, 0.0D, 5.0D, 1.0D));
    private final BooleanSetting autoSwitch = add(new BooleanSetting("AutoSwitch", true));
    private final NumberSetting hitJitter = add(new NumberSetting("HitJitter", 0.15D, 0.0D, 0.3D, 0.01D));
    private final BooleanSetting forceLookDown = add(new BooleanSetting("ForceLookDown", true));

    private final Random random = new Random();
    private boolean rightClickDown;
    private int tickCounter;
    private int placeCooldown;
    private int swapBackSlot = -1;
    private int heldItemChangeCooldown;

    private float savedPitch;
    private boolean pitchOverridden;

    public AutoBridge() {
        super("AutoBridge", "Ставить блок під ноги при затиснутій ПКМ", Category.MOVEMENT);
    }

    @Override
    protected void onDisable() {
        rightClickDown = false;
        tickCounter = 0;
        placeCooldown = 0;
        swapBackSlot = -1;
        heldItemChangeCooldown = 0;
        if (pitchOverridden) {
            mc.thePlayer.rotationPitch = savedPitch;
            pitchOverridden = false;
        }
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

        if (pitchOverridden) {
            mc.thePlayer.rotationPitch = savedPitch;
            pitchOverridden = false;
        }

        if (placeCooldown > 0) {
            placeCooldown--;
        }
        if (heldItemChangeCooldown > 0) {
            heldItemChangeCooldown--;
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

        BlockPos target = resolveTargetBlock();
        if (target == null) {
            return;
        }

        if (!mc.theWorld.isBlockLoaded(target)) {
            return;
        }
        if (!mc.theWorld.isAirBlock(target)) {
            return;
        }

        String m = mode.getValue();
        if ("Legit".equalsIgnoreCase(m)) {
            if (!mc.thePlayer.onGround) {
                return;
            }
        }

        int originalSlot = mc.thePlayer.inventory.currentItem;
        int blockSlot = findBlockSlot();
        if (blockSlot == -1) {
            return;
        }

        // явно шлемо C09 ПЕРЕД C08, щоб сервер бачив правильний слот
        boolean swapped = false;
        if (autoSwitch.isEnabled() && blockSlot != originalSlot) {
            mc.thePlayer.inventory.currentItem = blockSlot;
            mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(blockSlot));
            swapBackSlot = originalSlot;
            swapped = true;
            heldItemChangeCooldown = 1;
        }

        try {
            // ОБОВ'ЯЗКОВО: pitch = 90 на момент C08 - інакше сервер не бачить грань
            if (forceLookDown.isEnabled()) {
                savedPitch = mc.thePlayer.rotationPitch;
                pitchOverridden = true;
                mc.thePlayer.rotationPitch = 90.0F;
            }

            Vec3 hit = buildHitVec(target);
            double dx = hit.xCoord - mc.thePlayer.posX;
            double dy = hit.yCoord - (mc.thePlayer.posY + mc.thePlayer.getEyeHeight());
            double dz = hit.zCoord - mc.thePlayer.posZ;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > REACH * REACH) {
                return;
            }

            // C08
            mc.playerController.onPlayerRightClick(
                    mc.thePlayer,
                    mc.theWorld,
                    mc.thePlayer.getHeldItem(),
                    target,
                    EnumFacing.UP,
                    hit
            );

            // C0A
            mc.thePlayer.swingItem();

            placeCooldown = RIGHT_CLICK_COOLDOWN;
        } finally {
            if (pitchOverridden) {
                mc.thePlayer.rotationPitch = savedPitch;
                pitchOverridden = false;
            }
            if (swapped && swapBackSlot != -1 && heldItemChangeCooldown == 0) {
                mc.thePlayer.inventory.currentItem = swapBackSlot;
                swapBackSlot = -1;
            }
        }
    }

    private BlockPos resolveTargetBlock() {
        int px = MathHelper.floor_double(mc.thePlayer.posX);
        int py = MathHelper.floor_double(mc.thePlayer.posY - 1.0D);
        int pz = MathHelper.floor_double(mc.thePlayer.posZ);

        String m = mode.getValue();
        if ("Legit".equalsIgnoreCase(m)) {
            return new BlockPos(px, py, pz);
        }

        int ahead = "GodBridge".equalsIgnoreCase(m) ? 2 : 1;

        double vx = mc.thePlayer.motionX;
        double vz = mc.thePlayer.motionZ;

        if (Math.abs(vx) < 0.01D && Math.abs(vz) < 0.01D) {
            return new BlockPos(px, py, pz);
        }

        int dx = 0, dz = 0;
        if (Math.abs(vx) > Math.abs(vz)) {
            dx = vx > 0 ? ahead : -ahead;
        } else {
            dz = vz > 0 ? ahead : -ahead;
        }

        return new BlockPos(px + dx, py, pz + dz);
    }

    private Vec3 buildHitVec(BlockPos pos) {
        double j = hitJitter.getValue();
        double jx = (random.nextDouble() - 0.5D) * j;
        double jz = (random.nextDouble() - 0.5D) * j;
        return new Vec3(
                pos.getX() + 0.5D + jx,
                pos.getY() + 1.0D,
                pos.getZ() + 0.5D + jz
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
        return rightClickDown ? mode.getValue() : null;
    }
}
