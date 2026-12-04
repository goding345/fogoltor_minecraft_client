package com.fogoltor.gui;

import com.fogoltor.config.ConfigManager;
import com.fogoltor.core.Fogoltor;
import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.module.ModuleManager;
import com.fogoltor.modules.render.InterfaceModule;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.KeySetting;
import com.fogoltor.setting.ModeSetting;
import com.fogoltor.setting.NumberSetting;
import com.fogoltor.setting.Setting;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Мінімалістичний ClickGUI з панелями за категоріями та панеллю конфігів.
 * ЛКМ - вмикнути/змінити, ПКМ - розгорнути налаштування / попереднє значення,
 * колесо миші - прокрутка, перетягування заголовка - переміщення панелі.
 */
public final class ClickGuiScreen extends GuiScreen {

    private enum Kind { HEADER, MODULE, BOOLEAN, NUMBER, MODE, KEY, CONFIG_NEW, CONFIG }

    private static final class Panel {
        final String title;
        final Category category;
        int x;
        int y;
        boolean open = true;

        Panel(String title, Category category) {
            this.title = title;
            this.category = category;
        }

        String id() {
            return category == null ? "CONFIGS" : category.name();
        }
    }

    private static final class Row {
        final Kind kind;
        final Panel panel;
        final Module module;
        final Setting<?> setting;
        final String text;
        final int x;
        final int y;
        final int w;
        final int h;

