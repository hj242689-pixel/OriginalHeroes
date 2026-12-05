package com.originalheroes.mixin;

import com.originalheroes.Abilities;
import com.originalheroes.Hero;
import com.originalheroes.client.ClientData;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Arm and leg animations for flying, gliding, climbing and abilities. */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void originalheroes$pose(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                     float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player) || ClientData.preview != null || ClientData.firstPerson) return;
        ClientData.State s = ClientData.get(entity);
        if (s.hero == Hero.NONE) return;
        boolean air = !entity.onGround() && !entity.isInWater();

        if (s.flying) {                                   // one arm forward, legs straight
            originalheroes$set(rightArm, -3.0F, 0, 0);
            originalheroes$set(leftArm, 0.2F, 0, -0.15F);
            originalheroes$set(rightLeg, 0.1F + Mth.sin(age * 0.2F) * 0.05F, 0, 0);
            originalheroes$set(leftLeg, 0.1F - Mth.sin(age * 0.2F) * 0.05F, 0, 0);
        } else if (s.hero == Hero.PRAHARI && air && entity.isShiftKeyDown()) {   // glide
            originalheroes$set(rightArm, 0, 0, 1.5F);
            originalheroes$set(leftArm, 0, 0, -1.5F);
        } else if (s.hero == Hero.BEL && entity.horizontalCollision && air) {    // climb
            float swing = Mth.sin(age * 0.6F) * 0.6F;
            originalheroes$set(rightArm, -2.4F + swing, 0, 0);
            originalheroes$set(leftArm, -2.4F - swing, 0, 0);
            originalheroes$set(rightLeg, -0.5F - swing, 0, 0);
            originalheroes$set(leftLeg, -0.5F + swing, 0, 0);
        }

        // Vajra attacks with both hands.
        if (s.hero == Hero.VAJRA && entity.swinging && entity.getMainHandItem().isEmpty()) {
            float swing = Mth.sin(entity.getAttackAnim(age - entity.tickCount) * Mth.PI);
            originalheroes$set(rightArm, -1.7F * swing, -0.6F * swing, 0);
            originalheroes$set(leftArm, -1.7F * swing, 0.6F * swing, 0);
        }

        float time = age - s.animStart;
        float length = ClientData.length(s.anim);
        if (s.anim == 0 || time < 0 || time > length) return;
        float wave = Mth.sin(time / length * Mth.PI);
        if (s.anim == Abilities.ANIM_STRIKE) {
            originalheroes$set(rightArm, -1.6F * wave, -0.5F * wave, 0);
            if (s.hero == Hero.VAJRA) originalheroes$set(leftArm, -1.6F * wave, 0.5F * wave, 0);
            else originalheroes$set(leftArm, 0.8F * wave, 0, 0);
        } else if (s.anim == Abilities.ANIM_THROW) {
            originalheroes$set(rightArm, -3.0F + time / length * 2.2F, 0, 0);
        } else if (s.anim == Abilities.ANIM_BURST) {
            originalheroes$set(rightArm, -0.5F * wave, 0, 2.2F * wave);
            originalheroes$set(leftArm, -0.5F * wave, 0, -2.2F * wave);
        } else if (s.anim == Abilities.ANIM_PULL) {
            originalheroes$set(rightArm, -2.5F * wave, 0, 0);
            originalheroes$set(leftArm, -2.0F * wave, 0, 0);
        } else if (s.anim == Abilities.ANIM_SPIN) {
            originalheroes$set(rightArm, 0, 0, 1.57F);
            originalheroes$set(leftArm, 0, 0, -1.57F);
        } else if (s.anim == Abilities.ANIM_IMPALE) {
            float t = time / length;
            float x = t < 0.3F ? 0.8F * t / 0.3F : t < 0.45F ? 0.8F - (t - 0.3F) / 0.15F * 2.4F : -1.6F;
            originalheroes$set(rightArm, x, -0.15F, 0);
            originalheroes$set(leftArm, x, 0.15F, 0);
            originalheroes$set(rightLeg, -0.6F * wave, 0, 0);
            originalheroes$set(leftLeg, 0.6F * wave, 0, 0);
        } else if (s.anim == Abilities.ANIM_LEAP) {
            float t = time / length;
            float x = t < 0.6F ? -2.9F : -2.9F + (t - 0.6F) / 0.4F * 2.4F;
            originalheroes$set(rightArm, x, 0, 0);
            originalheroes$set(leftArm, x, 0, 0);
        } else if (s.anim == Abilities.ANIM_TRANSFORM) {
            originalheroes$set(rightArm, 0, 0, 2.8F * wave);
            originalheroes$set(leftArm, 0, 0, -2.8F * wave);
        }
    }

    private void originalheroes$set(ModelPart part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }
}
