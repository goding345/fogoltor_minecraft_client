package com.fogoltor.event;

import com.fogoltor.module.Module;
import com.fogoltor.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/** Події FML-шини: тіки та клавіатура. */
public final class FmlEvents {
    private final ModuleManager modules;
    private final Minecraft mc = Minecraft.getMinecraft();

    public FmlEvents(ModuleManager modules) {
        this.modules = modules;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        for (Module module : modules.getAll()) {
            if (module.isEnabled()) {
                module.onTick();
            }
        }
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (!Keyboard.getEventKeyState() || mc.currentScreen != null) {
            return;
        }
        int key = Keyboard.getEventKey();
        if (key == Keyboard.KEY_NONE) {
            return;
        }
        for (Module module : modules.getAll()) {
            if (module.getKey() == key) {
                module.onKeyPress();
            }
        }
    }
}
