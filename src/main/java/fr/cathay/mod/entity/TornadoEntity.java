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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public class TornadoEntity extends Entity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(TornadoEntity.class, EntityDataSerializers.FLOAT);
    private static final int MAX_LIFE = 140; // 7 secondes
    private int lifeTime = 0;
    private int damageTickCounter = 0;
    private UUID ownerUUID = null;
    private float rotationAngle = 0;

    public TornadoEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public TornadoEntity(Level level, Vec3 position, float radius, float height, LivingEntity owner) {
        this(CathayMod.TORNADO_ENTITY.get(), level);
        this.setPos(position.x, position.y, position.z);
        this.entityData.set(RADIUS, radius);
        this.entityData.set(HEIGHT, height);
        if (owner != null) {
            this.ownerUUID = owner.getUUID();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 4.0f);
        builder.define(HEIGHT, 15.0f);
    }

    public float getRadius() {
        return this.entityData.get(RADIUS);
    }

    public float getHeight() {
        return this.entityData.get(HEIGHT);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTime++;
        damageTickCounter++;
        rotationAngle += 20.0f; // Rotation rapide

        if (lifeTime > MAX_LIFE) {
            this.discard();
            return;
        }

        float radius = getRadius();
        float height = getHeight();
        Vec3 center = this.position();

        if (this.level() instanceof ServerLevel serverLevel) {
            // Spirale de particules de vent (cloud + poof)
            for (int layer = 0; layer < 20; layer++) {
                double layerHeight = (layer / 20.0) * height;
                double layerRadius = radius * (1.0 - (layer / 20.0) * 0.3); // Tornade plus étroite vers le haut
                int particlesPerLayer = 15;

                for (int i = 0; i < particlesPerLayer; i++) {
                    double angle = (rotationAngle + (i / (double) particlesPerLayer) * 360 + layer * 18) * Math.PI / 180.0;
                    double offsetX = Math.cos(angle) * layerRadius;
                    double offsetZ = Math.sin(angle) * layerRadius;

                    // Particules de nuages gris pour la tornade
                    serverLevel.sendParticles(ParticleTypes.CLOUD,
                        center.x + offsetX, center.y + layerHeight, center.z + offsetZ,
                        2, 0.1, 0.1, 0.1, 0.02);

                    // Particules de vent (poof)
                    if (i % 2 == 0) {
                        serverLevel.sendParticles(ParticleTypes.POOF,
                            center.x + offsetX, center.y + layerHeight, center.z + offsetZ,
                            1, 0.1, 0.1, 0.1, 0.05);
                    }
                }
            }

            // Éclairs occasionnels dans la tornade
            if (lifeTime % 15 == 0) {
                double sparkHeight = this.random.nextDouble() * height;
                double sparkAngle = this.random.nextDouble() * Math.PI * 2;
                double sparkRadius = radius * 0.7;

                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    center.x + Math.cos(sparkAngle) * sparkRadius,
                    center.y + sparkHeight,
                    center.z + Math.sin(sparkAngle) * sparkRadius,
                    20, 0.3, 0.5, 0.3, 0.1);

                // Son d'éclair
                serverLevel.playSound(null, center.x, center.y + sparkHeight, center.z,
                    SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 0.5f, 1.2f);
            }

            // Débris et feuilles tourbillonnants
            if (lifeTime % 3 == 0) {
                for (int i = 0; i < 10; i++) {
                    double debrisAngle = this.random.nextDouble() * Math.PI * 2;
                    double debrisRadius = radius * this.random.nextDouble();
                    double debrisHeight = this.random.nextDouble() * height;

                    serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        center.x + Math.cos(debrisAngle) * debrisRadius,
                        center.y + debrisHeight,
                        center.z + Math.sin(debrisAngle) * debrisRadius,
                        1, 0.1, 0.2, 0.1, 0.03);
                }
            }

            // Effet d'aspiration et projection des entités
            List<LivingEntity> affectedEntities = serverLevel.getEntitiesOfClass(LivingEntity.class,
                new AABB(center.add(-radius, 0, -radius), center.add(radius, height, radius)),
                e -> e.isAlive() && (ownerUUID == null || !e.getUUID().equals(ownerUUID)));

            for (LivingEntity entity : affectedEntities) {
                Vec3 entityPos = entity.position();
                Vec3 toCenter = center.subtract(entityPos.x, entityPos.y, entityPos.z);
                double distance = Math.sqrt(toCenter.x * toCenter.x + toCenter.z * toCenter.z);

                if (distance < radius && distance > 0.5) {
                    // Force d'aspiration vers le centre
                    double pullStrength = 0.15 * (1.0 - distance / radius);
                    Vec3 pullDirection = toCenter.normalize();

                    // Force ascendante (soulève les mobs)
                    double liftForce = 0.3;

                    // Force de rotation autour du centre
                    double tangentAngle = Math.atan2(toCenter.z, toCenter.x) + Math.PI / 2;
                    double spinX = Math.cos(tangentAngle) * 0.2;
                    double spinZ = Math.sin(tangentAngle) * 0.2;

                    Vec3 totalForce = new Vec3(
                        pullDirection.x * pullStrength + spinX,
                        liftForce,
                        pullDirection.z * pullStrength + spinZ
                    );

                    entity.setDeltaMovement(entity.getDeltaMovement().add(totalForce));
                    entity.hurtMarked = true;
                }

                // Particules de vent autour des entités aspirées
                if (lifeTime % 2 == 0) {
                    serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                        entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                        3, 0.3, 0.3, 0.3, 0.1);
                }
            }

            // Dégâts et effets toutes les 20 ticks (1 seconde)
            if (damageTickCounter >= 20) {
                damageTickCounter = 0;

                for (LivingEntity entity : affectedEntities) {
                    // Dégâts continus
                    entity.hurt(serverLevel.damageSources().lightningBolt(), 3.0f);

                    // Particules électriques sur la victime
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                        8, 0.3, 0.3, 0.3, 0.05);
                }
            }

            // Son d'ambiance de vent puissant
            if (lifeTime % 30 == 0) {
                serverLevel.playSound(null, center.x, center.y, center.z,
                    SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, 1.5f, 0.5f);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.lifeTime = tag.getInt("LifeTime");
        this.entityData.set(RADIUS, tag.getFloat("Radius"));
        this.entityData.set(HEIGHT, tag.getFloat("Height"));
        if (tag.hasUUID("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("LifeTime", this.lifeTime);
        tag.putFloat("Radius", getRadius());
        tag.putFloat("Height", getHeight());
        if (this.ownerUUID != null) {
            tag.putUUID("OwnerUUID", this.ownerUUID);
        }
    }
}
