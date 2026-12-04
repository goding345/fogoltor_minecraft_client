package com.fogoltor.modules.misc;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;

/** Адреса сервера та ваш пінг в інформаційному блоці HUD. */
public final class ServerInfoModule extends Module {
    private final BooleanSetting showIp = add(new BooleanSetting("Show IP", true));

    public ServerInfoModule() {
        super("Server Info", "Shows server address and ping", Category.MISC);
    }

    @Override
    public String getHudText() {
        if (mc.thePlayer == null) {
            return null;
        }
        if (mc.isSingleplayer()) {
            return "Singleplayer";
        }
        StringBuilder text = new StringBuilder();
        ServerData server = mc.getCurrentServerData();
        if (showIp.isEnabled() && server != null) {
            text.append(server.serverIP).append(" | ");
        }
        NetHandlerPlayClient handler = mc.getNetHandler();
        NetworkPlayerInfo info = handler == null ? null : handler.getPlayerInfo(mc.thePlayer.getUniqueID());
        text.append("Ping: ").append(info == null ? "?" : String.valueOf(info.getResponseTime())).append(" ms");
        return text.toString();
    }
}
