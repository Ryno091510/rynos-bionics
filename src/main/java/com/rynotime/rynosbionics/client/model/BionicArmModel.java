package com.rynotime.rynosbionics.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.rynotime.rynosbionics.RynosBionics;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public class BionicArmModel extends Model {
    public static final ModelLayerLocation LAYER_LOCATION =
        new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "bionic_arm"), "main");
    public static final ModelLayerLocation SHIELD_LAYER_LOCATION =
        new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(RynosBionics.MODID, "bionic_arm"), "shield");

    public final ModelPart arm;
    public final ModelPart muzzle;
    public final ModelPart shield;

    public BionicArmModel(ModelPart armRoot, ModelPart shieldRoot) {
        super(RenderType::entityCutoutNoCull);
        this.arm = armRoot.getChild("arm");
        this.muzzle = this.arm.getChild("muzzle");
        this.shield = shieldRoot.getChild("shield");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition arm = partdefinition.addOrReplaceChild("arm",
            CubeListBuilder.create()
                // 1. Upper shoulder / bicep (Y: -2.0 to 2.0)
                .texOffs(0, 8).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F)

                // 2. Upper forearm cuff with cyan vents (Y: 2.005 to 5.0)
                .texOffs(0, 1).addBox(-2.0F, 2.005F, -2.0F, 4.0F, 2.995F, 4.0F)

                // 3. Recessed mid-forearm waist indent (Y: 5.005 to 8.0)
                .texOffs(0, 9).addBox(-1.5F, 5.005F, -1.5F, 3.0F, 2.995F, 3.0F),
            PartPose.offset(0.0F, 2.0F, 0.0F)
        );

        // Child part for the recoiling muzzle assembly (boxes 4, 5, and 6)
        arm.addOrReplaceChild("muzzle",
            CubeListBuilder.create()
                // 4. Muzzle inner core (Y: 8.005 to 10.0)
                .texOffs(0, 9).addBox(-1.75F, 8.005F, -1.75F, 3.5F, 1.995F, 3.5F)

                // 5. Four corner ribs (Y: 7.99 to 10.02)
                .texOffs(0, 13).addBox(-2.0F, 7.99F, -2.0F, 1.0F, 2.03F, 1.0F)
                .texOffs(0, 13).addBox( 1.0F, 7.99F, -2.0F, 1.0F, 2.03F, 1.0F)
                .texOffs(0, 13).addBox(-2.0F, 7.99F,  1.0F, 1.0F, 2.03F, 1.0F)
                .texOffs(0, 13).addBox( 1.0F, 7.99F,  1.0F, 1.0F, 2.03F, 1.0F)

                // 6. Solid bright-cyan emitter cap (Y: 9.8 to 10.1)
                .texOffs(1, 1).addBox(-1.0F, 9.8F, -1.0F, 2.0F, 0.3F, 2.0F),
            PartPose.ZERO // Keeps exact same coordinates relative to "arm"
        );

        return LayerDefinition.create(meshdefinition, 16, 16);
    }

    public static LayerDefinition createShieldLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        // Starts at Y = 2.0 (below the shoulder) and sits at Z = -4.5 (clear of your chest)
        partdefinition.addOrReplaceChild("shield",
            CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, 2.0F, -4.5F, 12.0F, 16.0F, 0.5F),
            PartPose.offset(0.0F, 2.0F, 0.0F)
        );

        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.arm.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
