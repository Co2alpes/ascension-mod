package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class CloneEntity extends PathfinderMob {
    private static final EntityDataAccessor<String> OWNER_NAME =
        SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> OWNER_HEALTH =
        SynchedEntityData.defineId(CloneEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUUID;
    private int lifeTime = 0;
    private static final int MAX_LIFE = 600; // 30 secondes
    private net.minecraft.resources.ResourceLocation pendingSkill = null;
    private LivingEntity pendingSkillTarget = null;

    public CloneEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public CloneEntity(Level level, Player owner) {
        this(CathayMod.CLONE_ENTITY.get(), level);
        this.ownerUUID = owner.getUUID();
        this.setPos(owner.getX(), owner.getY(), owner.getZ());
        this.entityData.set(OWNER_NAME, owner.getName().getString());
        this.entityData.set(OWNER_HEALTH, owner.getHealth());

        // Copier l'équipement du joueur
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            this.setItemSlot(slot, owner.getItemBySlot(slot).copy());
        }

        // Copier la rotation du joueur
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
        this.yBodyRot = owner.yBodyRot;
        this.yHeadRot = owner.yHeadRot;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_NAME, "");
        builder.define(OWNER_HEALTH, 20.0f);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.0D, 10.0F, 2.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));

        // Pas de targetSelector - le clone est purement passif et ne cible que via copyOwnerActions
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.3D)
            .add(Attributes.ATTACK_DAMAGE, 5.0D)
            .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level().isClientSide) {
            lifeTime++;

            // Disparition après 30 secondes
            if (lifeTime >= MAX_LIFE) {
                this.spawnDeathParticles();
                this.discard();
                return;
            }

            // Synchroniser avec le propriétaire
            Player owner = this.getOwner();
            if (owner != null) {
                this.entityData.set(OWNER_HEALTH, owner.getHealth());

                // Copier les sorts du propriétaire
                copyOwnerActions(owner);
            } else {
                // Si le propriétaire n'existe plus, disparaître
                this.discard();
            }
        }
    }

    private void copyOwnerActions(Player owner) {
        // Le clone est purement passif - il copie uniquement les sorts, pas les attaques au corps à corps

        // Exécuter le sort en attente si présent
        if (pendingSkill != null && pendingSkillTarget != null && this.level() instanceof ServerLevel serverLevel) {
            executeSkillCopy(serverLevel, pendingSkill, pendingSkillTarget);
            pendingSkill = null;
            pendingSkillTarget = null;
        }
    }

    // Méthode statique pour notifier tous les clones qu'un sort a été lancé
    public static void notifySkillUsed(Level level, UUID ownerUUID, net.minecraft.resources.ResourceLocation skillId, LivingEntity target) {
        if (level instanceof ServerLevel serverLevel) {
            for (CloneEntity clone : serverLevel.getEntitiesOfClass(CloneEntity.class,
                    new net.minecraft.world.phys.AABB(-3000000, -3000000, -3000000, 3000000, 3000000, 3000000))) {
                if (clone.ownerUUID != null && clone.ownerUUID.equals(ownerUUID)) {
                    clone.pendingSkill = skillId;
                    clone.pendingSkillTarget = target;
                }
            }
        }
    }

    private void executeSkillCopy(ServerLevel level, net.minecraft.resources.ResourceLocation skillId, LivingEntity target) {
        // Copier les sorts en fonction de leur type
        if (skillId.equals(fr.cathay.mod.CathayMod.QI_SHOT_EFFECT.getId())) {
            // Tir de Qi
            fr.cathay.mod.entity.QiShotEntity qiShot = new fr.cathay.mod.entity.QiShotEntity(level, this);
            net.minecraft.world.phys.Vec3 direction = target.position().subtract(this.position()).normalize();
            qiShot.shoot(direction.x, direction.y, direction.z, 1.5F, 0.0F);
            level.addFreshEntity(qiShot);
        } else if (skillId.equals(fr.cathay.mod.CathayMod.FIREBALL_EFFECT.getId())) {
            // Boule de feu
            fr.cathay.mod.entity.FireballEntity fireball = new fr.cathay.mod.entity.FireballEntity(level, this);
            net.minecraft.world.phys.Vec3 direction = target.position().subtract(this.position()).normalize();
            fireball.shoot(direction.x, direction.y, direction.z, 1.0F, 0.0F);
            level.addFreshEntity(fireball);
        } else if (skillId.equals(fr.cathay.mod.CathayMod.METAL_SPIKE_EFFECT.getId())) {
            // Éclat perforant
            fr.cathay.mod.entity.MetalSpikeEntity spike = new fr.cathay.mod.entity.MetalSpikeEntity(level, this);
            net.minecraft.world.phys.Vec3 direction = target.position().subtract(this.position()).normalize();
            spike.shoot(direction.x, direction.y, direction.z, 2.0F, 0.0F);
            level.addFreshEntity(spike);
        } else if (skillId.equals(fr.cathay.mod.CathayMod.BOLTS_OF_BALTHAKK_EFFECT.getId())) {
            // Bolts of Balthakk
            fr.cathay.mod.entity.BoltsOfBalthakkEntity bolt = new fr.cathay.mod.entity.BoltsOfBalthakkEntity(level, this);
            net.minecraft.world.phys.Vec3 direction = target.position().subtract(this.position()).normalize();
            bolt.shoot(direction.x, direction.y, direction.z, 1.2F, 0.0F);
            level.addFreshEntity(bolt);
        }
        // Ajouter d'autres sorts au besoin
    }

    private void spawnDeathParticles() {
        if (this.level() instanceof ServerLevel serverLevel) {
            for (int i = 0; i < 20; i++) {
                double offsetX = (this.random.nextDouble() - 0.5) * 0.5;
                double offsetY = this.random.nextDouble() * this.getBbHeight();
                double offsetZ = (this.random.nextDouble() - 0.5) * 0.5;

                serverLevel.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.POOF,
                    this.getX() + offsetX,
                    this.getY() + offsetY,
                    this.getZ() + offsetZ,
                    1, 0, 0, 0, 0);
            }
        }
    }

    public Player getOwner() {
        if (this.ownerUUID != null && this.level() instanceof ServerLevel serverLevel) {
            return serverLevel.getServer().getPlayerList().getPlayer(this.ownerUUID);
        }
        return null;
    }

    public String getOwnerName() {
        return this.entityData.get(OWNER_NAME);
    }

    public float getOwnerHealth() {
        return this.entityData.get(OWNER_HEALTH);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Le clone prend les dégâts à la place du propriétaire
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (this.ownerUUID != null) {
            compound.putUUID("OwnerUUID", this.ownerUUID);
        }
        compound.putInt("LifeTime", this.lifeTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.hasUUID("OwnerUUID")) {
            this.ownerUUID = compound.getUUID("OwnerUUID");
        }
        this.lifeTime = compound.getInt("LifeTime");
    }

    // Goal personnalisé pour suivre le propriétaire
    private static class FollowOwnerGoal extends Goal {
        private final CloneEntity clone;
        private final double speedModifier;
        private final float stopDistance;
        private final float startDistance;

        public FollowOwnerGoal(CloneEntity clone, double speedModifier, float startDistance, float stopDistance) {
            this.clone = clone;
            this.speedModifier = speedModifier;
            this.startDistance = startDistance;
            this.stopDistance = stopDistance;
        }

        @Override
        public boolean canUse() {
            Player owner = this.clone.getOwner();
            if (owner == null || owner.isSpectator()) {
                return false;
            }

            double distance = this.clone.distanceToSqr(owner);
            return distance > (double)(this.startDistance * this.startDistance);
        }

        @Override
        public boolean canContinueToUse() {
            Player owner = this.clone.getOwner();
            if (owner == null) {
                return false;
            }

            double distance = this.clone.distanceToSqr(owner);
            return distance > (double)(this.stopDistance * this.stopDistance);
        }

        @Override
        public void start() {
            Player owner = this.clone.getOwner();
            if (owner != null) {
                this.clone.getNavigation().moveTo(owner, this.speedModifier);
            }
        }

        @Override
        public void stop() {
            this.clone.getNavigation().stop();
        }

        @Override
        public void tick() {
            Player owner = this.clone.getOwner();
            if (owner != null) {
                this.clone.getLookControl().setLookAt(owner, 10.0F, (float)this.clone.getMaxHeadXRot());

                if (--this.clone.timeToRecalcPath <= 0) {
                    this.clone.timeToRecalcPath = 10;
                    this.clone.getNavigation().moveTo(owner, this.speedModifier);
                }
            }
        }
    }

    private int timeToRecalcPath;
}
