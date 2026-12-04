package com.fogoltor.modules.visuals;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.KeySetting;
import com.fogoltor.setting.NumberSetting;
import net.minecraftforge.client.event.FOVUpdateEvent;
import org.lwjgl.input.Keyboard;

/** Наближення камери, поки утримується клавіша зуму. */
public final class ZoomModule extends Module {
    private final KeySetting zoomKey = add(new KeySetting("Zoom key", Keyboard.KEY_C));
    private final NumberSetting factor = add(new NumberSetting("Factor", 4, 1.5, 10, 0.5));
    private final BooleanSetting cinematic = add(new BooleanSetting("Smooth camera", true));

    private boolean zooming;
    private boolean previousSmooth;

    public ZoomModule() {
        super("Zoom", "Hold the zoom key to magnify the view", Category.VISUALS);
    }

    @Override
    public void onTick() {
        int key = zoomKey.getKey();
        boolean wanted = mc.currentScreen == null && key > 0 && Keyboard.isKeyDown(key);
        if (wanted == zooming) {
            return;
        }
        zooming = wanted;
        if (cinematic.isEnabled()) {
            if (wanted) {
                previousSmooth = mc.gameSettings.smoothCamera;
                mc.gameSettings.smoothCamera = true;
            } else {
                mc.gameSettings.smoothCamera = previousSmooth;
            }
        }
    }

    @Override
    public void onFov(FOVUpdateEvent event) {
        if (zooming) {
            event.newfov = event.fov / factor.getFloat();
        }
    }

    @Override
    protected void onDisable() {
        if (zooming && cinematic.isEnabled()) {
            mc.gameSettings.smoothCamera = previousSmooth;
        }
        zooming = false;
    }
}
