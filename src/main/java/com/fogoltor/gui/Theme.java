package com.fogoltor.gui;

import com.fogoltor.core.Fogoltor;
import com.fogoltor.modules.render.InterfaceModule;

/** Палітра та розміри GUI. Усе керується налаштуваннями модуля Interface. */
public final class Theme {
    public static final int TEXT = 0xFFE6E8EB;
    public static final int MUTED = 0xFF8B909A;
    public static final int OFF = 0xFF3A3D44;
    public static final int DANGER = 0xFFE5534B;

    private static final int[] ACCENTS = {0x3B82F6, 0x38BDF8, 0x6366F1, 0x14B8A6, 0xE6E8EB};

    private Theme() {
    }

    private static InterfaceModule ui() {
        return Fogoltor.getInstance().getModules().get(InterfaceModule.class);
    }

    private static int withOpacity(int rgb) {
        int alpha = (int) (255.0 * ui().opacity.getValue() / 100.0);
        return (alpha << 24) | rgb;
    }

    public static int accent() {
        return 0xFF000000 | ACCENTS[ui().accent.getIndex()];
    }

    public static int header() {
        return withOpacity(0x0A0A0B);
    }

    public static int row() {
        return withOpacity(0x1B1C1F);
    }

    public static int rowHover() {
        return withOpacity(0x2A2C31);
    }

    public static int sub() {
        return withOpacity(0x141517);
    }

    public static int rowHeight() {
        InterfaceModule ui = ui();
        if (ui.rowSize.is("Compact")) {
            return 13;
        }
        return ui.rowSize.is("Large") ? 17 : 15;
    }

    public static int panelWidth() {
        return ui().panelWidth.getInt();
    }

    public static boolean dimBackground() {
        return ui().dimBackground.isEnabled();
    }

    public static boolean tooltips() {
        return ui().tooltips.isEnabled();
    }
}
