package com.rynotime.rynosbionics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.rynotime.rynosbionics.RynosBionics;
import com.rynotime.rynosbionics.client.ClientGameEvents;
import com.rynotime.rynosbionics.client.model.BionicArmModel;
import com.rynotime.rynosbionics.item.BionicArmItem;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

public class BionicArmLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "textures/entity/bionic_arm.png");
    public static final ResourceLocation GLOW_TEXTURE =
        ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "textures/entity/bionic_arm_glow.png");
    public static final ResourceLocation SHIELD_TEXTURE =
        ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "textures/entity/energy_shield.png");

    private final BionicArmModel armModel;

    public BionicArmLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet modelSet) {
        super(parent);
        this.armModel = new BionicArmModel(modelSet.bakeLayer(BionicArmModel.LAYER_LOCATION), modelSet.bakeLayer(BionicArmModel.SHIELD_LAYER_LOCATION));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean inMain = player.getMainHandItem().is(RynosBionics.BIONIC_ARM.get());
        boolean inOff = player.getOffhandItem().is(RynosBionics.BIONIC_ARM.get());
        if (!inMain && !inOff) return;

        HumanoidArm mainArm = player.getMainArm();
        boolean renderLeft = (inMain && mainArm == HumanoidArm.LEFT) || (inOff && mainArm == HumanoidArm.RIGHT);
        boolean renderRight = (inMain && mainArm == HumanoidArm.RIGHT) || (inOff && mainArm == HumanoidArm.LEFT);

        float outwardOffset = (player.getSkin().model() == PlayerSkin.Model.SLIM) ? 1.0F : 1.0F;

        // Calculate synced recoil for whichever player is currently being rendered
        float recoil = ClientGameEvents.getRecoilOffset(player.getId(), partialTick);
        this.armModel.muzzle.setPos(0.0F, -recoil, 0.0F);

        // Pass 1: Normal lit armor
        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        if (renderLeft) {
            this.armModel.arm.copyFrom(this.getParentModel().leftArm);
            this.armModel.arm.x += outwardOffset;
            this.armModel.arm.render(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY);
        }
        if (renderRight) {
            this.armModel.arm.copyFrom(this.getParentModel().rightArm);
            this.armModel.arm.x -= outwardOffset;
            this.armModel.arm.render(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY);
        }

        // Pass 2: Mode-tinted full-bright emissive vents & emitter tip
        VertexConsumer glowConsumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(GLOW_TEXTURE));
        if (renderLeft) {
            ItemStack leftStack = (mainArm == HumanoidArm.LEFT) ? player.getMainHandItem() : player.getOffhandItem();
            int leftColor = BionicArmItem.getMode(leftStack).getGlowColor();

            this.armModel.arm.copyFrom(this.getParentModel().leftArm);
            this.armModel.arm.x += outwardOffset;
            this.armModel.arm.render(poseStack, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, leftColor);
        }
        if (renderRight) {
            ItemStack rightStack = (mainArm == HumanoidArm.RIGHT) ? player.getMainHandItem() : player.getOffhandItem();
            int rightColor = BionicArmItem.getMode(rightStack).getGlowColor();

            this.armModel.arm.copyFrom(this.getParentModel().rightArm);
            this.armModel.arm.x -= outwardOffset;
            this.armModel.arm.render(poseStack, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, rightColor);
        }

        // Pass 3: Translucent gold energy shield when actively blocking
        boolean isBlocking = player.isBlocking();
        this.armModel.shield.visible = isBlocking;
        if (isBlocking) {
            InteractionHand usedHand = player.getUsedItemHand();
            boolean blockingLeft = renderLeft && ((usedHand == InteractionHand.MAIN_HAND && mainArm == HumanoidArm.LEFT)
                || (usedHand == InteractionHand.OFF_HAND && mainArm == HumanoidArm.RIGHT));
            boolean blockingRight = renderRight && ((usedHand == InteractionHand.MAIN_HAND && mainArm == HumanoidArm.RIGHT)
                || (usedHand == InteractionHand.OFF_HAND && mainArm == HumanoidArm.LEFT));

            VertexConsumer shieldConsumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(SHIELD_TEXTURE));
            if (blockingLeft) {
                this.armModel.shield.copyFrom(this.getParentModel().leftArm);
                this.armModel.shield.x += outwardOffset;
                this.armModel.shield.render(poseStack, shieldConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0x75FFB300);
            }
            if (blockingRight) {
                this.armModel.shield.copyFrom(this.getParentModel().rightArm);
                this.armModel.shield.x -= outwardOffset;
                this.armModel.shield.render(poseStack, shieldConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0x75FFB300);
            }
        }
    }
}
