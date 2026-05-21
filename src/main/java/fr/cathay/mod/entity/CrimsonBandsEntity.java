package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CrimsonBandsEntity extends Projectile {
    private static final EntityDataAccessor<Float> TARGET_X = SynchedEntityData.defineId(CrimsonBandsEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Y = SynchedEntityData.defineId(CrimsonBandsEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Z = SynchedEntityData.defineId(CrimsonBandsEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(CrimsonBandsEntity.class, EntityDataSerializers.INT);

    private int lifeTime = 0;
    private static final int MAX_LIFE = 100; // 5 secondes d'immobilisation
    private float powerMultiplier = 1.0f;
    private LivingEntity cachedTarget = null;

    public CrimsonBandsEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    public CrimsonBandsEntity(Level level, LivingEntity owner, LivingEntity target) {
        this(CathayMod.CRIMSON_BANDS_ENTITY.get(), level);
        this.setOwner(owner);

        // Position au milieu entre le propriétaire et la cible
        Vec3 ownerPos = owner.getEyePosition();
        Vec3 targetPos = target.position().add(0, target.getBbHeight() / 2, 0);
        Vec3 midPos = ownerPos.add(targetPos).scale(0.5);
        this.setPos(midPos.x, midPos.y, midPos.z);

        // Enregistrer la cible
        this.cachedTarget = target;
        this.entityData.set(TARGET_ID, target.getId());
        this.setTargetPosition(targetPos);

        if (owner instanceof net.minecraft.world.entity.player.Player player) {
            ManaData manaData = player.getData(CathayMod.MANA);
            this.powerMultiplier = manaData.powerMultiplier();
        }
    }

    public void setTargetPosition(Vec3 target) {
        this.entityData.set(TARGET_X, (float) target.x);
        this.entityData.set(TARGET_Y, (float) target.y);
        this.entityData.set(TARGET_Z, (float) target.z);
    }

    public Vec3 getTargetPosition() {
        float x = this.entityData.get(TARGET_X);
        float y = this.entityData.get(TARGET_Y);
        float z = this.entityData.get(TARGET_Z);
        if (x == 0 && y == 0 && z == 0) {
            return null;
        }
        return new Vec3(x, y, z);
    }

    public LivingEntity getTargetEntity() {
        if (cachedTarget != null && cachedTarget.isAlive()) {
            return cachedTarget;
        }

        int targetId = this.entityData.get(TARGET_ID);
        if (targetId != -1) {
            Entity entity = this.level().getEntity(targetId);
            if (entity instanceof LivingEntity living && living.isAlive()) {
                cachedTarget = living;
                return living;
            }
        }
        return null;
    }

    public Vec3 getOwnerPosition() {
        Entity owner = this.getOwner();
        if (owner != null) {
            return owner.position().add(0, owner.getEyeHeight(), 0);
        }
        return null;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(TARGET_X, 0.0f);
        builder.define(TARGET_Y, 0.0f);
        builder.define(TARGET_Z, 0.0f);
        builder.define(TARGET_ID, -1);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTime++;

        if (lifeTime > MAX_LIFE) {
            this.discard();
            return;
        }

        // Mettre à jour la position de la cible
        LivingEntity target = getTargetEntity();
        if (target != null && target.isAlive()) {
            Vec3 targetPos = target.position().add(0, target.getBbHeight() / 2, 0);
            setTargetPosition(targetPos);

            // Appliquer l'immobilisation
            if (!this.level().isClientSide) {
                // Slowness IV (quasi immobilité)
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 3, false, false));
                // Jump Boost négatif pour empêcher de sauter
                target.addEffect(new MobEffectInstance(MobEffects.JUMP, 5, 128, false, false));

                // Particules cramoisies autour de la cible
                if (lifeTime % 5 == 0 && this.level() instanceof ServerLevel serverLevel) {
                    for (int i = 0; i < 8; i++) {
                        double angle = (i / 8.0) * Math.PI * 2;
                        double radius = 0.8;
                        serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                            target.getX() + Math.cos(angle) * radius,
                            target.getY() + target.getBbHeight() / 2,
                            target.getZ() + Math.sin(angle) * radius,
                            1, 0, 0, 0, 0);
                    }
                }
            }
        } else {
            // Cible morte ou disparue
            this.discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lifeTime = tag.getInt("LifeTime");
        this.powerMultiplier = tag.getFloat("PowerMultiplier");
        if (tag.contains("TargetX")) {
            this.entityData.set(TARGET_X, tag.getFloat("TargetX"));
            this.entityData.set(TARGET_Y, tag.getFloat("TargetY"));
            this.entityData.set(TARGET_Z, tag.getFloat("TargetZ"));
        }
        if (tag.contains("TargetId")) {
            this.entityData.set(TARGET_ID, tag.getInt("TargetId"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTime", this.lifeTime);
        tag.putFloat("PowerMultiplier", this.powerMultiplier);
        Vec3 targetPos = getTargetPosition();
        if (targetPos != null) {
            tag.putFloat("TargetX", (float) targetPos.x);
            tag.putFloat("TargetY", (float) targetPos.y);
            tag.putFloat("TargetZ", (float) targetPos.z);
        }
        tag.putInt("TargetId", this.entityData.get(TARGET_ID));
    }
}