        Row(Kind kind, Panel panel, Module module, Setting<?> setting, String text, int x, int y, int w, int h) {
            this.kind = kind;
            this.panel = panel;
            this.module = module;
            this.setting = setting;
            this.text = text;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Panel> panels = new ArrayList<Panel>();
    private final List<Row> rows = new ArrayList<Row>();
    private final List<String> configNames = new ArrayList<String>();
    private final StringBuilder nameBuffer = new StringBuilder();

    private int scroll;
    private boolean laidOut;
    private Panel dragPanel;
    private int dragOffsetX;
    private int dragOffsetY;
    private NumberSetting dragSlider;
    private int dragBarX;
    private int dragBarW;
    private KeySetting listening;
    private boolean naming;
    private Module hoveredModule;

    public ClickGuiScreen() {
        for (Category category : Category.values()) {
            panels.add(new Panel(category.getDisplayName(), category));
        }
        panels.add(new Panel("Configs", null));
        loadLayout();
    }

    // ---------------------------------------------------------------- життєвий цикл

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        refreshConfigs();
        if (!laidOut) {
            autoLayout();
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        dragPanel = null;
        dragSlider = null;
        listening = null;
        naming = false;
        saveLayout();
        Fogoltor fogoltor = Fogoltor.getInstance();
        fogoltor.getConfigs().save(Fogoltor.DEFAULT_CONFIG, fogoltor.getModules());
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ---------------------------------------------------------------- розкладка та збереження

    private File layoutFile() {
        return new File(Fogoltor.getInstance().getConfigs().getRoot(), "layout.json");
    }

    private void loadLayout() {
        JsonObject root = ConfigManager.readJson(layoutFile());
        if (root == null) {
            return;
        }
        boolean complete = true;
        for (Panel panel : panels) {
            if (!root.has(panel.id()) || !root.get(panel.id()).isJsonObject()) {
                complete = false;
                continue;
            }
            JsonObject object = root.getAsJsonObject(panel.id());
            try {
                panel.x = object.get("x").getAsInt();
                panel.y = object.get("y").getAsInt();
                panel.open = object.get("open").getAsBoolean();
            } catch (RuntimeException ex) {
                complete = false;
            }
        }
        laidOut = complete;
    }

    private void saveLayout() {
        JsonObject root = new JsonObject();
        for (Panel panel : panels) {
            JsonObject object = new JsonObject();
            object.addProperty("x", panel.x);
            object.addProperty("y", panel.y);
            object.addProperty("open", panel.open);
            root.add(panel.id(), object);
        }
        ConfigManager.writeJson(layoutFile(), root);
    }

    private void autoLayout() {
        ModuleManager modules = Fogoltor.getInstance().getModules();
        int panelWidth = Theme.panelWidth();
        int rowHeight = Theme.rowHeight();
        int x = 8;
        int y = 8;
        int lineBottom = y;
        for (Panel panel : panels) {
            if (x > 8 && x + panelWidth > width - 4) {
                x = 8;
                y = lineBottom + 8;
                lineBottom = y;
            }
            panel.x = x;
            panel.y = y;
            int count = panel.category == null ? 2 : modules.getByCategory(panel.category).size();
            lineBottom = Math.max(lineBottom, y + rowHeight + 4 + count * rowHeight);
            x += panelWidth + 8;
        }
        laidOut = true;
    }

    private void refreshConfigs() {
        configNames.clear();
        configNames.addAll(Fogoltor.getInstance().getConfigs().list());
    }

    // ---------------------------------------------------------------- побудова рядків

    private static Kind kindOf(Setting<?> setting) {
        if (setting instanceof BooleanSetting) {
            return Kind.BOOLEAN;
        }
        if (setting instanceof NumberSetting) {
            return Kind.NUMBER;
        }
        if (setting instanceof ModeSetting) {
            return Kind.MODE;
        }
        return Kind.KEY;
    }

    private int buildRows() {
        rows.clear();
        ModuleManager modules = Fogoltor.getInstance().getModules();
        int w = Theme.panelWidth();
        int rh = Theme.rowHeight();
        int bottom = 0;
        for (Panel panel : panels) {
            int x = panel.x;
            int y = panel.y + scroll;
            rows.add(new Row(Kind.HEADER, panel, null, null, panel.title, x, y, w, rh + 4));
            y += rh + 4;
            if (panel.open) {
                if (panel.category != null) {
                    for (Module module : modules.getByCategory(panel.category)) {
                        rows.add(new Row(Kind.MODULE, panel, module, null, null, x, y, w, rh));
                        y += rh;
                        if (module.isGuiExpanded()) {
                            for (Setting<?> setting : module.getSettings()) {
                                Kind kind = kindOf(setting);
                                int h = kind == Kind.NUMBER ? rh + 6 : rh;
                                rows.add(new Row(kind, panel, module, setting, null, x, y, w, h));
                                y += h;
                            }
                        }
                    }
                } else {
                    rows.add(new Row(Kind.CONFIG_NEW, panel, null, null, null, x, y, w, rh));
                    y += rh;
                    for (String name : configNames) {
                        rows.add(new Row(Kind.CONFIG, panel, null, null, name, x, y, w, rh));
                        y += rh;
                    }
                }
            }
            bottom = Math.max(bottom, y);
        }
        return bottom;
    }

    // ---------------------------------------------------------------- відмальовування

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (Theme.dimBackground()) {
            drawRect(0, 0, width, height, 0x90000000);
        }
        updateDrags(mouseX, mouseY);

        int bottom = buildRows();
        int minScroll = Math.min(0, height - 10 - (bottom - scroll));
        if (scroll < minScroll) {
            scroll = minScroll;
        }

        hoveredModule = null;
        for (Row row : rows) {
            renderRow(row, mouseX, mouseY);
        }

        if (hoveredModule != null && Theme.tooltips()) {
            drawTooltip(hoveredModule.getDescription(), mouseX, mouseY);
        }

        String hint = Fogoltor.NAME + " " + Fogoltor.VERSION + "  |  LMB: toggle  RMB: settings  Scroll: move";
        fontRendererObj.drawString(hint, width - fontRendererObj.getStringWidth(hint) - 4, height - 11, Theme.MUTED);
    }

    private void updateDrags(int mouseX, int mouseY) {
        if (dragPanel != null) {
            if (Mouse.isButtonDown(0)) {
                dragPanel.x = mouseX - dragOffsetX;
                dragPanel.y = mouseY - dragOffsetY - scroll;
            } else {
                dragPanel = null;
            }
        }
        if (dragSlider != null) {
            if (Mouse.isButtonDown(0)) {
                applySlider(mouseX);
            } else {
                dragSlider = null;
            }
        }
    }

    private void applySlider(int mouseX) {
        dragSlider.setRatio((mouseX - dragBarX) / (double) Math.max(1, dragBarW));
    }

    private void fill(Row row, int color) {
        drawRect(row.x, row.y, row.x + row.w, row.y + row.h, color);
    }

    private void drawTooltip(String text, int mouseX, int mouseY) {
        FontRenderer fr = fontRendererObj;
        int w = fr.getStringWidth(text) + 8;
        int x = Math.min(mouseX + 8, width - w - 2);
        int y = Math.min(mouseY + 8, height - fr.FONT_HEIGHT - 8);
        drawRect(x, y, x + w, y + fr.FONT_HEIGHT + 6, 0xF00A0A0B);
        drawRect(x, y, x + 2, y + fr.FONT_HEIGHT + 6, Theme.accent());
        fr.drawString(text, x + 5, y + 3, Theme.TEXT);
    }

    private void renderRow(Row row, int mouseX, int mouseY) {
        FontRenderer fr = fontRendererObj;
        int rh = Theme.rowHeight();
        boolean hover = row.contains(mouseX, mouseY);
        int baseHeight = row.kind == Kind.HEADER ? row.h : rh;
        int textY = row.y + (baseHeight - fr.FONT_HEIGHT) / 2 + 1;
        int accent = Theme.accent();

        switch (row.kind) {
            case HEADER: {
                fill(row, Theme.header());
                drawRect(row.x, row.y + row.h - 1, row.x + row.w, row.y + row.h, accent);
                fr.drawString(row.text, row.x + 6, textY, Theme.TEXT);
                fr.drawString(row.panel.open ? "-" : "+", row.x + row.w - 9, textY, Theme.MUTED);
                break;
            }
            case MODULE: {
                Module module = row.module;
                boolean lit = !module.isToggleable() || module.isEnabled();
                fill(row, hover ? Theme.rowHover() : Theme.row());
                if (module.isToggleable() && module.isEnabled()) {
                    drawRect(row.x, row.y, row.x + 2, row.y + row.h, accent);
                }
                fr.drawString(module.getName(), row.x + 6, textY, lit ? Theme.TEXT : Theme.MUTED);
                fr.drawString(module.isGuiExpanded() ? "-" : "+", row.x + row.w - 9, textY, Theme.MUTED);
                if (hover) {
                    hoveredModule = module;
                }
                break;
            }
            case BOOLEAN: {
                BooleanSetting setting = (BooleanSetting) row.setting;
                fill(row, hover ? Theme.rowHover() : Theme.sub());
                fr.drawString(setting.getName(), row.x + 10, textY, Theme.TEXT);
                int boxX = row.x + row.w - 15;
                int boxY = row.y + (rh - 8) / 2;
                drawRect(boxX, boxY, boxX + 8, boxY + 8, setting.isEnabled() ? accent : Theme.OFF);
                break;
            }
            case NUMBER: {
                NumberSetting setting = (NumberSetting) row.setting;
                fill(row, hover ? Theme.rowHover() : Theme.sub());
                fr.drawString(setting.getName(), row.x + 10, textY, Theme.TEXT);
                String value = String.format(Locale.ROOT, setting.getStep() >= 1.0 ? "%.0f" : "%.2f", setting.getValue());
                fr.drawString(value, row.x + row.w - 6 - fr.getStringWidth(value), textY, accent);
                int barX = row.x + 8;
                int barW = row.w - 16;
                int barY = row.y + row.h - 5;
                drawRect(barX, barY, barX + barW, barY + 3, Theme.OFF);
                drawRect(barX, barY, barX + (int) (barW * setting.getRatio()), barY + 3, accent);
                break;
            }
            case MODE: {
                ModeSetting setting = (ModeSetting) row.setting;
                fill(row, hover ? Theme.rowHover() : Theme.sub());
                fr.drawString(setting.getName(), row.x + 10, textY, Theme.TEXT);
                fr.drawString(setting.getValue(), row.x + row.w - 6 - fr.getStringWidth(setting.getValue()), textY, accent);
                break;
            }
            case KEY: {
                KeySetting setting = (KeySetting) row.setting;
                fill(row, hover ? Theme.rowHover() : Theme.sub());
                fr.drawString(setting.getName(), row.x + 10, textY, Theme.TEXT);
                String value = listening == setting ? "..." : "[" + setting.getKeyName() + "]";
                fr.drawString(value, row.x + row.w - 6 - fr.getStringWidth(value), textY, listening == setting ? accent : Theme.MUTED);
                break;
            }
            case CONFIG_NEW: {
                fill(row, hover ? Theme.rowHover() : Theme.row());
                String label = naming ? nameBuffer + "_" : "+ Save new config";
                fr.drawString(label, row.x + 6, textY, naming ? accent : Theme.TEXT);
                break;
            }
            case CONFIG: {
                fill(row, hover ? Theme.rowHover() : Theme.row());
                fr.drawString(row.text, row.x + 6, textY, Theme.TEXT);
                int saveX = row.x + row.w - 26;
                int deleteX = row.x + row.w - 12;
                boolean overDelete = hover && mouseX >= deleteX;
                boolean overSave = hover && mouseX >= saveX && mouseX < deleteX;
                fr.drawString("S", saveX + 3, textY, overSave ? accent : Theme.MUTED);
                fr.drawString("X", deleteX + 3, textY, overDelete ? Theme.DANGER : Theme.MUTED);
                break;
            }
            default:
                break;
        }
    }

    // ---------------------------------------------------------------- ввід

    private Row findRow(int mouseX, int mouseY) {
        for (Row row : rows) {
            if (row.contains(mouseX, mouseY)) {
                return row;
            }
        }
        return null;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (listening != null) {
            listening = null;
            return;
        }
        naming = false;
        Row row = findRow(mouseX, mouseY);
        if (row == null) {
            return;
        }
        Fogoltor fogoltor = Fogoltor.getInstance();
        switch (row.kind) {
            case HEADER:
                if (button == 0) {
                    dragPanel = row.panel;
                    dragOffsetX = mouseX - row.x;
                    dragOffsetY = mouseY - row.y;
                } else if (button == 1) {
                    row.panel.open = !row.panel.open;
                }
                break;
            case MODULE:
                if (button == 0) {
                    row.module.toggle();
                } else if (button == 1) {
                    row.module.toggleGuiExpanded();
                }
                break;
            case BOOLEAN:
                if (button == 0) {
                    ((BooleanSetting) row.setting).toggle();
                }
                break;
            case NUMBER:
                if (button == 0) {
                    dragSlider = (NumberSetting) row.setting;
                    dragBarX = row.x + 8;
                    dragBarW = row.w - 16;
                    applySlider(mouseX);
                }
                break;
            case MODE:
                if (button == 0) {
                    ((ModeSetting) row.setting).next();
                } else if (button == 1) {
                    ((ModeSetting) row.setting).previous();
                }
                break;
            case KEY:
                if (button == 0) {
                    listening = (KeySetting) row.setting;
                }
                break;
            case CONFIG_NEW:
                if (button == 0) {
                    naming = true;
                    nameBuffer.setLength(0);
                }
                break;
            case CONFIG:
                if (button == 0) {
                    ConfigManager configs = fogoltor.getConfigs();
                    if (mouseX >= row.x + row.w - 12) {
                        configs.delete(row.text);
                    } else if (mouseX >= row.x + row.w - 26) {
                        configs.save(row.text, fogoltor.getModules());
                    } else {
                        configs.load(row.text, fogoltor.getModules());
                    }
                    refreshConfigs();
                }
                break;
            default:
                break;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (listening != null) {
            if (keyCode != Keyboard.KEY_ESCAPE) {
                boolean clear = keyCode == Keyboard.KEY_DELETE || keyCode == Keyboard.KEY_BACK;
                listening.setValue(clear ? Keyboard.KEY_NONE : keyCode);
            }
            listening = null;
            return;
        }
        if (naming) {
            handleNaming(typedChar, keyCode);
            return;
        }
        InterfaceModule ui = Fogoltor.getInstance().getModules().get(InterfaceModule.class);
        if (ui.getKey() != Keyboard.KEY_NONE && keyCode == ui.getKey() && !Keyboard.isRepeatEvent()) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    private void handleNaming(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            naming = false;
        } else if (keyCode == Keyboard.KEY_RETURN) {
            if (nameBuffer.length() > 0) {
                Fogoltor fogoltor = Fogoltor.getInstance();
                fogoltor.getConfigs().save(nameBuffer.toString(), fogoltor.getModules());
                refreshConfigs();
            }
            naming = false;
        } else if (keyCode == Keyboard.KEY_BACK) {
            if (nameBuffer.length() > 0) {
                nameBuffer.setLength(nameBuffer.length() - 1);
            }
        } else if (nameBuffer.length() < 16 && typedChar < 128
                && (Character.isLetterOrDigit(typedChar) || typedChar == '_' || typedChar == '-')) {
            nameBuffer.append(typedChar);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll = Math.min(0, scroll + (wheel > 0 ? 16 : -16));
        }
    }
}
