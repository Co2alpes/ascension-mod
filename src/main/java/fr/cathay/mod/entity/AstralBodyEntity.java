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
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * Entité représentant le corps physique inerte pendant la projection astrale
 * Le corps est en position allongée (comme dormant) et ne peut pas se défendre
 */
public class AstralBodyEntity extends Mob {
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(AstralBodyEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUUID = null;
    private int lifeTime = 0;
    private static final int MAX_LIFE = 12000; // 10 minutes max

    public AstralBodyEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.noCulling = true;
        this.setNoAi(true); // Pas d'IA
    }

    public AstralBodyEntity(Level level, Player owner) {
        this(CathayMod.ASTRAL_BODY_ENTITY.get(), level);
        this.ownerUUID = owner.getUUID();
        this.setPos(owner.getX(), owner.getY(), owner.getZ());
        this.setYRot(owner.getYRot());
        this.setXRot(0); // Pas d'inclinaison pour la position allongée

        // Copier la santé du joueur
        this.setHealth(owner.getHealth());
        this.entityData.set(HEALTH, owner.getHealth());

        this.setPose(Pose.SLEEPING); // Position allongée
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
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

        // Maintenir la position allongée
        this.setPose(Pose.SLEEPING);

        // Le corps ne bouge jamais
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);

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
        if (!this.level().isClientSide && ownerUUID != null) {
            Player owner = this.level().getPlayerByUUID(ownerUUID);
            if (owner != null) {
                // Appliquer les dégâts au joueur
                owner.hurt(source, amount);
                this.setStoredHealth(owner.getHealth());

                // Si le clone meurt, tuer le joueur aussi
                if (owner.getHealth() <= 0) {
                    owner.kill();
                    this.discard();
                }
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource cause) {
        // Si le clone meurt, le joueur meurt aussi
        if (!this.level().isClientSide && ownerUUID != null) {
            Player owner = this.level().getPlayerByUUID(ownerUUID);
            if (owner != null && owner.isAlive()) {
                owner.removeEffect(CathayMod.ASTRAL_PROJECTION_EFFECT);
                owner.hurt(cause, Float.MAX_VALUE); // Tuer le joueur
            }
        }
        super.die(cause);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return false; // Le corps peut recevoir des dégâts
    }

    @Override
    public boolean canAttack(net.minecraft.world.entity.LivingEntity target) {
        return false; // Le corps ne peut pas attaquer
    }

    @Override
    public void aiStep() {
        // Le corps ne fait rien, il est complètement inerte
        // Ne rien faire - le corps est inerte
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.lifeTime = tag.getInt("LifeTime");
        if (tag.hasUUID("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID");
        }
        if (tag.contains("StoredHealth")) {
            this.entityData.set(HEALTH, tag.getFloat("StoredHealth"));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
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
