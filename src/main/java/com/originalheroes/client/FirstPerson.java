package com.originalheroes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.originalheroes.Abilities;
import com.originalheroes.Hero;
import com.originalheroes.HeroMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** First person arms: suit, claws and all ability animations. */
@Mod.EventBusSubscriber(modid = HeroMod.ID, value = Dist.CLIENT)
public class FirstPerson {

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.isInvisible()) return;
        ClientData.State s = ClientData.get(p);
        if (s.hero == Hero.NONE) return;

        float t = ClientData.progress(p, e.getPartialTick());
        boolean air = !p.onGround() && !p.isInWater();
        boolean flying = p.getAbilities().flying && s.hero == Hero.SURYA;
        boolean gliding = s.hero == Hero.PRAHARI && air && p.isShiftKeyDown();
        boolean climbing = s.hero == Hero.BEL && air && p.horizontalCollision;
        boolean claws = s.hero == Hero.VAJRA && p.getMainHandItem().isEmpty();
        if (t < 0 && !flying && !gliding && !climbing && !claws) return;

        e.setCanceled(true);
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        Object found = mc.getEntityRenderDispatcher().getRenderer(p);
        if (!(found instanceof PlayerRenderer renderer)) return;

        float swing = claws ? e.getSwingProgress() : 0;
        float equip = t < 0 && claws ? e.getEquipProgress() : 0;
        float length = t >= 0 || swing > 0 ? 1.0F : 0.5F;
        float age = p.tickCount + e.getPartialTick();

        for (boolean right : new boolean[]{true, false}) {
            float f = right ? 1 : -1;
            PoseStack pose = e.getPoseStack();
            pose.pushPose();
            if (t >= 0) {
                animate(pose, s.anim, s.hero, f, t);
            } else if (flying && right) {
                pose.translate(-0.25, 0.3, -0.35);
            } else if (gliding) {
                pose.translate(f * 0.25, 0.15, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(-f * 25));
            } else if (climbing) {
                pose.translate(0, 0.25 + f * Mth.sin(age * 0.6F) * 0.2F, 0);
            }
            arm(pose, f, equip, swing);
            ClientData.firstPerson = true;
            try {
                if (right) renderer.renderRightHand(pose, e.getMultiBufferSource(), e.getPackedLight(), p);
                else renderer.renderLeftHand(pose, e.getMultiBufferSource(), e.getPackedLight(), p);
            } finally {
                ClientData.firstPerson = false;
            }
            var model = renderer.getModel();
            SuitLayer.firstPersonArm(pose, e.getMultiBufferSource(), e.getPackedLight(), s.hero,
                    right ? model.rightArm : model.leftArm, right, length);
            pose.popPose();
        }
    }

    private static void animate(PoseStack pose, int anim, Hero hero, float f, float t) {
        float wave = Mth.sin(t * Mth.PI);
        if (anim == Abilities.ANIM_STRIKE) {
            if (hero != Hero.VAJRA && f < 0) return;
            pose.translate(-f * 0.45F * wave, -0.1F * wave, -0.35F * wave);
            pose.mulPose(Axis.ZP.rotationDegrees(f * 35 * wave));
        } else if (anim == Abilities.ANIM_THROW) {
            if (f > 0) pose.translate(-0.2F * wave, 0.5F * (1 - t) * wave, -0.7F * t * wave);
        } else if (anim == Abilities.ANIM_BURST) {
            pose.translate(f * 0.2F * wave, 0.45F * wave, -0.1F * wave);
        } else if (anim == Abilities.ANIM_PULL) {
            pose.translate(-f * 0.15F * wave, 0.25F * wave, -0.6F * wave);
        } else if (anim == Abilities.ANIM_TRANSFORM) {
            pose.translate(0, 0.5F * wave, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-f * 30 * wave));
        } else if (anim == Abilities.ANIM_SPIN) {
            pose.translate(Mth.sin(t * Mth.TWO_PI * 2) * 0.5F, 0.25F * wave, -0.2F * wave);
        } else if (anim == Abilities.ANIM_IMPALE) {
            // pull back, thrust forward, hold, return
            float z = t < 0.3F ? t / 0.3F * 0.3F
                    : t < 0.45F ? 0.3F - (t - 0.3F) / 0.15F * 1.1F
                    : t < 0.75F ? -0.8F : -0.8F * (1 - t) / 0.25F;
            pose.translate(-f * 0.25F * wave, 0.2F * wave, z);
        } else if (anim == Abilities.ANIM_LEAP) {
            float y = t < 0.6F ? Mth.sin(t / 0.6F * Mth.HALF_PI) * 0.6F : 0.6F - (t - 0.6F) / 0.4F * 0.9F;
            pose.translate(-f * 0.15F * wave, y, -0.2F * wave);
        }
    }

    /** Same placement the game uses for an empty first person hand. */
    private static void arm(PoseStack pose, float f, float equip, float swing) {
        float root = Mth.sqrt(swing);
        pose.translate(f * (-0.3F * Mth.sin(root * Mth.PI) + 0.64F),
                0.4F * Mth.sin(root * Mth.TWO_PI) - 0.6F - equip * 0.6F,
                -0.4F * Mth.sin(swing * Mth.PI) - 0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(f * 45));
        pose.mulPose(Axis.YP.rotationDegrees(f * Mth.sin(root * Mth.PI) * 70));
        pose.mulPose(Axis.ZP.rotationDegrees(f * Mth.sin(swing * swing * Mth.PI) * -20));
        pose.translate(-f, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(f * 120));
        pose.mulPose(Axis.XP.rotationDegrees(200));
        pose.mulPose(Axis.YP.rotationDegrees(f * -135));
        pose.translate(f * 5.6F, 0, 0);
    }
}
