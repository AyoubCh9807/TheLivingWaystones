package com.itercio.client.renderer;

import com.itercio.entity.WaystoneMimicEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class MimicCrownLayer<M extends EntityModel<WaystoneMimicEntity>>
        extends RenderLayer<WaystoneMimicEntity, M> {

    private static final ResourceLocation GOLD =
            new ResourceLocation("minecraft", "textures/block/gold_block.png");

    private final ModelPart crown = createCrown();

    public MimicCrownLayer(RenderLayerParent<WaystoneMimicEntity, M> parent) {
        super(parent);
    }

    // Units are pixels. negative y is up.
    private static ModelPart createCrown() {
        MeshDefinition mesh = new MeshDefinition();

        CubeListBuilder cubes = CubeListBuilder.create()
                // band
                .texOffs(0, 0).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 2.0F, 1.0F)
                .texOffs(0, 0).addBox(-4.0F, -2.0F, 3.0F, 8.0F, 2.0F, 1.0F)
                .texOffs(0, 0).addBox(-4.0F, -2.0F, -3.0F, 1.0F, 2.0F, 6.0F)
                .texOffs(0, 0).addBox(3.0F, -2.0F, -3.0F, 1.0F, 2.0F, 6.0F)
                // corner points
                .texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 2.0F, 2.0F, 1.0F)
                .texOffs(0, 0).addBox(2.0F, -4.0F, -4.0F, 2.0F, 2.0F, 1.0F)
                .texOffs(0, 0).addBox(-4.0F, -4.0F, 3.0F, 2.0F, 2.0F, 1.0F)
                .texOffs(0, 0).addBox(2.0F, -4.0F, 3.0F, 2.0F, 2.0F, 1.0F);

        mesh.getRoot().addOrReplaceChild("crown", cubes, PartPose.ZERO);

        return LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light,
            WaystoneMimicEntity mimic, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float headYaw, float headPitch) {

        if (mimic.isInvisible()
                || !mimic.hasCustomName()
                || !mimic.getCustomName().getString().equalsIgnoreCase("itercio")) {
            return;
        }

        pose.pushPose();

        // Sit the crown at the top of the mob (because the hitbox is significantly smaller than the model).
        pose.translate(0.0F, 1.0F - mimic.getBbHeight(), 0.0F);

        this.crown.render(
                pose,
                buffers.getBuffer(RenderType.entityCutoutNoCull(GOLD)),
                light,
                OverlayTexture.NO_OVERLAY);

        pose.popPose();
    }
}