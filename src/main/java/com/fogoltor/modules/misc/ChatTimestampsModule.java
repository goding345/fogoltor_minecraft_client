package com.fogoltor.modules.misc;

import com.fogoltor.module.Category;
import com.fogoltor.module.Module;
import com.fogoltor.setting.BooleanSetting;
import com.fogoltor.setting.ModeSetting;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Додає час перед повідомленнями чату. */
public final class ChatTimestampsModule extends Module {
    private final ModeSetting format = add(new ModeSetting("Format", "24h", "24h", "12h"));
    private final BooleanSetting seconds = add(new BooleanSetting("Seconds", false));

    public ChatTimestampsModule() {
        super("Chat Timestamps", "Adds the time before chat messages", Category.MISC);
    }

    @Override
    public void onChat(ClientChatReceivedEvent event) {
        if (event.type == 2) {
            return;
        }
        boolean twentyFour = format.is("24h");
        String pattern = (twentyFour ? "HH:mm" : "hh:mm") + (seconds.isEnabled() ? ":ss" : "") + (twentyFour ? "" : " a");
        ChatComponentText stamp = new ChatComponentText("[" + new SimpleDateFormat(pattern, Locale.ROOT).format(new Date()) + "] ");
        stamp.getChatStyle().setColor(EnumChatFormatting.GRAY);
        ChatComponentText root = new ChatComponentText("");
        root.appendSibling(stamp);
        root.appendSibling(event.message);
        event.message = root;
    }
}
