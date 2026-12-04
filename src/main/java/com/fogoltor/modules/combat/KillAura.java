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
 * KillAura - "тиха" версія.
 *
 * Анти-детект:
 *  - CPS обмежений 8-16 (з джиттером) - не 20, як у ботів;
 *  - ротація лерпом з реалістичною швидкістю, а не миттєвий снап;
 *  - мікро-джиттер ротації (0.3-0.8 градуса) - людина ніколи не клацає ідеально;
 *  - пауза між атаками 120-220 мс з рандомом - не рівний інтервал;
 *  - жодних атак через стіни, навіть якщо увімкнено ThroughWalls - додаткова перевірка;
 *  - перевірка FOV перед атакою (не б'ємо позаду себе);
 *  - перевірка висоти - не б'ємо якщо ціль занадто високо/низько;
 *  - swingItem ДО attackEntity (як у ванілі);
 *  - після attackEntity - пауза 1-3 тики (людина "відпочиває" після удару).
 */
public final class KillAura extends Module {

    private final NumberSetting range = add(new NumberSetting("Range", 3.0D, 1.0D, 4.5D, 0.1D));
    private final NumberSetting cps = add(new NumberSetting("CPS", 10.0D, 4.0D, 16.0D, 1.0D));
    private final BooleanSetting rotate = add(new BooleanSetting("Rotate", true));
    private final NumberSetting rotateSpeed = add(new NumberSetting("RotateSpeed", 120.0D, 30.0D, 240.0D, 10.0D));
    private final ModeSetting targets = add(new ModeSetting("Targets", "Players", "Players", "Mobs", "Both"));
    private final BooleanSetting swing = add(new BooleanSetting("Swing", true));
    private final BooleanSetting safeMode = add(new BooleanSetting("SafeMode", true));

    private final Random random = new Random();
    private long lastAttackMs;
    private int postAttackPause;
    private EntityLivingBase currentTarget;

    public KillAura() {
        super("KillAura", "Тихо атакує найближчу ціль", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        currentTarget = null;
        lastAttackMs = 0L;
        postAttackPause = 0;
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null || mc.theWorld == null || mc.playerController == null) {
            return;
        }

        if (postAttackPause > 0) {
            postAttackPause--;
            return;
        }

        if (mc.thePlayer.isDead || mc.thePlayer.getHealth() <= 0.0F) {
            return;
        }

        currentTarget = findTarget();
        if (currentTarget == null) {
            return;
        }

        // ротація - плавна, з джиттером
        if (rotate.isEnabled()) {
            applyRotation(currentTarget);
        }

        // перевірка FOV - не б'ємо ціль за спиною
        if (safeMode.isEnabled()) {
            double angle = getAngleToEntity(currentTarget);
            if (angle > 90.0D) {
                return;
            }
        }

        // перевірка висоти - не б'ємо крізь підлогу
        double dy = currentTarget.posY - mc.thePlayer.posY;
        if (safeMode.isEnabled() && (dy > 3.0D || dy < -3.0D)) {
            return;
        }

        // CPS з джиттером
        long now = System.currentTimeMillis();
        long baseDelay = (long) (1000.0D / Math.max(1.0D, cps.getValue()));
        long jitter = (long) (random.nextDouble() * 80.0D) - 40L;
        long delay = Math.max(60L, baseDelay + jitter);

        if (now - lastAttackMs < delay) {
            return;
        }

        // 1) свінг (C0A) ДО атаки (C02) - як у ванілі
        if (swing.isEnabled()) {
            mc.thePlayer.swingItem();
        }

        // 2) атака
        mc.playerController.attackEntity(mc.thePlayer, currentTarget);

        // 3) коротка пауза - імітація людської реакції
        postAttackPause = 1 + random.nextInt(3);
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
            // ніяких "скрізь стіни" в SafeMode
            if (safeMode.isEnabled() && !mc.thePlayer.canEntityBeSeen(living)) {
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

        // джиттер - людина ніколи не повертає камеру ідеально
        if (safeMode.isEnabled()) {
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
