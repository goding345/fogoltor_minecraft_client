package com.fogoltor;

import com.fogoltor.core.Fogoltor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Fogoltor.MODID, name = Fogoltor.NAME, version = Fogoltor.VERSION,
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class FogoltorMod {
    public static final Logger LOGGER = LogManager.getLogger(Fogoltor.NAME);

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Fogoltor.getInstance().init();
    }
}
