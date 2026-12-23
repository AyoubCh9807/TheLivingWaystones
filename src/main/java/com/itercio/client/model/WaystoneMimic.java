package com.itercio.client.model;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import com.itercio.client.animation.newmimicmodelAnimation;
import com.itercio.entity.WaystoneMimicEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.HierarchicalModel;

// Made with Blockbench 5.2.4
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports

public class WaystoneMimic<T extends WaystoneMimicEntity> extends HierarchicalModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in
	// the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
			new ResourceLocation("modid", "waystone_mimic"), "main");
	private final ModelPart root;
	private final ModelPart mimic;
	private final ModelPart waystone;
	private final ModelPart legs;
	private final ModelPart leg1;
	private final ModelPart limb1;
	private final ModelPart legs2;
	private final ModelPart limb2;
	private final ModelPart legs3;
	private final ModelPart limb3;
	private final ModelPart leg4;
	private final ModelPart limb4;

	public WaystoneMimic(ModelPart root) {
		this.root = root;
		this.mimic = root.getChild("mimic");
		this.waystone = this.mimic.getChild("waystone");
		this.legs = this.mimic.getChild("legs");
		this.leg1 = this.legs.getChild("leg1");
		this.limb1 = this.leg1.getChild("limb1");
		this.legs2 = this.legs.getChild("legs2");
		this.limb2 = this.legs2.getChild("limb2");
		this.legs3 = this.legs.getChild("legs3");
		this.limb3 = this.legs3.getChild("limb3");
		this.leg4 = this.legs.getChild("leg4");
		this.limb4 = this.leg4.getChild("limb4");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition mimic = partdefinition.addOrReplaceChild("mimic", CubeListBuilder.create(), PartPose.offset(0.0F, 16.5F, 0.0F));

		PartDefinition waystone = mimic.addOrReplaceChild("waystone", CubeListBuilder.create().texOffs(96, 19).addBox(-4.0F, -32.0F, -4.0F, 8.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 25).addBox(-5.0F, -30.0F, -5.0F, 10.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(0, 37).addBox(-7.0F, -28.0F, -7.0F, 14.0F, 2.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(56, 37).addBox(-6.0F, -26.0F, -6.0F, 12.0F, 2.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-5.0F, -24.0F, -5.0F, 10.0F, 15.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(56, 51).addBox(-6.0F, -9.0F, -6.0F, 12.0F, 2.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(40, 19).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 4.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(40, 0).addBox(-8.0F, -3.0F, -8.0F, 16.0F, 3.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 1.0F, 0.0F));

		PartDefinition legs = mimic.addOrReplaceChild("legs", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition leg1 = legs.addOrReplaceChild("leg1", CubeListBuilder.create(), PartPose.offset(-5.0F, -4.0F, 5.0F));

		PartDefinition cube_r1 = leg1.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(0, 53).addBox(-18.1504F, -11.5971F, -3.5F, 10.0F, 7.0F, 7.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(5.0F, 10.0F, -5.0F, 0.2533F, 0.7519F, 0.3622F));

		PartDefinition limb1 = leg1.addOrReplaceChild("limb1", CubeListBuilder.create(), PartPose.offset(5.0F, 10.0F, -5.0F));

		PartDefinition cube_r2 = limb1.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(34, 53).addBox(0.4397F, 15.9484F, -1.5F, 7.0F, 3.0F, 3.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(0.0F, -0.25F, 0.0F, 0.7617F, -0.2143F, 1.7902F));

		PartDefinition cube_r3 = limb1.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(0, 109).addBox(-8.5603F, 14.9484F, -2.5F, 9.0F, 5.0F, 5.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7617F, -0.2143F, 1.7902F));

		PartDefinition legs2 = legs.addOrReplaceChild("legs2", CubeListBuilder.create(), PartPose.offset(5.0F, -4.0F, 5.0F));

		PartDefinition cube_r4 = legs2.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(0, 67).addBox(-18.1504F, -11.5971F, -3.5F, 10.0F, 7.0F, 7.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(-5.0F, 10.0F, -5.0F, 2.8883F, 0.7519F, 2.7794F));

		PartDefinition limb2 = legs2.addOrReplaceChild("limb2", CubeListBuilder.create(), PartPose.offset(-5.0F, 10.0F, -5.0F));

		PartDefinition cube_r5 = limb2.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(34, 59).addBox(0.4397F, 15.9484F, -1.5F, 7.0F, 3.0F, 3.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(0.0F, -0.25F, 0.0F, 2.3799F, -0.2143F, 1.3514F));

		PartDefinition cube_r6 = limb2.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(28, 109).addBox(-8.5603F, 14.9484F, -2.5F, 9.0F, 5.0F, 5.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.3799F, -0.2143F, 1.3514F));

		PartDefinition legs3 = legs.addOrReplaceChild("legs3", CubeListBuilder.create(), PartPose.offset(5.0F, -4.0F, -5.0F));

		PartDefinition cube_r7 = legs3.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(0, 81).addBox(-18.1504F, -11.5971F, -3.5F, 10.0F, 7.0F, 7.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(-5.0F, 10.0F, 5.0F, -2.8883F, -0.7519F, 2.7794F));

		PartDefinition limb3 = legs3.addOrReplaceChild("limb3", CubeListBuilder.create(), PartPose.offset(-5.0F, 10.0F, 5.0F));

		PartDefinition cube_r8 = limb3.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(96, 29).addBox(0.4397F, 15.9484F, -1.5F, 7.0F, 3.0F, 3.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(0.0F, -0.25F, 0.0F, -2.3799F, 0.2143F, 1.3514F));

		PartDefinition cube_r9 = limb3.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(34, 65).addBox(-8.5603F, 14.9484F, -2.5F, 9.0F, 5.0F, 5.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -2.3799F, 0.2143F, 1.3514F));

		PartDefinition leg4 = legs.addOrReplaceChild("leg4", CubeListBuilder.create(), PartPose.offset(-5.0F, -4.0F, -5.0F));

		PartDefinition cube_r10 = leg4.addOrReplaceChild("cube_r10", CubeListBuilder.create().texOffs(0, 95).addBox(-18.1504F, -11.5971F, -3.5F, 10.0F, 7.0F, 7.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(5.0F, 10.0F, 5.0F, -0.2533F, -0.7519F, 0.3622F));

		PartDefinition limb4 = leg4.addOrReplaceChild("limb4", CubeListBuilder.create(), PartPose.offset(5.0F, 10.0F, 5.0F));

		PartDefinition cube_r11 = limb4.addOrReplaceChild("cube_r11", CubeListBuilder.create().texOffs(0, 119).addBox(0.4397F, 15.9484F, -1.5F, 7.0F, 3.0F, 3.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(0.0F, -0.25F, 0.0F, -0.7617F, 0.2143F, 1.7902F));

		PartDefinition cube_r12 = limb4.addOrReplaceChild("cube_r12", CubeListBuilder.create().texOffs(34, 75).addBox(-8.5603F, 14.9484F, -2.5F, 9.0F, 5.0F, 5.0F, new CubeDeformation(-0.125F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7617F, 0.2143F, 1.7902F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
			float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		if (!entity.isLeapingClient() && !entity.isPlayingDeathAnimation()) {
			this.animateWalk(newmimicmodelAnimation.walk, limbSwing, limbSwingAmount, 2.0F, 2.5F);
		}
		this.animate(entity.jumpAnimationState, newmimicmodelAnimation.jump, ageInTicks);
		this.animate(entity.wakeAnimationState, newmimicmodelAnimation.wake, ageInTicks);
		this.animate(entity.deathAnimationState, newmimicmodelAnimation.sleep, ageInTicks);
	}
}