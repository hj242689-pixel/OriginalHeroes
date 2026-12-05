package com.originalheroes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.originalheroes.Hero;
import com.originalheroes.HeroData;
import com.originalheroes.HeroMod;
import com.originalheroes.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HeroMod.ID, value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;

        for (int i = 0; i < ClientSetup.ABILITY.length; i++) {
            while (ClientSetup.ABILITY[i].consumeClick()) Network.send(1, i + 1);
        }
        while (ClientSetup.QUEST.consumeClick()) Network.send(2, 0);

        // Movement is controlled by the client, so climbing and gliding live here.
        Hero h = ClientData.get(p).hero;
        Vec3 v = p.getDeltaMovement();
        if (h == Hero.BEL && p.horizontalCollision && !p.getAbilities().flying) {
            p.setDeltaMovement(v.x, p.isShiftKeyDown() ? 0 : 0.2, v.z);
        } else if (h == Hero.PRAHARI && p.isShiftKeyDown() && !p.onGround() && !p.isInWater()
                && !p.getAbilities().flying && v.y < -0.08) {
            Vec3 look = p.getLookAngle();
            p.setDeltaMovement(v.x * 0.9 + look.x * 0.06, -0.08, v.z * 0.9 + look.z * 0.06);
        }
    }

    // Lean the whole body forward while Surya is flying.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderPre(RenderPlayerEvent.Pre e) {
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        var player = e.getEntity();
        if (ClientData.preview == null && ClientData.get(player).flying) {
            double speed = player.position().subtract(player.xo, player.yo, player.zo).horizontalDistance();
            float lean = (float) Mth.clamp(speed * 180, 10, 80);
            float yaw = Mth.rotLerp(e.getPartialTick(), player.yBodyRotO, player.yBodyRot);
            pose.translate(0, 0.9, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(lean));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(0, -0.9, 0);
        }
        float t = ClientData.progress(player, e.getPartialTick());
        if (ClientData.preview == null && t >= 0 && ClientData.get(player).anim == com.originalheroes.Abilities.ANIM_SPIN) {
            pose.mulPose(Axis.YP.rotationDegrees(t * 720));
        }
    }

    @SubscribeEvent
    public static void renderPost(RenderPlayerEvent.Post e) {
        e.getPoseStack().popPose();
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        ClientData.State s = ClientData.get(mc.player);
        if (s.hero == Hero.NONE) return;
        var g = e.getGuiGraphics();
        g.drawString(mc.font, Component.translatable("hud.originalheroes.title",
                Component.translatable("hero.originalheroes." + s.hero.id), s.level), 6, 6, 0xFFD54F);
        if (s.level < 3) {
            int goal = HeroData.goal(s.level);
            g.drawString(mc.font, Component.translatable("hud.originalheroes.quest",
                    Math.min(s.kills, goal), goal, Math.min(s.uses, goal), goal), 6, 18, 0xFFFFFF);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientData.clear();
    }
}
