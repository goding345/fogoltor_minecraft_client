package com.fogoltor.event;

import com.fogoltor.module.Module;
import com.fogoltor.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Події Forge-шини: оверлей, чат, FOV, миша, атаки (для лічильників). */
public final class ForgeEvents {
    private final ModuleManager modules;
    private final Minecraft mc = Minecraft.getMinecraft();

    public ForgeEvents(ModuleManager modules) {
        this.modules = modules;
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre event) {
        for (Module module : modules.getAll()) {
            if (module.isEnabled()) {
                module.onOverlayPre(event);
            }
        }
    }

    @SubscribeEvent
    public void onOverlayPost(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        for (Module module : modules.getAll()) {
            if (module.isEnabled()) {
                module.onRender2D(event.resolution);
            }
        }
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        for (Module module : modules.getAll()) {
            if (module.isEnabled()) {
                module.onChat(event);
            }
        }
    }

    @SubscribeEvent
    public void onFov(FOVUpdateEvent event) {
        for (Module module : modules.getAll()) {
            if (module.isEnabled()) {
                module.onFov(event);
            }
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        for (Module module : modules.getAll()) {
            if (module.isEnabled()) {
                module.onMouse(event);
            }
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (event.entityPlayer != mc.thePlayer) {
            return;
        }
        for (Module module : modules.getAll()) {
            if (module.isEnabled()) {
                module.onAttack(event);
            }
        }
    }
}
