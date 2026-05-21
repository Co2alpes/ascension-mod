package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class LightningBoltEntity extends Projectile {
    private static final EntityDataAccessor<Float> TARGET_X = SynchedEntityData.defineId(LightningBoltEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Y = SynchedEntityData.defineId(LightningBoltEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Z = SynchedEntityData.defineId(LightningBoltEntity.class, EntityDataSerializers.FLOAT);

    private int lifeTime = 0;
    private static final int MAX_LIFE = 8;
    private float powerMultiplier = 1.0f;

    public LightningBoltEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    public LightningBoltEntity(Level level, LivingEntity owner) {
        this(CathayMod.LIGHTNING_BOLT_ENTITY.get(), level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getEyeY() - 0.2, owner.getZ());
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

    public void setPowerMultiplier(float multiplier) {
        this.powerMultiplier = multiplier;
    }

    public float getPowerMultiplier() {
        return this.powerMultiplier;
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
    }

    @Override
    public void tick() {
        super.tick();
        lifeTime++;
        if (lifeTime > MAX_LIFE) {
            this.discard();
            return;
        }

        // L'éclair ne bouge pas, c'est juste un effet visuel
        // Vérifier si on touche la cible
        Vec3 targetPosition = getTargetPosition();
        if (!this.level().isClientSide && targetPosition != null && lifeTime == 1) {
            // Inflige des dégâts à la cible au premier tick
            Entity owner = this.getOwner();
            double searchRadius = 1.5;
            java.util.List<LivingEntity> hitEntities = this.level().getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(targetPosition.add(-searchRadius, -searchRadius, -searchRadius),
                    targetPosition.add(searchRadius, searchRadius, searchRadius)),
                e -> e != owner && e.isAlive());

            for (LivingEntity target : hitEntities) {
                float damage = 2.5f * this.powerMultiplier;
                target.hurt(this.damageSources().lightningBolt(), damage);
                if (this.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        target.getX(), target.getY() + target.getBbHeight()/2, target.getZ(),
                        15, 0.3, 0.3, 0.3, 0.05);
                }
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = this.getOwner();

        if (target instanceof LivingEntity livingTarget && owner instanceof LivingEntity livingOwner) {
            float damage = 2.5f * this.powerMultiplier;
            livingTarget.hurt(this.damageSources().lightningBolt(), damage);

            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    target.getX(), target.getY() + target.getBbHeight()/2, target.getZ(),
                    15, 0.3, 0.3, 0.3, 0.05);
            }
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (result.getType() == HitResult.Type.BLOCK) {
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
    }
}
