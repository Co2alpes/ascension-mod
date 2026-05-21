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

public class MetalSpikeEntity extends Projectile {
    private int lifeTime = 0;
    private static final int MAX_LIFE = 60;
    private float powerMultiplier = 1.0f;

    public MetalSpikeEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    public MetalSpikeEntity(Level level, LivingEntity owner) {
        this(CathayMod.METAL_SPIKE_ENTITY.get(), level);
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
            this.level().addParticle(ParticleTypes.CRIT,
                    this.getX(), this.getY(), this.getZ(),
                    0, 0, 0);
        }

        Vec3 movement = this.getDeltaMovement();
        Vec3 nextPos = this.position().add(movement);
        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult.getType() != HitResult.Type.MISS) {
            this.onHit(hitResult);
        }

        this.setPos(nextPos.x, nextPos.y, nextPos.z);
        this.checkInsideBlocks();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        
        if (target instanceof LivingEntity livingTarget && owner instanceof LivingEntity livingOwner) {
            // Ignorer l'armure : on utilise DamageSources.bypassArmor() si possible ou on simule
            // En 1.21, on peut utiliser des tags de dégâts ou simplement Magic qui ignore souvent une partie,
            // mais pour "ignorer l'armure" spécifiquement :
            float damage = 4.0f * this.powerMultiplier;
            livingTarget.hurt(this.damageSources().fellOutOfWorld(), damage);

            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight()/2, target.getZ(), 5, 0.2, 0.2, 0.2, 0);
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
