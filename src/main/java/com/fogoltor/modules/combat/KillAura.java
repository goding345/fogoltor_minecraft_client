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
import java.util.Random;

/**
 * KillAura - два явных режима.
 *
 * Aura (default):
 *   - НЕ повертає камеру;
 *   - б'є по цілі в радіусі через attackEntity;
 *   - це класична killaura - "машу рукою, дивлюсь куди хочу".
 *
 * AimAssist:
 *   - плавно підтягує камеру до цілі;
 *   - б'є тільки коли камера вже "дивиться" на ціль;
 *   - це НЕ класична killaura, а помічник прицілювання.
 *
 * Rotate / SafeMode / CPS-джиттер - тільки в AimAssist. В Aura - нуль
 * маніпуляцій з камерою, як і має бути.
 */
public final class KillAura extends Module {

    private final ModeSetting mode = add(new ModeSetting("Mode", "Aura", "Aura", "AimAssist"));
    private final NumberSetting range = add(new NumberSetting("Range", 3.0D, 1.0D, 4.5D, 0.1D));
    private final NumberSetting cps = add(new NumberSetting("CPS", 10.0D, 4.0D, 16.0D, 1.0D));
    private final ModeSetting targets = add(new ModeSetting("Targets", "Players", "Players", "Mobs", "Both"));
    private final BooleanSetting swing = add(new BooleanSetting("Swing", true));
    private final BooleanSetting throughWalls = add(new BooleanSetting("ThroughWalls", false));

    // AimAssist-специфічні
    private final NumberSetting rotateSpeed = add(new NumberSetting("RotateSpeed", 120.0D, 30.0D, 240.0D, 10.0D));
    private final BooleanSetting aimJitter = add(new BooleanSetting("AimJitter", true));

    private final Random random = new Random();
    private long lastAttackMs;
    private EntityLivingBase currentTarget;

    public KillAura() {
        super("KillAura", "Атакує ціль в радіусі (Aura / AimAssist)", Category.COMBAT);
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
        if (mc.thePlayer.isDead || mc.thePlayer.getHealth() <= 0.0F) {
            return;
        }

        currentTarget = findTarget();
        if (currentTarget == null) {
            return;
        }

        boolean aim = "AimAssist".equalsIgnoreCase(mode.getValue());
        if (aim) {
            applyRotation(currentTarget);

            // в AimAssist б'ємо тільки коли камера "дивиться" на ціль
            double angle = getAngleToEntity(currentTarget);
            if (angle > 25.0D) {
                return; // ще не навелись - не б'ємо
            }
        }

        long now = System.currentTimeMillis();
        long delay = (long) (1000.0D / Math.max(1.0D, cps.getValue()));
        if (aim) {
            long jitter = (long) (random.nextDouble() * 80.0D) - 40L;
            delay = Math.max(60L, delay + jitter);
        }
        if (now - lastAttackMs < delay) {
            return;
        }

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
            if (!(entity instanceof EntityLivingBase)) continue;
            EntityLivingBase living = (EntityLivingBase) entity;
            if (living == mc.thePlayer || living.isDead || living.getHealth() <= 0.0F) continue;
            if (!isValidTarget(living)) continue;
            double dist = mc.thePlayer.getDistanceSqToEntity(living);
            if (dist > r * r) continue;
            if (!throughWalls.isEnabled() && !mc.thePlayer.canEntityBeSeen(living)) continue;
            if (dist < bestDist) {
                bestDist = dist;
                best = living;
            }
        }
        return best;
    }

    private boolean isValidTarget(EntityLivingBase entity) {
        String t = targets.getValue();
        if ("Players".equalsIgnoreCase(t)) return entity instanceof EntityPlayer;
        if ("Mobs".equalsIgnoreCase(t)) return entity instanceof EntityMob || entity instanceof EntityAnimal;
        return entity instanceof EntityPlayer || entity instanceof EntityMob || entity instanceof EntityAnimal;
    }

    private void applyRotation(EntityLivingBase target) {
        double dx = target.posX - mc.thePlayer.posX;
        double dy = (target.posY + target.getEyeHeight() * 0.5D)
                - (mc.thePlayer.posY + (double) mc.thePlayer.getEyeHeight());
        double dz = target.posZ - mc.thePlayer.posZ;
        double dist = MathHelper.sqrt_double(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx))) - 90.0F;
        float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));

        if (aimJitter.isEnabled()) {
            targetYaw += (float) ((random.nextDouble() - 0.5D) * 0.8D);
            targetPitch += (float) ((random.nextDouble() - 0.5D) * 0.8D);
        }

        float step = rotateSpeed.getFloat() / 20.0F;
        mc.thePlayer.rotationYaw = lerpAngle(mc.thePlayer.rotationYaw, targetYaw, step);
        mc.thePlayer.rotationPitch = lerpAngle(mc.thePlayer.rotationPitch, targetPitch, step);
    }

    private double getAngleToEntity(EntityLivingBase target) {
        double dx = target.posX - mc.thePlayer.posX;
        double dz = target.posZ - mc.thePlayer.posZ;
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx))) - 90.0F;
        return Math.abs(MathHelper.wrapAngleTo180_float(targetYaw - mc.thePlayer.rotationYaw));
    }

    private static float lerpAngle(float from, float to, float t) {
        float delta = MathHelper.wrapAngleTo180_float(to - from);
        if (Math.abs(delta) <= t) return to;
        return from + Math.signum(delta) * t;
    }

    @Override
    public String getHudText() {
        return currentTarget == null ? null
                : mode.getValue() + ": " + currentTarget.getName();
    }
}
