package com.fogoltor.modules.combat;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import net.minecraftforge.client.event.MouseEvent;

import java.util.ArrayDeque;
import java.util.Deque;

/** Показує кількість ваших натискань кнопок миші за секунду (лише інформація). */
public final class CpsCounterModule extends Module {
    private final BooleanSetting showRight = add(new BooleanSetting("Show right button", true));
    private final Deque<Long> left = new ArrayDeque<Long>();
    private final Deque<Long> right = new ArrayDeque<Long>();

    public CpsCounterModule() {
        super("CPS Counter", "Shows your clicks per second (display only)", Category.COMBAT);
    }

    @Override
    public void onMouse(MouseEvent event) {
        if (!event.buttonstate) {
            return;
        }
        long now = System.currentTimeMillis();
        if (event.button == 0) {
            left.addLast(now);
        } else if (event.button == 1) {
            right.addLast(now);
        }
    }

    private static int count(Deque<Long> clicks) {
        long limit = System.currentTimeMillis() - 1000L;
        while (!clicks.isEmpty() && clicks.peekFirst() < limit) {
            clicks.pollFirst();
        }
        return clicks.size();
    }

    @Override
    protected void onDisable() {
        left.clear();
        right.clear();
    }

    @Override
    public String getHudText() {
        String text = "CPS: " + count(left);
        return showRight.isEnabled() ? text + " | " + count(right) : text;
    }
}
