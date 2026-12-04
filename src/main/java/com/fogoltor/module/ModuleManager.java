// language: Java 8, file: src/main/java/com/fogoltor/module/ModuleManager.java
// target: Minecraft Forge 1.8.9
package com.fogoltor.module;

import com.fogoltor.modules.combat.ComboCounterModule;
import com.fogoltor.modules.combat.CpsCounterModule;
import com.fogoltor.modules.combat.KillAura;
import com.fogoltor.modules.misc.ChatTimestampsModule;
import com.fogoltor.modules.misc.ServerInfoModule;
import com.fogoltor.modules.movement.AutoBridge;
import com.fogoltor.modules.movement.FallDistanceModule;
import com.fogoltor.modules.movement.SpeedDisplayModule;
import com.fogoltor.modules.player.ArmorStatusModule;
import com.fogoltor.modules.player.CoordinatesModule;
import com.fogoltor.modules.render.CrosshairModule;
import com.fogoltor.modules.render.InterfaceModule;
import com.fogoltor.modules.visuals.HudModule;
import com.fogoltor.modules.visuals.KeystrokesModule;
import com.fogoltor.modules.visuals.ZoomModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<Module>();
    private final Map<Class<? extends Module>, Module> byClass = new HashMap<Class<? extends Module>, Module>();
    private final Map<Category, List<Module>> byCategory = new EnumMap<Category, List<Module>>(Category.class);

    public ModuleManager() {
        for (Category category : Category.values()) {
            byCategory.put(category, new ArrayList<Module>());
        }
    }

    /** Єдине місце, де реєструються модулі. Новий модуль = один рядок тут. */
    public void registerDefaults() {
        // Combat
        register(new ComboCounterModule());
        register(new CpsCounterModule());
        register(new KillAura());
        // Movement
        register(new SpeedDisplayModule());
        register(new FallDistanceModule());
        register(new AutoBridge());
        // Player
        register(new CoordinatesModule());
        register(new ArmorStatusModule());
        // Visuals
        register(new HudModule());
        register(new ZoomModule());
        register(new KeystrokesModule());
        // Render
        register(new InterfaceModule());
        register(new CrosshairModule());
        // Misc
        register(new ChatTimestampsModule());
        register(new ServerInfoModule());
    }

    public void register(Module module) {
        modules.add(module);
        byClass.put(module.getClass(), module);
        byCategory.get(module.getCategory()).add(module);
    }

    public List<Module> getAll() {
        return Collections.unmodifiableList(modules);
    }

    public List<Module> getByCategory(Category category) {
        return Collections.unmodifiableList(byCategory.get(category));
    }

    public <T extends Module> T get(Class<T> type) {
        return type.cast(byClass.get(type));
    }

    public Module getByName(String name) {
        for (Module module : modules) {
            if (module.getName().equalsIgnoreCase(name)) {
                return module;
            }
        }
        return null;
    }
}
