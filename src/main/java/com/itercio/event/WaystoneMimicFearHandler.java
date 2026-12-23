package com.itercio.event;

import com.itercio.entity.WaystoneMimicEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Makes Iron Golems flee from Waystone Mimics and prevents them from
 * selecting a Waystone Mimic as an attack target.
 */
public class WaystoneMimicFearHandler {

    private static final float FEAR_DISTANCE = 16.0F;
    private static final double FLEE_WALK_SPEED = 1.0D;
    private static final double FLEE_RUN_SPEED = 1.3D;

    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }

        if (event.getEntity() instanceof IronGolem ironGolem) {
            ironGolem.goalSelector.addGoal(
                    0,
                    new AvoidEntityGoal<>(
                            ironGolem,
                            WaystoneMimicEntity.class,
                            FEAR_DISTANCE,
                            FLEE_WALK_SPEED,
                            FLEE_RUN_SPEED));

            // If a target was assigned before this handler ran, clear it.
            if (ironGolem.getTarget() instanceof WaystoneMimicEntity) {
                ironGolem.setTarget(null);
            }
        }
    }

    @SubscribeEvent
    public void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof IronGolem
                && event.getNewTarget() instanceof WaystoneMimicEntity) {
            event.setCanceled(true);
        }
    }
}
