package fr.cathay.mod.util;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gestionnaire de la Dimension Miroir
 * Sauvegarde une zone du monde et la restaure à la fin du sort
 */
public class MirrorDimensionManager {
    // Map des zones sauvegardées par UUID d'activation
    private static final Map<UUID, SavedRegion> savedRegions = new HashMap<>();

    public static class SavedRegion {
        private final Map<BlockPos, BlockState> blockStates = new HashMap<>();
        private final Map<BlockPos, CompoundTag> blockEntities = new HashMap<>();
        private final BlockPos center;
        private final int radius;
        private final long startTime;

        public SavedRegion(BlockPos center, int radius, long startTime) {
            this.center = center;
            this.radius = radius;
            this.startTime = startTime;
        }

        public Map<BlockPos, BlockState> getBlockStates() {
            return blockStates;
        }

        public Map<BlockPos, CompoundTag> getBlockEntities() {
            return blockEntities;
        }

        public BlockPos getCenter() {
            return center;
        }

        public int getRadius() {
            return radius;
        }

        public long getStartTime() {
            return startTime;
        }
    }

    /**
     * Sauvegarde une région sphérique du monde
     */
    public static UUID saveRegion(ServerLevel level, BlockPos center, int radius) {
        UUID regionId = UUID.randomUUID();
        SavedRegion region = new SavedRegion(center, radius, level.getGameTime());

        // Sauvegarder tous les blocs dans la sphère
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    // Vérifier si le bloc est dans la sphère
                    if (x * x + y * y + z * z <= radius * radius) {
                        BlockPos pos = center.offset(x, y, z);
                        BlockState state = level.getBlockState(pos);

                        // Sauvegarder l'état du bloc
                        region.blockStates.put(pos.immutable(), state);

                        // Sauvegarder les données de BlockEntity si présent
                        BlockEntity blockEntity = level.getBlockEntity(pos);
                        if (blockEntity != null) {
                            CompoundTag tag = blockEntity.saveWithoutMetadata(level.registryAccess());
                            region.blockEntities.put(pos.immutable(), tag);
                        }
                    }
                }
            }
        }

        savedRegions.put(regionId, region);
        return regionId;
    }

    /**
     * Restaure une région sauvegardée
     */
    public static void restoreRegion(ServerLevel level, UUID regionId) {
        SavedRegion region = savedRegions.get(regionId);
        if (region == null) {
            return;
        }

        // Restaurer tous les blocs
        for (Map.Entry<BlockPos, BlockState> entry : region.blockStates.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue();

            // Restaurer l'état du bloc
            level.setBlock(pos, state, 3);

            // Restaurer les données de BlockEntity si elles existent
            CompoundTag blockEntityData = region.blockEntities.get(pos);
            if (blockEntityData != null) {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity != null) {
                    blockEntity.loadWithComponents(blockEntityData, level.registryAccess());
                }
            }
        }

        // Supprimer la région sauvegardée
        savedRegions.remove(regionId);
    }

    /**
     * Vérifie si une région existe
     */
    public static boolean hasRegion(UUID regionId) {
        return savedRegions.containsKey(regionId);
    }

    /**
     * Obtient une région sauvegardée
     */
    public static SavedRegion getRegion(UUID regionId) {
        return savedRegions.get(regionId);
    }

    /**
     * Nettoie les régions trop anciennes (plus de 30 minutes)
     */
    public static void cleanupOldRegions(long currentTime) {
        savedRegions.entrySet().removeIf(entry -> {
            SavedRegion region = entry.getValue();
            long age = currentTime - region.startTime;
            return age > 36000; // 30 minutes en ticks (36000 ticks)
        });
    }
}
