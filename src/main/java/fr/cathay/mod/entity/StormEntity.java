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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public class StormEntity extends Entity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(StormEntity.class, EntityDataSerializers.FLOAT);
    private static final int MAX_LIFE = 200; // 10 secondes
    private int lifeTime = 0;
    private int damageTickCounter = 0;
    private UUID ownerUUID = null;

    public StormEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public StormEntity(Level level, Vec3 position, float radius, LivingEntity owner) {
        this(CathayMod.STORM_ENTITY.get(), level);
        this.setPos(position.x, position.y, position.z);
        this.entityData.set(RADIUS, radius);
        if (owner != null) {
            this.ownerUUID = owner.getUUID();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 5.0f);
    }

    public float getRadius() {
        return this.entityData.get(RADIUS);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTime++;
        damageTickCounter++;

        if (lifeTime > MAX_LIFE) {
            this.discard();
            return;
        }

        float radius = getRadius();
        Vec3 center = this.position();

        if (this.level() instanceof ServerLevel serverLevel) {
            // Effets visuels massifs chaque tick
            // Particules de pluie tombant du ciel (beaucoup plus pour la grande zone)
            for (int i = 0; i < 60; i++) {
                double offsetX = (this.random.nextDouble() - 0.5) * radius * 2;
                double offsetZ = (this.random.nextDouble() - 0.5) * radius * 2;
                double yPos = center.y + radius + 5;
                serverLevel.sendParticles(ParticleTypes.RAIN,
                    center.x + offsetX, yPos, center.z + offsetZ,
                    1, 0, -1.0, 0, 0.2);
            }

            // Éclairs aléatoires dans la zone (beaucoup plus fréquents) - utilise les vraies entités LightningBoltEntity
            // Créer 2-3 éclairs toutes les 10 ticks pour une tempête impressionnante
            if (lifeTime % 10 == 0) {
                int lightningCount = 2 + this.random.nextInt(2); // 2 ou 3 éclairs
                for (int i = 0; i < lightningCount; i++) {
                    double offsetX = (this.random.nextDouble() - 0.5) * radius * 2;
                    double offsetZ = (this.random.nextDouble() - 0.5) * radius * 2;

                    // L'éclair part des nuages (en haut) vers le sol
                    Vec3 cloudPos = new Vec3(center.x + offsetX, center.y + radius + 4, center.z + offsetZ);
                    Vec3 targetPos = new Vec3(center.x + offsetX, center.y, center.z + offsetZ);

                    // Créer une entité d'éclair comme Frappe d'Éclair
                    LightningBoltEntity lightningBolt = new LightningBoltEntity(
                        CathayMod.LIGHTNING_BOLT_ENTITY.get(),
                        serverLevel
                    );
                    lightningBolt.setPos(cloudPos.x, cloudPos.y, cloudPos.z);
                    lightningBolt.setTargetPosition(targetPos);
                    lightningBolt.setPowerMultiplier(0.5f); // Moins de dégâts pour la tempête
                    serverLevel.addFreshEntity(lightningBolt);

                    // Son d'éclair
                    if (this.random.nextInt(2) == 0) {
                        serverLevel.playSound(null, center.x + offsetX, center.y, center.z + offsetZ,
                            SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 0.7f, 0.8f + this.random.nextFloat() * 0.4f);
                    }
                }
            }

            // Nuages sombres au-dessus (utilise les particules de nuages de Minecraft)
            if (lifeTime % 2 == 0) {
                for (int i = 0; i < 40; i++) {
                    double offsetX = (this.random.nextDouble() - 0.5) * radius * 2.2;
                    double offsetZ = (this.random.nextDouble() - 0.5) * radius * 2.2;
                    // Particules de nuage blanc avec teinte sombre
                    serverLevel.sendParticles(ParticleTypes.CLOUD,
                        center.x + offsetX, center.y + radius + 4, center.z + offsetZ,
                        1, 0.3, 0.1, 0.3, 0.001);

                    // Ajouter de la fumée noire pour l'aspect orageux
                    if (this.random.nextInt(2) == 0) {
                        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                            center.x + offsetX, center.y + radius + 3, center.z + offsetZ,
                            1, 0.4, 0.1, 0.4, 0.005);
                    }
                }
            }

            // Vent (particules de fumée au sol)
            if (lifeTime % 3 == 0) {
                for (int i = 0; i < 20; i++) {
                    double offsetX = (this.random.nextDouble() - 0.5) * radius * 2;
                    double offsetZ = (this.random.nextDouble() - 0.5) * radius * 2;
                    serverLevel.sendParticles(ParticleTypes.POOF,
                        center.x + offsetX, center.y + 0.1, center.z + offsetZ,
                        1, this.random.nextDouble() - 0.5, 0, this.random.nextDouble() - 0.5, 0.1);
                }
            }

            // Dégâts et effets toutes les 20 ticks (1 seconde)
            if (damageTickCounter >= 20) {
                damageTickCounter = 0;

                List<LivingEntity> affectedEntities = serverLevel.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center.add(-radius, -radius, -radius), center.add(radius, radius, radius)),
                    e -> e.isAlive() && (ownerUUID == null || !e.getUUID().equals(ownerUUID)));

                for (LivingEntity entity : affectedEntities) {
                    // Ralentissement constant
                    entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false, true));

                    // Dégâts de foudre (1 coeur par seconde)
                    entity.hurt(serverLevel.damageSources().lightningBolt(), 2.0f);

                    // Particules sur l'entité
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                        5, 0.3, 0.3, 0.3, 0.05);
                }
            }

            // Son d'ambiance de tempête
            if (lifeTime % 40 == 0) {
                serverLevel.playSound(null, center.x, center.y, center.z,
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.5f, 0.7f);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.lifeTime = tag.getInt("LifeTime");
        this.entityData.set(RADIUS, tag.getFloat("Radius"));
        if (tag.hasUUID("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("LifeTime", this.lifeTime);
        tag.putFloat("Radius", getRadius());
        if (this.ownerUUID != null) {
            tag.putUUID("OwnerUUID", this.ownerUUID);
        }
    }
}
