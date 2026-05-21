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

public class WitherGraspEntity extends Entity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(WitherGraspEntity.class, EntityDataSerializers.FLOAT);
    private static final int MAX_LIFE = 200; // 10 secondes - ultime puissant
    private int lifeTime = 0;
    private int effectTickCounter = 0;
    private UUID ownerUUID = null;

    public WitherGraspEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public WitherGraspEntity(Level level, Vec3 position, float radius, LivingEntity owner) {
        this(CathayMod.WITHER_GRASP_ENTITY.get(), level);
        this.setPos(position.x, position.y, position.z);
        this.entityData.set(RADIUS, radius);
        if (owner != null) {
            this.ownerUUID = owner.getUUID();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 20.0f); // Zone massive pour un ultime
    }

    public float getRadius() {
        return this.entityData.get(RADIUS);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTime++;
        effectTickCounter++;

        if (lifeTime > MAX_LIFE) {
            this.discard();
            return;
        }

        float radius = getRadius();
        Vec3 center = this.position();

        if (this.level() instanceof ServerLevel serverLevel) {
            // Particules sombres massives au sol (beaucoup plus pour une zone immense)
            if (lifeTime % 2 == 0) {
                for (int i = 0; i < 80; i++) { // 4x plus de particules
                    double offsetX = (this.random.nextDouble() - 0.5) * radius * 2;
                    double offsetZ = (this.random.nextDouble() - 0.5) * radius * 2;

                    // Fumée sombre
                    serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        center.x + offsetX, center.y + 0.1, center.z + offsetZ,
                        2, 0.2, 0.1, 0.2, 0.02);

                    // Particules de wither
                    serverLevel.sendParticles(ParticleTypes.SMOKE,
                        center.x + offsetX, center.y + 0.1, center.z + offsetZ,
                        2, 0.2, 0.3, 0.2, 0.03);
                }
            }

            // Particules de wither montantes massives
            if (lifeTime % 3 == 0) {
                for (int i = 0; i < 40; i++) { // 4x plus
                    double offsetX = (this.random.nextDouble() - 0.5) * radius * 2;
                    double offsetZ = (this.random.nextDouble() - 0.5) * radius * 2;
                    serverLevel.sendParticles(ParticleTypes.SMOKE,
                        center.x + offsetX, center.y, center.z + offsetZ,
                        2, 0, 0.8, 0, 0.08);
                }
            }

            // Âmes sombres (particules soul)
            if (lifeTime % 5 == 0) {
                for (int i = 0; i < 30; i++) {
                    double offsetX = (this.random.nextDouble() - 0.5) * radius * 2;
                    double offsetZ = (this.random.nextDouble() - 0.5) * radius * 2;
                    serverLevel.sendParticles(ParticleTypes.SOUL,
                        center.x + offsetX, center.y + 0.5, center.z + offsetZ,
                        1, 0.1, 0.5, 0.1, 0.02);
                }
            }

            // Mains spectrales attrapant les mobs - effet chaque tick
            List<LivingEntity> nearbyEntities = serverLevel.getEntitiesOfClass(LivingEntity.class,
                new AABB(center.add(-radius, -2, -radius), center.add(radius, 5, radius)),
                e -> e.isAlive() && (ownerUUID == null || !e.getUUID().equals(ownerUUID)));

            // Pour chaque mob, créer des "mains" qui l'attrapent
            for (LivingEntity entity : nearbyEntities) {
                if (lifeTime % 5 == 0) { // Mains apparaissent toutes les 5 ticks
                    // Créer 3-5 "doigts" de mains sortant du sol vers le mob
                    int fingerCount = 3 + this.random.nextInt(3);
                    for (int finger = 0; finger < fingerCount; finger++) {
                        double angleOffset = (finger / (double) fingerCount) * Math.PI * 2;
                        double handRadius = 0.8;
                        double handX = entity.getX() + Math.cos(angleOffset) * handRadius;
                        double handZ = entity.getZ() + Math.sin(angleOffset) * handRadius;

                        // Chaîne de particules formant un "doigt" montant du sol
                        for (int i = 0; i < 8; i++) {
                            double heightProgress = i / 8.0;
                            double currentY = entity.getY() + (entity.getBbHeight() * heightProgress);

                            // Particules de fumée noire formant le doigt
                            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                                handX, currentY, handZ,
                                2, 0.05, 0.05, 0.05, 0.01);

                            // Particules d'âme pour l'effet spectral
                            if (i % 2 == 0) {
                                serverLevel.sendParticles(ParticleTypes.SCULK_SOUL,
                                    handX, currentY, handZ,
                                    1, 0.03, 0.03, 0.03, 0.02);
                            }
                        }
                    }

                    // Particules au point d'agrippage (autour du mob)
                    serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                        10, 0.3, 0.3, 0.3, 0.02);

                    // Son de grattement/agrippement
                    if (this.random.nextInt(3) == 0) {
                        serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                            SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.5f, 0.8f);
                    }
                }
            }

            // Effets toutes les 20 ticks (1 seconde) - dégâts et effets d'ultime
            if (effectTickCounter >= 20) {
                effectTickCounter = 0;

                for (LivingEntity entity : nearbyEntities) {
                    // Effet Wither IV - ultime très puissant
                    entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 3, false, true, true));

                    // Ralentissement III - presque immobile
                    entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, true, true));

                    // Faiblesse III - désarme les ennemis
                    entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 2, false, true, true));

                    // Ténèbres - les victimes ne voient rien dans les serres
                    entity.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, true, true));

                    // Dégâts directs massifs (6 HP par seconde)
                    entity.hurt(serverLevel.damageSources().wither(), 6.0f);

                    // Particules massives sur l'entité
                    serverLevel.sendParticles(ParticleTypes.SMOKE,
                        entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                        15, 0.5, 0.5, 0.5, 0.08);

                    serverLevel.sendParticles(ParticleTypes.SOUL,
                        entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                        8, 0.3, 0.3, 0.3, 0.05);
                }
            }

            // Son d'ambiance sinistre
            if (lifeTime % 40 == 0) {
                serverLevel.playSound(null, center.x, center.y, center.z,
                    SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 0.8f, 0.5f);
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
