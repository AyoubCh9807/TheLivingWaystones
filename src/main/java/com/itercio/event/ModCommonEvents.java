package com.itercio.event;

import com.itercio.entity.WaystoneMimicEntity;
import com.itercio.registry.ModEntities;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "thelivingwaystones", bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModCommonEvents {
    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.WAYSTONE_MIMIC.get(), WaystoneMimicEntity.createAttributes().build());
    }
}