package com.itercio.event;

import com.itercio.entity.WaystoneMimicEntity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "waystones_plus")
public class MimicCombatEvents {

    /*
     * Player melee attacks.
     */
    @SubscribeEvent
    public static void onPlayerAttacksMimic(
            AttackEntityEvent event) {

        if (event.getEntity().level().isClientSide()) {
            return;
        }

        if (!(event.getTarget() instanceof WaystoneMimicEntity mimic)) {
            return;
        }

        Player player = event.getEntity();

        if (!mimic.canFight(player)) {
            event.setCanceled(true);
        }
    }

    /*
     * All incoming damage from players and mobs.
     *
     * Includes melee and owned projectiles.
     */
    @SubscribeEvent
    public static void onMimicIsAttacked(
            LivingAttackEvent event) {

        if (event.getEntity().level().isClientSide()) {
            return;
        }

        if (!(event.getEntity() instanceof WaystoneMimicEntity mimic)) {
            return;
        }

        LivingEntity attacker = WaystoneMimicEntity.getLivingAttacker(event.getSource());

        if (attacker == null) {
            return;
        }

        if (!mimic.canBeDamagedBy(attacker, event.getSource())) {
            event.setCanceled(true);
        }
    }
}