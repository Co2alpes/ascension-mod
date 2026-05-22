package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Zone de Restauration Temporelle
 * Sauvegarde l'état des blocs dans une zone et peut les restaurer
 */
public class TimeRestorationZoneEntity extends Entity {
    private static final int ZONE_RADIUS = 10; // Rayon de 10 blocs
    private static final int MAX_DURATION = 600; // 30 secondes
    private static final int RESTORATION_DELAY = 200; // 10 secondes avant restauration automatique

    private UUID ownerUUID = null;
    private int duration = 0;
    private boolean canRestore = false;
    private final Map<BlockPos, BlockState> savedBlocks = new HashMap<>();

    public TimeRestorationZoneEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public TimeRestorationZoneEntity(Level level, Player owner) {
        this(CathayMod.TIME_RESTORATION_ZONE_ENTITY.get(), level);
        this.ownerUUID = owner.getUUID();
        this.setPos(owner.getX(), owner.getY(), owner.getZ());

        // Sauvegarder l'état initial des blocs dans la zone
        if (!level.isClientSide) {
            saveBlockStates();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // Pas de données synchronisées spéciales
    }

    private void saveBlockStates() {
        BlockPos center = this.blockPosition();

        for (int x = -ZONE_RADIUS; x <= ZONE_RADIUS; x++) {
            for (int y = -ZONE_RADIUS; y <= ZONE_RADIUS; y++) {
                for (int z = -ZONE_RADIUS; z <= ZONE_RADIUS; z++) {
                    BlockPos pos = center.offset(x, y, z);

                    // Vérifier si le bloc est dans le rayon sphérique
                    if (center.distSqr(pos) <= ZONE_RADIUS * ZONE_RADIUS) {
                        BlockState state = level().getBlockState(pos);
                        if (!state.isAir()) {
                            savedBlocks.put(pos, state);
                        }
                    }
                }
            }
        }
    }

    public void restoreBlockStates() {
        if (level().isClientSide) return;

        // Restaurer tous les blocs sauvegardés
        for (Map.Entry<BlockPos, BlockState> entry : savedBlocks.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState originalState = entry.getValue();
            BlockState currentState = level().getBlockState(pos);

            // Restaurer uniquement si le bloc a changé
            if (!currentState.equals(originalState)) {
                level().setBlock(pos, originalState, 3);
            }
        }

        // Effets visuels de restauration
        if (level() instanceof ServerLevel serverLevel) {
            BlockPos center = this.blockPosition();
            serverLevel.sendParticles(ParticleTypes.GLOW,
                center.getX(), center.getY() + 1, center.getZ(),
                100, ZONE_RADIUS, ZONE_RADIUS, ZONE_RADIUS, 0.1);

            level().playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0f, 1.5f);
        }

        // Activer le cooldown pour le propriétaire de la zone
        if (ownerUUID != null) {
            Player owner = level().getPlayerByUUID(ownerUUID);
            if (owner != null) {
                net.minecraft.resources.ResourceLocation effectId = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.TIME_RESTORATION_EFFECT.get());
                if (effectId != null) {
                    fr.cathay.mod.attachment.SkillData skillData = owner.getData(CathayMod.SKILLS);
                    fr.cathay.mod.attachment.SkillData newSkillData = skillData.setCooldown(effectId, 600); // 30 secondes
                    owner.setData(CathayMod.SKILLS, newSkillData);

                    if (owner instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(serverPlayer,
                            new fr.cathay.mod.network.SyncSkillsPacket(newSkillData));
                    }
                }
            }
        }

