package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.util.MirrorDimensionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * Entité qui marque la zone de la Dimension Miroir
 */
public class MirrorDimensionEntity extends Entity {
    private static final EntityDataAccessor<Integer> RADIUS = SynchedEntityData.defineId(MirrorDimensionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ALPHA = SynchedEntityData.defineId(MirrorDimensionEntity.class, EntityDataSerializers.FLOAT);

    private int lifeTime = 0;
    private static final int MAX_LIFE = 6000; // 5 minutes
    private UUID savedRegionId = null;
    private boolean regionSaved = false;
    private UUID ownerUUID = null;

    public MirrorDimensionEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true; // Important pour le rendu
    }

    public MirrorDimensionEntity(Level level, BlockPos center, int radius, UUID ownerUUID) {
        this(CathayMod.MIRROR_DIMENSION_ENTITY.get(), level);
        this.setPos(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5);
        this.entityData.set(RADIUS, radius);
        this.entityData.set(ALPHA, 1.0f); // Commence directement visible
        this.ownerUUID = ownerUUID;
        this.noCulling = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 20);
        builder.define(ALPHA, 1.0f);
    }

    public int getRadius() {
        return this.entityData.get(RADIUS);
    }

    public float getAlpha() {
        return this.entityData.get(ALPHA);
    }

    @Override
    public void tick() {
        super.tick();

        // Sauvegarder la région au premier tick (côté serveur uniquement)
        if (!this.level().isClientSide && !regionSaved) {
            ServerLevel serverLevel = (ServerLevel) this.level();
            BlockPos center = this.blockPosition();
            int radius = getRadius();

            this.savedRegionId = MirrorDimensionManager.saveRegion(serverLevel, center, radius);
            this.regionSaved = true;
        }

        lifeTime++;

        // Animation de disparition progressive à la fin
        if (lifeTime >= MAX_LIFE - 40) {
            float newAlpha = (MAX_LIFE - lifeTime) / 40.0f;
            this.entityData.set(ALPHA, Math.max(0, newAlpha));
        }

        // Effets de particules dans toute la sphère
        if (this.level().isClientSide) {
            int radius = getRadius();
            double centerX = this.getX();
            double centerY = this.getY();
            double centerZ = this.getZ();

            // Particules dorées sur la surface de la sphère (chaque tick)
            if (lifeTime % 2 == 0) {
                for (int i = 0; i < 8; i++) {
                    double theta = this.random.nextDouble() * Math.PI * 2;
                    double phi = Math.acos(2 * this.random.nextDouble() - 1);

                    double x = centerX + radius * Math.sin(phi) * Math.cos(theta);
                    double y = centerY + radius * Math.sin(phi) * Math.sin(theta);
                    double z = centerZ + radius * Math.cos(phi);

                    this.level().addParticle(ParticleTypes.GLOW, x, y, z, 0, 0, 0);

                    if (this.random.nextFloat() < 0.4) {
                        this.level().addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0, 0);
                    }
                }
            }

            // Particules dorées flottantes à l'intérieur de la sphère (chaque tick)
            for (int i = 0; i < 15; i++) {
                // Générer une position aléatoire à l'intérieur de la sphère
                double theta = this.random.nextDouble() * Math.PI * 2;
                double phi = Math.acos(2 * this.random.nextDouble() - 1);
                double r = radius * Math.cbrt(this.random.nextDouble()); // Distribution uniforme dans le volume

                double x = centerX + r * Math.sin(phi) * Math.cos(theta);
                double y = centerY + r * Math.sin(phi) * Math.sin(theta);
                double z = centerZ + r * Math.cos(phi);

                // Particules dorées scintillantes montantes
                this.level().addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.03, 0);

                if (this.random.nextFloat() < 0.4) {
                    this.level().addParticle(ParticleTypes.ENCHANT, x, y, z, 0, 0.06, 0);
                }

                if (this.random.nextFloat() < 0.2) {
                    this.level().addParticle(ParticleTypes.GLOW, x, y, z, 0, 0.01, 0);
                }
            }

            // Particules portail tournoyantes (chaque 3 ticks)
            if (lifeTime % 3 == 0) {
                for (int i = 0; i < 10; i++) {
                    double angle = (i / 10.0) * Math.PI * 2 + (lifeTime * 0.05);
                    double currentRadius = radius * 0.7;

                    double x = centerX + currentRadius * Math.cos(angle);
                    double z = centerZ + currentRadius * Math.sin(angle);
                    double y = centerY + (this.random.nextDouble() - 0.5) * radius;

                    this.level().addParticle(ParticleTypes.PORTAL, x, y, z,
                        (centerX - x) * 0.01, 0.1, (centerZ - z) * 0.01);
                }
            }

            // Éclairs de lumière aléatoires (chaque 5 ticks)
            if (lifeTime % 5 == 0 && this.random.nextFloat() < 0.3) {
                double theta = this.random.nextDouble() * Math.PI * 2;
                double phi = Math.acos(2 * this.random.nextDouble() - 1);
                double r = radius * 0.5;

                double x = centerX + r * Math.sin(phi) * Math.cos(theta);
                double y = centerY + r * Math.sin(phi) * Math.sin(theta);
                double z = centerZ + r * Math.cos(phi);

                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0, 0, 0);
            }
        }

        // Restaurer la région et se supprimer à la fin
        if (lifeTime >= MAX_LIFE) {
            if (!this.level().isClientSide) {
                endDimension(true);
            }
            this.discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.lifeTime = tag.getInt("LifeTime");
        this.regionSaved = tag.getBoolean("RegionSaved");
        if (tag.hasUUID("SavedRegionId")) {
            this.savedRegionId = tag.getUUID("SavedRegionId");
        }
        if (tag.hasUUID("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("LifeTime", this.lifeTime);
        tag.putBoolean("RegionSaved", this.regionSaved);
        if (this.savedRegionId != null) {
            tag.putUUID("SavedRegionId", this.savedRegionId);
        }
        if (this.ownerUUID != null) {
            tag.putUUID("OwnerUUID", this.ownerUUID);
        }
    }

    /**
     * Termine la dimension (restauration et nettoyage)
     */
    private void endDimension(boolean applyCooldown) {
        if (savedRegionId != null) {
            ServerLevel serverLevel = (ServerLevel) this.level();
            MirrorDimensionManager.restoreRegion(serverLevel, savedRegionId);
        }

        // Nettoyer le SkillData du propriétaire et appliquer le cooldown si nécessaire
        if (ownerUUID != null) {
            ServerLevel serverLevel = (ServerLevel) this.level();
            net.minecraft.world.entity.player.Player owner = serverLevel.getPlayerByUUID(ownerUUID);
            if (owner != null) {
                fr.cathay.mod.attachment.SkillData skillData = owner.getData(CathayMod.SKILLS);
                if (skillData.hasMirrorDimension()) {
                    fr.cathay.mod.attachment.SkillData newSkillData = skillData.clearMirrorDimensionEntity();

                    // Appliquer le cooldown si demandé
                    if (applyCooldown) {
                        net.minecraft.resources.ResourceLocation effectId = CathayMod.MIRROR_DIMENSION_EFFECT.getId();
                        newSkillData = newSkillData.setCooldown(effectId, 12000); // 10 minutes
                    }

                    owner.setData(CathayMod.SKILLS, newSkillData);

                    if (owner instanceof ServerPlayer serverPlayer) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(serverPlayer,
                            new fr.cathay.mod.network.SyncSkillsPacket(newSkillData));
                    }
                }
            }
        }
    }

    /**
     * Force la fin de la dimension miroir (restauration anticipée)
     */
    public void forceEnd() {
        if (!this.level().isClientSide) {
            endDimension(false); // Pas de cooldown, géré manuellement
        }
        this.discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384.0D; // 128 blocs
    }
}
