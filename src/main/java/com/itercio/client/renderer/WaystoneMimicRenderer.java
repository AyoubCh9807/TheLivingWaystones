package com.itercio.client.renderer;

import com.itercio.client.model.WaystoneMimic;
import com.itercio.entity.WaystoneMimicEntity;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class WaystoneMimicRenderer extends MobRenderer<WaystoneMimicEntity, WaystoneMimic<WaystoneMimicEntity>> {
    private static final ResourceLocation DEFAULT_TEX = new ResourceLocation("thelivingwaystones",
            "textures/entity/waystone_mimic.png");
    private static final ResourceLocation MOSSY_TEX = new ResourceLocation("thelivingwaystones",
            "textures/entity/mossy_waystone_mimic.png");
    private static final ResourceLocation SANDY_TEX = new ResourceLocation("thelivingwaystones",
            "textures/entity/sandy_waystone_mimic.png");
    private static final ResourceLocation END_TEX = new ResourceLocation("thelivingwaystones",
            "textures/entity/end_waystone_mimic.png");
    private static final ResourceLocation BLACKSTONE_TEX = new ResourceLocation("thelivingwaystones",
            "textures/entity/blackstone_waystone_mimic.png");
    private static final ResourceLocation DEEPSLATE_TEX = new ResourceLocation("thelivingwaystones",
            "textures/entity/deepslate_waystone_mimic.png");

    private static final Map<String, ResourceLocation> RESOLVED_CACHE = new ConcurrentHashMap<>();

    public WaystoneMimicRenderer(EntityRendererProvider.Context context) {
        super(context, new WaystoneMimic<>(context.bakeLayer(WaystoneMimic.LAYER_LOCATION)), 0.5F);
        this.addLayer(new MimicCrownLayer<>(this));
    }

    @Override
    public ResourceLocation getTextureLocation(WaystoneMimicEntity entity) {
        String variant = entity.getVariant();
        String key = variant == null ? "" : variant;
        return RESOLVED_CACHE.computeIfAbsent(key, k -> {
            ResourceLocation chosen = resolveVariantTexture(k);
            return Minecraft.getInstance().getResourceManager().getResource(chosen).isPresent()
                    ? chosen
                    : DEFAULT_TEX;
        });
    }

    private ResourceLocation resolveVariantTexture(String variant) {
        if (variant.isEmpty()) {
            return DEFAULT_TEX;
        }
        if (variant.contains("mossy")) {
            return MOSSY_TEX;
        }
        if (variant.contains("sandy")) {
            return SANDY_TEX;
        }
        if (variant.contains("end")) {
            return END_TEX;
        }
        if (variant.contains("deepslate")) {
            return DEEPSLATE_TEX;
        }
        if (variant.contains("blackstone")) {
            return BLACKSTONE_TEX;
        }
        return DEFAULT_TEX;
    }

    @Override
    protected float getFlipDegrees(WaystoneMimicEntity entity) {
        return 0.0F;
    }
}