        // Supprimer la zone
        this.discard();
    }

    @Override
    public void tick() {
        super.tick();

        duration++;

        // Particules visuelles de la zone
        if (level().isClientSide && duration % 4 == 0) {
            BlockPos center = this.blockPosition();

            // Particules vertes sur la surface de la zone
            for (int i = 0; i < 15; i++) {
                // Position aléatoire dans un cercle au sol
                double angle = level().random.nextDouble() * Math.PI * 2;
                double radius = level().random.nextDouble() * ZONE_RADIUS;
                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;

                // Trouver la hauteur du sol
                BlockPos groundPos = center.offset((int)offsetX, 0, (int)offsetZ);
                int groundY = center.getY();

                // Chercher le sol vers le bas et vers le haut
                boolean foundGround = false;
                for (int y = 0; y < ZONE_RADIUS; y++) {
                    BlockPos checkPos = groundPos.below(y);
                    if (!level().getBlockState(checkPos).isAir()) {
                        groundY = checkPos.getY() + 1;
                        foundGround = true;
                        break;
                    }
                }

                // Si pas trouvé en bas, chercher au-dessus
                if (!foundGround) {
                    for (int y = 0; y < ZONE_RADIUS; y++) {
                        BlockPos checkPos = groundPos.above(y);
                        if (!level().getBlockState(checkPos).isAir()) {
                            groundY = checkPos.getY() + 1;
                            break;
                        }
                    }
                }

                // Particules vertes brillantes au sol (GLOW - vert)
                level().addParticle(ParticleTypes.GLOW,
                    center.getX() + offsetX,
                    groundY + 0.1,
                    center.getZ() + offsetZ,
                    0, 0.02, 0);

                // Particules vertes HAPPY_VILLAGER (moins fréquentes)
                if (i % 3 == 0) {
                    level().addParticle(ParticleTypes.HAPPY_VILLAGER,
                        center.getX() + offsetX,
                        groundY + 0.1,
                        center.getZ() + offsetZ,
                        0, 0, 0);
                }
            }

            // Cercle de particules vertes en périphérie
            for (int i = 0; i < 12; i++) {
                double angle = (i / 12.0) * Math.PI * 2;
                double offsetX = Math.cos(angle) * ZONE_RADIUS;
                double offsetZ = Math.sin(angle) * ZONE_RADIUS;

                level().addParticle(ParticleTypes.GLOW,
                    center.getX() + offsetX,
                    center.getY() + 0.5,
                    center.getZ() + offsetZ,
                    0, 0.05, 0);

                // END_ROD moins fréquent
                if (i % 2 == 0) {
                    level().addParticle(ParticleTypes.END_ROD,
                        center.getX() + offsetX,
                        center.getY() + 0.5,
                        center.getZ() + offsetZ,
                        0, 0.02, 0);
                }
            }
        }

        // Permettre la restauration après un délai
        if (duration >= RESTORATION_DELAY && !canRestore) {
            canRestore = true;
            if (!level().isClientSide && ownerUUID != null) {
                Player owner = level().getPlayerByUUID(ownerUUID);
                if (owner != null) {
                    owner.displayClientMessage(net.minecraft.network.chat.Component.literal("Zone prête à restaurer ! Utilisez à nouveau le sort."), true);
                }
            }
        }

        // Restauration automatique après la durée maximale
        if (duration >= MAX_DURATION) {
            if (!level().isClientSide) {
                restoreBlockStates();
            }
        }
    }

    public boolean canRestore() {
        return canRestore;
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.duration = tag.getInt("Duration");
        this.canRestore = tag.getBoolean("CanRestore");

        if (tag.hasUUID("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID");
        }

        // Charger les blocs sauvegardés
        ListTag blocksList = tag.getList("SavedBlocks", 10);
        for (int i = 0; i < blocksList.size(); i++) {
            CompoundTag blockTag = blocksList.getCompound(i);
            BlockPos pos = NbtUtils.readBlockPos(blockTag, "Pos").orElse(BlockPos.ZERO);
            BlockState state = NbtUtils.readBlockState(level().holderLookup(net.minecraft.core.registries.Registries.BLOCK), blockTag.getCompound("State"));
            savedBlocks.put(pos, state);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Duration", this.duration);
        tag.putBoolean("CanRestore", this.canRestore);

        if (this.ownerUUID != null) {
            tag.putUUID("OwnerUUID", this.ownerUUID);
        }

        // Sauvegarder les blocs
        ListTag blocksList = new ListTag();
        for (Map.Entry<BlockPos, BlockState> entry : savedBlocks.entrySet()) {
            CompoundTag blockTag = new CompoundTag();
            blockTag.put("Pos", NbtUtils.writeBlockPos(entry.getKey()));
            blockTag.put("State", NbtUtils.writeBlockState(entry.getValue()));
            blocksList.add(blockTag);
        }
        tag.put("SavedBlocks", blocksList);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384.0D; // 128 blocs
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
