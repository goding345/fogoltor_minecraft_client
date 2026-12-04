package com.fogoltor.module;

import com.fogoltor.FogoltorMod;
import com.fogoltor.setting.KeySetting;
import com.fogoltor.setting.Setting;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Базовий клас модуля. Щоб додати новий модуль: успадкуйте цей клас,
 * додайте налаштування через add(...), перевизначте потрібні хуки
 * і зареєструйте модуль у ModuleManager.registerDefaults().
 */
public abstract class Module {
    protected static final Minecraft mc = Minecraft.getMinecraft();

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<Setting<?>>();
    private final KeySetting bind = new KeySetting("Bind", Keyboard.KEY_NONE);
    private boolean enabled;
    private boolean guiExpanded;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
        settings.add(bind);
    }

    protected final <T extends Setting<?>> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    /** Увімкнути модуль за замовчуванням без виклику onEnable. */
    protected final void enableByDefault() {
        enabled = true;
    }

    protected final void setDefaultKey(int key) {
        bind.setValue(key);
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public int getKey() {
        return bind.getKey();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean state) {
        if (!isToggleable() || enabled == state) {
            return;
        }
        enabled = state;
        if (state) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    /** false - модуль завжди активний (наприклад, Interface). */
    public boolean isToggleable() {
        return true;
    }

    /** Чи показувати модуль у списку активних модулів на HUD. */
    public boolean showInList() {
        return true;
    }

    public boolean isGuiExpanded() {
        return guiExpanded;
    }

    public void toggleGuiExpanded() {
        guiExpanded = !guiExpanded;
    }

    public JsonObject toJson() {
        JsonObject object = new JsonObject();
        object.addProperty("enabled", enabled);
        JsonObject values = new JsonObject();
        for (Setting<?> setting : settings) {
            values.add(setting.getName(), setting.toJson());
        }
        object.add("settings", values);
        return object;
    }

    public void fromJson(JsonObject object) {
        if (object.has("settings") && object.get("settings").isJsonObject()) {
            JsonObject values = object.getAsJsonObject("settings");
            for (Setting<?> setting : settings) {
                if (!values.has(setting.getName())) {
                    continue;
                }
                try {
                    setting.fromJson(values.get(setting.getName()));
                } catch (RuntimeException ex) {
                    FogoltorMod.LOGGER.warn("Invalid value for {}.{}", name, setting.getName());
                }
            }
        }
        if (object.has("enabled")) {
            try {
                setEnabled(object.get("enabled").getAsBoolean());
            } catch (RuntimeException ex) {
                FogoltorMod.LOGGER.warn("Invalid enabled flag for {}", name);
            }
        }
    }

    // ---- Хуки (типова поведінка - нічого не робити) ----

    /** Натискання клавіші модуля. */
    public void onKeyPress() {
        toggle();
    }

    protected void onEnable() {
        // за замовчуванням нічого не робить
    }

    protected void onDisable() {
        // за замовчуванням нічого не робить
    }

    public void onTick() {
        // за замовчуванням нічого не робить
    }

    public void onRender2D(ScaledResolution resolution) {
        // за замовчуванням нічого не робить
    }

    public void onOverlayPre(RenderGameOverlayEvent.Pre event) {
        // за замовчуванням нічого не робить
    }

    public void onChat(ClientChatReceivedEvent event) {
        // за замовчуванням нічого не робить
    }

    public void onAttack(AttackEntityEvent event) {
        // за замовчуванням нічого не робить
    }

    public void onMouse(MouseEvent event) {
        // за замовчуванням нічого не робить
    }

    public void onFov(FOVUpdateEvent event) {
        // за замовчуванням нічого не робить
    }

    /** Рядок для інформаційного блоку HUD; null - нічого не показувати. */
    public String getHudText() {
        return null;
    }
}
