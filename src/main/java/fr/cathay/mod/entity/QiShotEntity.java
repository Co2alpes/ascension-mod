package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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

import java.util.List;

public class QiShotEntity extends Projectile {
    private int lifeTime = 0;
    private static final int MAX_LIFE = 100;
    private static final int GUIDANCE_DELAY = 20; // 1 seconde avant le guidage
    private float powerMultiplier = 1.0f;

    public QiShotEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    public QiShotEntity(Level level, LivingEntity owner) {
        this(CathayMod.QI_SHOT_ENTITY.get(), level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getEyeY() - 0.2, owner.getZ());
        if (owner instanceof net.minecraft.world.entity.player.Player player) {
            ManaData manaData = player.getData(CathayMod.MANA);
            this.powerMultiplier = manaData.powerMultiplier();
        }
    }

    public void setPowerMultiplier(float multiplier) {
        this.powerMultiplier = multiplier;
    }

    public float getPowerMultiplier() {
        return this.powerMultiplier;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        lifeTime++;
        if (lifeTime > MAX_LIFE) {
            this.discard();
            return;
        }

        if (this.level().isClientSide) {
            for (int i = 0; i < 3; i++) {
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.2,
                        this.getY() + (this.random.nextDouble() - 0.5) * 0.2,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.2,
                        0, 0, 0);
            }
        }

        Vec3 movement = this.getDeltaMovement();
        
        // Guidage vers la cible la plus proche après un certain délai
        if (lifeTime > GUIDANCE_DELAY) {
            LivingEntity target = findNearestTarget();
            if (target != null) {
                Vec3 targetPos = target.position().add(0, target.getBbHeight() / 2.0, 0);
                Vec3 dirToTarget = targetPos.subtract(this.position()).normalize();
                double speed = movement.length();
                if (speed < 0.1) speed = 0.5;
                
                // Interpolation du mouvement vers la cible
                movement = movement.scale(0.8).add(dirToTarget.scale(0.2 * speed)).normalize().scale(speed);
            }
        }

        this.setDeltaMovement(movement);
        
        Vec3 nextPos = this.position().add(movement);
        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult.getType() != HitResult.Type.MISS) {
            this.onHit(hitResult);
        }

        this.setPos(nextPos.x, nextPos.y, nextPos.z);
        this.checkInsideBlocks();
    }

    private LivingEntity findNearestTarget() {
        List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(15.0),
                e -> e != this.getOwner() && e.isAlive() && !e.isAlliedTo(this.getOwner()));
        
        LivingEntity closest = null;
        double minDist = Double.MAX_VALUE;
        for (LivingEntity e : entities) {
            double dist = this.distanceToSqr(e);
            if (dist < minDist) {
                minDist = dist;
                closest = e;
            }
        }
        return closest;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        
        if (target instanceof LivingEntity livingTarget && owner instanceof LivingEntity livingOwner) {
            float damage = 8.0f * this.powerMultiplier;
            livingTarget.hurt(this.damageSources().indirectMagic(this, livingOwner), damage);
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + target.getBbHeight()/2, target.getZ(), 1, 0, 0, 0, 0);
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
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTime", this.lifeTime);
        tag.putFloat("PowerMultiplier", this.powerMultiplier);
    }
}
