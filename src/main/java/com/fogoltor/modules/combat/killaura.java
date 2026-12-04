// language: Java 8, file: src/main/java/com/fogoltor/modules/combat/KillAura.java
// target: Minecraft Forge 1.8.9
package com.fogoltor.modules.combat;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.ModeSetting;
import com.fogoltor.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import java.util.List;

/**
 * KillAura - автоматична атака найближчої цілі з обмеженням CPS.
 * Шукає EntityLivingBase в радіусі Range, перевіряє видимість (опційно),
 * повертає камеру (опційно) і викликає playerController.attackEntity.
 */
public final class KillAura extends Module {

    private final NumberSetting range = add(new NumberSetting("Range", 4.2D, 1.0D, 6.0D, 0.1D));
    private final NumberSetting cps = add(new NumberSetting("CPS", 10.0D, 1.0D, 20.0D, 1.0D));
    private final BooleanSetting rotate = add(new BooleanSetting("Rotate", true));
    private final NumberSetting rotateSpeed = add(new NumberSetting("RotateSpeed", 180.0D, 30.0D, 360.0D, 10.0D));
    private final ModeSetting targets = add(new ModeSetting("Targets", "Both", "Players", "Mobs", "Both"));
    private final BooleanSetting throughWalls = add(new BooleanSetting("ThroughWalls", false));
    private final BooleanSetting swing = add(new BooleanSetting("Swing", true));

    private long lastAttackMs;
    private EntityLivingBase currentTarget;

    public KillAura() {
        super("KillAura", "Автоматично атакує найближчу ціль", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        currentTarget = null;
        lastAttackMs = 0L;
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null || mc.theWorld == null || mc.playerController == null) {
            return;
        }

        long now = System.currentTimeMillis();
        long delayMs = (long) (1000.0D / Math.max(1.0D, cps.getValue()));

        // ціль оновлюємо кожен тик - щоб бачити рух
        currentTarget = findTarget();

        if (currentTarget == null) {
            return;
        }

        if (rotate.isEnabled()) {
            applyRotation(currentTarget);
        }

        if (now - lastAttackMs < delayMs) {
            return;
        }

        // атака
        if (swing.isEnabled()) {
            mc.thePlayer.swingItem();
        }
        mc.playerController.attackEntity(mc.thePlayer, currentTarget);
        lastAttackMs = now;
    }

    private EntityLivingBase findTarget() {
        double r = range.getValue();
        List<Entity> entities = mc.theWorld.getEntitiesWithinAABB(
                EntityLivingBase.class,
                mc.thePlayer.getEntityBoundingBox().expand(r, r, r)
        );

        EntityLivingBase best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity entity : entities) {
            if (!(entity instanceof EntityLivingBase)) {
                continue;
            }
            EntityLivingBase living = (EntityLivingBase) entity;
            if (living == mc.thePlayer || living.isDead || living.getHealth() <= 0.0F) {
                continue;
            }
            if (!isValidTarget(living)) {
                continue;
            }
            double dist = mc.thePlayer.getDistanceSqToEntity(living);
            if (dist > r * r) {
                continue;
            }
            if (!throughWalls.isEnabled() && !mc.thePlayer.canEntityBeSeen(living)) {
                continue;
            }
            if (dist < bestDist) {
                bestDist = dist;
                best = living;
            }
        }
        return best;
    }

    private boolean isValidTarget(EntityLivingBase entity) {
        String mode = targets.getValue();
        if ("Players".equalsIgnoreCase(mode)) {
            return entity instanceof EntityPlayer;
        }
        if ("Mobs".equalsIgnoreCase(mode)) {
            return entity instanceof EntityMob || entity instanceof EntityAnimal;
        }
        // Both
        return entity instanceof EntityPlayer
                || entity instanceof EntityMob
                || entity instanceof EntityAnimal;
    }

    private void applyRotation(EntityLivingBase target) {
        double dx = target.posX - mc.thePlayer.posX;
        double dy = (target.posY + target.getEyeHeight() * 0.5D)
                - (mc.thePlayer.posY + (double) mc.thePlayer.getEyeHeight());
        double dz = target.posZ - mc.thePlayer.posZ;

        double dist = MathHelper.sqrt_double(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx))) - 90.0F;
        float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));

        float step = rotateSpeed.getFloat() / 20.0F;
        mc.thePlayer.rotationYaw = lerpAngle(mc.thePlayer.rotationYaw, targetYaw, step);
        mc.thePlayer.rotationPitch = lerpAngle(mc.thePlayer.rotationPitch, targetPitch, step);
    }

    private static float lerpAngle(float from, float to, float t) {
        float delta = MathHelper.wrapAngleTo180_float(to - from);
        if (Math.abs(delta) <= t) {
            return to;
        }
        return from + Math.signum(delta) * t;
    }

    @Override
    public String getHudText() {
        return currentTarget == null ? null : "Aura: " + currentTarget.getName();
    }
}
