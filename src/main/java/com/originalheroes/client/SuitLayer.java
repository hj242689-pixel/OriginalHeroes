package com.originalheroes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.originalheroes.Abilities;
import com.originalheroes.Hero;
import com.originalheroes.HeroMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Suit over the player skin plus one 3D gear piece per hero. */
public class SuitLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final HumanoidModel<AbstractClientPlayer> SUIT = new HumanoidModel<>(
            LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.52F), 0), 64, 64).bakeRoot());

    private final ModelPart thrusters = part(CubeListBuilder.create().texOffs(0, 0)
            .addBox(-3.5F, 1, 2.3F, 2, 7, 2).addBox(1.5F, 1, 2.3F, 2, 7, 2).addBox(-1.5F, 3, 2.3F, 3, 2, 1));
    private final ModelPart lantern = part(CubeListBuilder.create().texOffs(0, 0)
            .addBox(-2, 3, 2.3F, 4, 5, 3).addBox(-1, 1, 3, 2, 2, 1));
    private final ModelPart spool = part(CubeListBuilder.create().texOffs(0, 0)
            .addBox(-3, -3, -1, 6, 6, 2).addBox(-1, -1, 1, 2, 2, 1));
    private static final ModelPart CLAWS = part(CubeListBuilder.create().texOffs(0, 0)
            .addBox(-1.8F, 0, -1.8F, 0.6F, 6, 0.6F).addBox(-1.8F, 0, -0.3F, 0.6F, 7, 0.6F)
            .addBox(-1.8F, 0, 1.2F, 0.6F, 6, 0.6F));

    public SuitLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static ModelPart part(CubeListBuilder cubes) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("gear", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32).bakeRoot().getChild("gear");
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(HeroMod.ID, "textures/entity/" + name + ".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        Hero h = ClientData.hero(player);
        if (h == Hero.NONE || player.isInvisible()) return;

        getParentModel().copyPropertiesTo(SUIT);
        SUIT.hat.visible = false;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture(h.id)));
        SUIT.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);

        VertexConsumer gear = buffer.getBuffer(RenderType.entityCutoutNoCull(texture("gear_" + h.id)));
        ClientData.State s = ClientData.get(player);
        if (h == Hero.VAJRA) {
            // Claws slide out when attacking or using an ability.
            boolean fighting = player.swinging || (s.anim != 0 && player.tickCount - s.animStart < 30);
            float length = fighting ? 1.0F : 0.35F;
            drawClaws(pose, gear, light, getParentModel().rightArm, -1.0F, length);
            drawClaws(pose, gear, light, getParentModel().leftArm, 1.0F, length);
            return;
        }
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        if (h == Hero.SURYA) {
            thrusters.render(pose, gear, s.flying ? 0xF000F0 : light, OverlayTexture.NO_OVERLAY);
        } else if (h == Hero.PRAHARI) {
            lantern.render(pose, gear, 0xF000F0, OverlayTexture.NO_OVERLAY);
        } else {
            spool.x = 0;
            spool.y = 5;
            spool.z = 3.3F;
            boolean pulling = s.anim == Abilities.ANIM_PULL && player.tickCount - s.animStart < 20;
            spool.zRot = pulling ? age * 1.2F : Mth.sin(age * 0.05F) * 0.2F;
            spool.render(pose, gear, light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    /** Draws suit sleeve and claws over a first person arm. */
    public static void firstPersonArm(PoseStack pose, MultiBufferSource buffer, int light, Hero h,
                                      ModelPart skinArm, boolean right, float clawLength) {
        ModelPart sleeve = right ? SUIT.rightArm : SUIT.leftArm;
        sleeve.copyFrom(skinArm);
        sleeve.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(texture(h.id))), light, OverlayTexture.NO_OVERLAY);
        if (h == Hero.VAJRA) {
            drawClaws(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(texture("gear_vajra"))), light,
                    skinArm, right ? -1.0F : 1.0F, clawLength);
        }
    }

    private static void drawClaws(PoseStack pose, VertexConsumer vc, int light, ModelPart arm, float side, float length) {
        pose.pushPose();
        arm.translateAndRotate(pose);
        pose.translate(side < 0 ? -0.05F : 0.2F, 0.66F, 0);
        pose.scale(1, length, 1);
        CLAWS.render(pose, vc, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
