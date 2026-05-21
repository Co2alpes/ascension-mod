package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * Entité représentant le corps physique inerte pendant la projection astrale
 */
public class AstralBodyEntity extends Entity {
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(AstralBodyEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUUID = null;
    private int lifeTime = 0;
    private static final int MAX_LIFE = 12000; // 10 minutes max

    public AstralBodyEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public AstralBodyEntity(Level level, LivingEntity owner) {
        this(CathayMod.ASTRAL_BODY_ENTITY.get(), level);
        this.ownerUUID = owner.getUUID();
        this.setPos(owner.getX(), owner.getY(), owner.getZ());
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
        this.entityData.set(HEALTH, owner.getHealth());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HEALTH, 20.0f);
    }

    public float getStoredHealth() {
        return this.entityData.get(HEALTH);
    }

    public void setStoredHealth(float health) {
        this.entityData.set(HEALTH, health);
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    @Override
    public void tick() {
        super.tick();

        lifeTime++;

        // Particules mystiques autour du corps
        if (this.level().isClientSide && lifeTime % 10 == 0) {
            for (int i = 0; i < 3; i++) {
                double offsetX = (this.random.nextDouble() - 0.5) * 1.5;
                double offsetY = this.random.nextDouble() * 2;
                double offsetZ = (this.random.nextDouble() - 0.5) * 1.5;

                this.level().addParticle(ParticleTypes.SOUL,
                    this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ,
                    0, 0.02, 0);

                if (this.random.nextFloat() < 0.3) {
                    this.level().addParticle(ParticleTypes.ENCHANT,
                        this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ,
                        0, 0.05, 0);
                }
            }
        }

        // Supprimer après le temps max ou si le propriétaire n'existe plus
        if (lifeTime >= MAX_LIFE) {
            this.discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Le corps astral transmet les dégâts à l'âme
        if (!this.level().isClientSide && ownerUUID != null) {
            Entity owner = this.level().getPlayerByUUID(ownerUUID);
            if (owner instanceof LivingEntity living) {
                living.hurt(source, amount);
                this.setStoredHealth(living.getHealth());
            }
        }
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return false; // Le corps peut recevoir des dégâts
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.lifeTime = tag.getInt("LifeTime");
        if (tag.hasUUID("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID");
        }
        if (tag.contains("StoredHealth")) {
            this.entityData.set(HEALTH, tag.getFloat("StoredHealth"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("LifeTime", this.lifeTime);
        if (this.ownerUUID != null) {
            tag.putUUID("OwnerUUID", this.ownerUUID);
        }
        tag.putFloat("StoredHealth", this.getStoredHealth());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0D; // 64 blocs
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
