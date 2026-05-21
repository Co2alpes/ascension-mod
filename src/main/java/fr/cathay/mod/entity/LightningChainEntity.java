package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class LightningChainEntity extends Projectile {
    private static final EntityDataAccessor<Float> TARGET_X = SynchedEntityData.defineId(LightningChainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Y = SynchedEntityData.defineId(LightningChainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_Z = SynchedEntityData.defineId(LightningChainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CHAIN_COUNT = SynchedEntityData.defineId(LightningChainEntity.class, EntityDataSerializers.INT);

    private int lifeTime = 0;
    private static final int MAX_LIFE = 10; // Très court, juste pour l'effet visuel
    private float baseDamage = 4.0f;
    private UUID currentTargetUUID = null;
    private List<UUID> hitTargets = new ArrayList<>();
    private int maxChains = 5;
    private float chainRange = 8.0f;
    private boolean hasChained = false;

    public LightningChainEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    public LightningChainEntity(Level level, LivingEntity owner, LivingEntity target, int chainCount, List<UUID> alreadyHit, UUID originalOwnerUUID) {
        this(CathayMod.LIGHTNING_CHAIN_ENTITY.get(), level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getEyeY(), owner.getZ());

        if (target != null) {
            this.currentTargetUUID = target.getUUID();
            Vec3 targetPos = target.position().add(0, target.getBbHeight() / 2, 0);
            this.setTargetPosition(targetPos);
        }

        this.entityData.set(CHAIN_COUNT, chainCount);
        this.hitTargets.addAll(alreadyHit);

        // Ajouter le propriétaire original à la liste pour qu'il ne soit jamais touché
        if (originalOwnerUUID != null && !this.hitTargets.contains(originalOwnerUUID)) {
            this.hitTargets.add(originalOwnerUUID);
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

    public int getChainCount() {
        return this.entityData.get(CHAIN_COUNT);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TARGET_X, 0.0f);
        builder.define(TARGET_Y, 0.0f);
        builder.define(TARGET_Z, 0.0f);
        builder.define(CHAIN_COUNT, 0);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTime++;

        if (lifeTime > MAX_LIFE) {
            this.discard();
            return;
        }

        Vec3 targetPosition = getTargetPosition();
        if (!this.level().isClientSide && targetPosition != null && lifeTime == 2 && currentTargetUUID != null) {
            // Infliger les dégâts et créer la chaîne
            if (this.level() instanceof ServerLevel serverLevel) {
                Entity targetEntity = serverLevel.getEntity(currentTargetUUID);

                if (targetEntity instanceof LivingEntity target && target.isAlive()) {
                    // Calculer les dégâts (diminue à chaque saut)
                    int chainCount = getChainCount();
                    float damageMultiplier = 1.0f - (chainCount * 0.2f); // -20% par saut
                    float damage = baseDamage * Math.max(0.3f, damageMultiplier);

                    // Infliger les dégâts
                    target.hurt(serverLevel.damageSources().lightningBolt(), damage);

                    // Ajouter à la liste des cibles touchées
                    hitTargets.add(currentTargetUUID);

                    // Particules d'impact
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                        20, 0.3, 0.3, 0.3, 0.1);

                    // Son d'impact
                    serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8f, 1.0f + (chainCount * 0.2f));

                    // Chercher la prochaine cible pour la chaîne
                    if (!hasChained && chainCount < maxChains) {
                        LivingEntity nextTarget = findNextTarget(serverLevel, target);
                        if (nextTarget != null) {
                            hasChained = true;

                            // Créer la prochaine chaîne - passer l'UUID du propriétaire original
                            Entity originalOwner = this.getOwner();
                            UUID originalOwnerUUID = null;
                            if (chainCount == 0 && originalOwner != null) {
                                // Premier saut, on récupère l'UUID du propriétaire
                                originalOwnerUUID = originalOwner.getUUID();
                            } else {
                                // Les sauts suivants, l'UUID du propriétaire est déjà dans hitTargets
                                originalOwnerUUID = null;
                            }

                            LightningChainEntity nextChain = new LightningChainEntity(
                                serverLevel, target, nextTarget, chainCount + 1, hitTargets, originalOwnerUUID);
                            serverLevel.addFreshEntity(nextChain);

                            // Particules de connexion
                            Vec3 from = target.position().add(0, target.getBbHeight() / 2, 0);
                            Vec3 to = nextTarget.position().add(0, nextTarget.getBbHeight() / 2, 0);
                            Vec3 direction = to.subtract(from);
                            int particleCount = (int) (direction.length() * 3);

                            for (int i = 0; i < particleCount; i++) {
                                double progress = i / (double) particleCount;
                                Vec3 particlePos = from.add(direction.scale(progress));

                                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                    particlePos.x, particlePos.y, particlePos.z,
                                    1, 0.05, 0.05, 0.05, 0.02);
                            }
                        }
                    }
                }
            }
        }
    }

    private LivingEntity findNextTarget(ServerLevel level, LivingEntity currentTarget) {
        Vec3 currentPos = currentTarget.position();
        Entity owner = this.getOwner();

        List<LivingEntity> nearbyEntities = level.getEntitiesOfClass(LivingEntity.class,
            new AABB(currentPos.add(-chainRange, -chainRange, -chainRange),
                     currentPos.add(chainRange, chainRange, chainRange)),
            e -> e.isAlive()
                && e != owner
                && e != currentTarget
                && !hitTargets.contains(e.getUUID()));

        // Trouver la cible la plus proche
        LivingEntity closest = null;
        double closestDistance = chainRange;

        for (LivingEntity entity : nearbyEntities) {
            double distance = entity.distanceTo(currentTarget);
            if (distance < closestDistance) {
                closest = entity;
                closestDistance = distance;
            }
        }

        return closest;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lifeTime = tag.getInt("LifeTime");
        this.baseDamage = tag.getFloat("BaseDamage");
        if (tag.contains("TargetX")) {
            this.entityData.set(TARGET_X, tag.getFloat("TargetX"));
            this.entityData.set(TARGET_Y, tag.getFloat("TargetY"));
            this.entityData.set(TARGET_Z, tag.getFloat("TargetZ"));
        }
        this.entityData.set(CHAIN_COUNT, tag.getInt("ChainCount"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTime", this.lifeTime);
        tag.putFloat("BaseDamage", this.baseDamage);
        Vec3 targetPos = getTargetPosition();
        if (targetPos != null) {
            tag.putFloat("TargetX", (float) targetPos.x);
            tag.putFloat("TargetY", (float) targetPos.y);
            tag.putFloat("TargetZ", (float) targetPos.z);
        }
        tag.putInt("ChainCount", getChainCount());
    }
}
