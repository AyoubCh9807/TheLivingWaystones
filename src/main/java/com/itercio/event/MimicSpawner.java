package com.itercio.event;

import com.itercio.entity.WaystoneMimicEntity;
import com.itercio.registry.ModEntities;
import java.util.Optional;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.core.WaystoneManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

public class MimicSpawner {

    public static boolean isWaystone(ResourceLocation id) {
        return id != null && id.getNamespace().equals("waystones") && id.getPath().contains("waystone");
    }

    /** Replaces the waystone block at (or just below) pos with a mimic. Returns false if it wasn't a waystone. */
    public static boolean spawn(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return false;
        }

        BlockState state = level.getBlockState(pos);
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (!isWaystone(blockId)) {
            return false;
        }

        BlockPos spawnPos = pos;
        BlockState spawnState = state;
        ResourceLocation belowId = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos.below()).getBlock());
        if (belowId != null && belowId.equals(blockId)) {
            spawnPos = pos.below();
            spawnState = level.getBlockState(spawnPos);
        }

        // Read the name and BlockEntity NBT BEFORE removing the block
        String savedName = "";
        if (level instanceof ServerLevel serverLevel) {
            Optional<IWaystone> waystoneOpt = WaystoneManager.get(serverLevel.getServer()).getWaystoneAt(serverLevel, spawnPos);
            if (waystoneOpt.isPresent() && waystoneOpt.get().hasName()) {
                savedName = waystoneOpt.get().getName();
            }
        }

        BlockEntity be = level.getBlockEntity(spawnPos);
        CompoundTag savedBeTag = be != null ? be.saveWithoutMetadata() : null;

        WaystoneMimicEntity mimic = ModEntities.WAYSTONE_MIMIC.get().create(level);
        if (mimic == null) {
            return false;
        }

        mimic.setVariant(blockId.getPath());
        mimic.setWaystoneBlock(blockId);
        mimic.setWaystoneBlockState(spawnState);
        mimic.setSavedWaystoneName(savedName);
        mimic.setSavedWaystoneData(savedBeTag);

        level.removeBlock(spawnPos, false);

        mimic.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0.0F, 0.0F);
        level.addFreshEntity(mimic);
        mimic.setHomePos(spawnPos);
        return true;
    }
}