package com.fogoltor.core;

import com.fogoltor.FogoltorMod;
import com.fogoltor.config.ConfigManager;
import com.fogoltor.event.FmlEvents;
import com.fogoltor.event.ForgeEvents;
import com.fogoltor.gui.ClickGuiScreen;
import com.fogoltor.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;

/** Центральна точка клієнта: менеджер модулів, конфігів та GUI. */
public final class Fogoltor {
    public static final String MODID = "fogoltor";
    public static final String NAME = "fogoltor";
    public static final String VERSION = "1.0.0";
    public static final String DEFAULT_CONFIG = "default";

    private static final Fogoltor INSTANCE = new Fogoltor();

    private final ModuleManager modules = new ModuleManager();
    private ConfigManager configs;
    private ClickGuiScreen clickGui;
    private boolean initialized;

    private Fogoltor() {
    }

    public static Fogoltor getInstance() {
        return INSTANCE;
    }

    public void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        modules.registerDefaults();
        configs = new ConfigManager(Minecraft.getMinecraft().mcDataDir);
        configs.load(DEFAULT_CONFIG, modules);
        clickGui = new ClickGuiScreen();

        FMLCommonHandler.instance().bus().register(new FmlEvents(modules));
        MinecraftForge.EVENT_BUS.register(new ForgeEvents(modules));

        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                configs.save(DEFAULT_CONFIG, modules);
            }
        }, "fogoltor-config-save"));

        FogoltorMod.LOGGER.info("{} {} loaded: {} modules", NAME, VERSION, modules.getAll().size());
    }

    public ModuleManager getModules() {
        return modules;
    }

    public ConfigManager getConfigs() {
        return configs;
    }

    public ClickGuiScreen getClickGui() {
        return clickGui;
    }
}
