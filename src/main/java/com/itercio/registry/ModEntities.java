package com.itercio.registry;

import com.itercio.entity.WaystoneMimicEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "thelivingwaystones");

    public static final RegistryObject<EntityType<WaystoneMimicEntity>> WAYSTONE_MIMIC =
            ENTITY_TYPES.register("waystone_mimic", () ->
                    EntityType.Builder.of(WaystoneMimicEntity::new, MobCategory.MONSTER)
                            .sized(0.9F, 1.9F)
                            .build("waystone_mimic"));
}