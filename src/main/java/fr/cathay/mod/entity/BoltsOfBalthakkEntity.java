package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import net.minecraft.core.particles.DustParticleOptions;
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
import org.joml.Vector3f;

public class BoltsOfBalthakkEntity extends Projectile {
    private int lifeTime = 0;
    private static final int MAX_LIFE = 80;
    private float powerMultiplier = 1.0f;

    // Couleurs violette/rouge pour les particules - TAILLES MASSIVES pour effet rayon
    private static final DustParticleOptions PURPLE_DUST = new DustParticleOptions(new Vector3f(0.6f, 0.2f, 0.8f), 2.5f);
    private static final DustParticleOptions RED_DUST = new DustParticleOptions(new Vector3f(0.9f, 0.1f, 0.3f), 2.5f);
    private static final DustParticleOptions PURPLE_CORE = new DustParticleOptions(new Vector3f(0.8f, 0.3f, 1.0f), 3.0f);
    private static final DustParticleOptions RED_CORE = new DustParticleOptions(new Vector3f(1.0f, 0.2f, 0.5f), 3.0f);

    public BoltsOfBalthakkEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    public BoltsOfBalthakkEntity(Level level, LivingEntity owner) {
        this(CathayMod.BOLTS_OF_BALTHAKK_ENTITY.get(), level);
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

        // ÉNORME quantité de particules violettes/rouges
        if (this.level().isClientSide) {
            // Cœur massif du rayon - particules géantes au centre
            for (int i = 0; i < 8; i++) {
                DustParticleOptions coreColor = this.random.nextBoolean() ? PURPLE_CORE : RED_CORE;
                this.level().addParticle(coreColor,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.15,
                        this.getY() + (this.random.nextDouble() - 0.5) * 0.15,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.15,
                        0, 0, 0);
            }

            // Couche externe du rayon - cercle de particules
            for (int i = 0; i < 16; i++) {
                DustParticleOptions outerColor = this.random.nextBoolean() ? PURPLE_DUST : RED_DUST;
                double angle = (i / 16.0) * Math.PI * 2;
                double radius = 0.5;
                double offsetX = Math.cos(angle) * radius;
                double offsetZ = Math.sin(angle) * radius;

                this.level().addParticle(outerColor,
                        this.getX() + offsetX,
                        this.getY() + (this.random.nextDouble() - 0.5) * 0.3,
                        this.getZ() + offsetZ,
                        0, 0, 0);
            }

            // Traînée massive de particules violettes mystiques
            Vec3 motion = this.getDeltaMovement().normalize().scale(-0.4);
            for (int i = 0; i < 10; i++) {
                double trailDist = i * 0.2;
                DustParticleOptions trailColor = this.random.nextBoolean() ? PURPLE_DUST : RED_DUST;
                this.level().addParticle(trailColor,
                        this.getX() + motion.x * trailDist + (this.random.nextDouble() - 0.5) * 0.3,
                        this.getY() + motion.y * trailDist + (this.random.nextDouble() - 0.5) * 0.3,
                        this.getZ() + motion.z * trailDist + (this.random.nextDouble() - 0.5) * 0.3,
                        0, 0, 0);
            }

            // Particules mystiques WITCH en abondance
            for (int i = 0; i < 5; i++) {
                this.level().addParticle(ParticleTypes.WITCH,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.4,
                        this.getY() + (this.random.nextDouble() - 0.5) * 0.4,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.4,
                        0, 0, 0);
            }

            // Étincelles enchantées
            for (int i = 0; i < 3; i++) {
                this.level().addParticle(ParticleTypes.ENCHANT,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.6,
                        this.getY() + (this.random.nextDouble() - 0.5) * 0.6,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.6,
                        0, 0.15, 0);
            }

            // Portail violet pour effet mystique
            if (this.random.nextInt(2) == 0) {
                for (int i = 0; i < 3; i++) {
                    this.level().addParticle(ParticleTypes.PORTAL,
                            this.getX() + (this.random.nextDouble() - 0.5) * 0.5,
                            this.getY() + (this.random.nextDouble() - 0.5) * 0.5,
                            this.getZ() + (this.random.nextDouble() - 0.5) * 0.5,
                            (this.random.nextDouble() - 0.5) * 0.3,
                            (this.random.nextDouble() - 0.5) * 0.3,
                            (this.random.nextDouble() - 0.5) * 0.3);
                }
            }
        }

        Vec3 movement = this.getDeltaMovement();
        this.setDeltaMovement(movement);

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
            float damage = 6.0f * this.powerMultiplier;
            livingTarget.hurt(this.damageSources().indirectMagic(this, livingOwner), damage);

            // Explosion d'impact MASSIVE violette/rouge
            if (this.level() instanceof ServerLevel serverLevel) {
                // Explosion centrale de particules géantes
                for (int i = 0; i < 40; i++) {
                    DustParticleOptions color = this.random.nextBoolean() ? PURPLE_CORE : RED_CORE;
                    double offsetX = (this.random.nextDouble() - 0.5) * 1.5;
                    double offsetY = (this.random.nextDouble() - 0.5) * 1.5;
                    double offsetZ = (this.random.nextDouble() - 0.5) * 1.5;

                    serverLevel.sendParticles(color,
                            target.getX() + offsetX,
                            target.getY() + target.getBbHeight() / 2 + offsetY,
                            target.getZ() + offsetZ,
                            1, offsetX * 0.3, offsetY * 0.3, offsetZ * 0.3, 0.1);
                }

                // Anneau d'explosion
                for (int i = 0; i < 30; i++) {
                    double angle = (i / 30.0) * Math.PI * 2;
                    double radius = 1.5;
                    DustParticleOptions color = this.random.nextBoolean() ? PURPLE_DUST : RED_DUST;

                    serverLevel.sendParticles(color,
                            target.getX() + Math.cos(angle) * radius,
                            target.getY() + target.getBbHeight() / 2,
                            target.getZ() + Math.sin(angle) * radius,
                            2, 0, 0.1, 0, 0.05);
                }

                // Particules mystiques en spirale
                serverLevel.sendParticles(ParticleTypes.WITCH,
                        target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                        30, 0.8, 0.8, 0.8, 0.15);

                // Flash enchanteur
                serverLevel.sendParticles(ParticleTypes.ENCHANT,
                        target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                        20, 0.5, 0.5, 0.5, 0.2);

                // Étincelles violettes électriques
                serverLevel.sendParticles(ParticleTypes.PORTAL,
                        target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                        15, 0.4, 0.4, 0.4, 0.3);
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
