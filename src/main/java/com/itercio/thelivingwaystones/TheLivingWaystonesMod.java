package com.itercio.thelivingwaystones;

import com.itercio.event.WaystoneMimicFearHandler;
import com.itercio.event.WaystoneTeleportInterceptor;
import com.itercio.registry.ModEntities;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod("thelivingwaystones")
public class TheLivingWaystonesMod {
    public static final String MODID = "thelivingwaystones";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TheLivingWaystonesMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.register(new WaystoneMimicFearHandler());

        LOGGER.info("TheLivingWaystones loaded");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        WaystoneTeleportInterceptor.register();
    }
}
