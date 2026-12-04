package com.fogoltor.modules.render;

import com.fogoltor.core.Fogoltor;
import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.ModeSetting;
import com.fogoltor.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

/** Налаштування вигляду ClickGUI. Клавіша Bind цього модуля відкриває GUI. */
public final class InterfaceModule extends Module {
    public final ModeSetting accent = add(new ModeSetting("Accent", "Blue", "Blue", "Sky", "Indigo", "Teal", "White"));
    public final NumberSetting opacity = add(new NumberSetting("Opacity", 90, 40, 100, 5));
    public final ModeSetting rowSize = add(new ModeSetting("Row size", "Normal", "Compact", "Normal", "Large"));
    public final NumberSetting panelWidth = add(new NumberSetting("Panel width", 110, 90, 150, 5));
    public final BooleanSetting dimBackground = add(new BooleanSetting("Dim background", false));
    public final BooleanSetting tooltips = add(new BooleanSetting("Descriptions", true));

    public InterfaceModule() {
        super("Interface", "ClickGUI look and the key that opens it", Category.RENDER);
        setDefaultKey(Keyboard.KEY_RSHIFT);
        enableByDefault();
    }

    @Override
    public boolean isToggleable() {
        return false;
    }

    @Override
    public boolean showInList() {
        return false;
    }

    @Override
    public void onKeyPress() {
        mc.displayGuiScreen(Fogoltor.getInstance().getClickGui());
    }
}
