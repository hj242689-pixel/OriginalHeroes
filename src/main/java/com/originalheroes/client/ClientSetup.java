package com.originalheroes.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.originalheroes.HeroMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = HeroMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final KeyMapping[] ABILITY = {
            key("ability1", GLFW.GLFW_KEY_R), key("ability2", GLFW.GLFW_KEY_V), key("ability3", GLFW.GLFW_KEY_G),
            key("ability4", GLFW.GLFW_KEY_Z), key("ability5", GLFW.GLFW_KEY_B)};
    public static final KeyMapping QUEST = key("quest", GLFW.GLFW_KEY_H);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.originalheroes." + name, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, code, "key.categories.originalheroes");
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        for (KeyMapping k : ABILITY) e.register(k);
        e.register(QUEST);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            PlayerRenderer renderer = e.getSkin(skin);
            if (renderer != null) renderer.addLayer(new SuitLayer(renderer));
        }
    }
}
