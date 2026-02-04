package fr.cathay.mod.entity;

import fr.cathay.mod.CathayMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import java.util.Optional;
import java.util.UUID;

public class FlyingSwordEntity extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID = SynchedEntityData.defineId(FlyingSwordEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<net.minecraft.world.phys.Vec3> ATTACK_TARGET = SynchedEntityData.defineId(FlyingSwordEntity.class, CathayMod.VEC3_SERIALIZER.get());
    private static final EntityDataAccessor<Integer> ATTACK_TICKS = SynchedEntityData.defineId(FlyingSwordEntity.class, EntityDataSerializers.INT);

    public FlyingSwordEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public FlyingSwordEntity(Level level, Player owner) {
        this(CathayMod.FLYING_SWORD_ENTITY.get(), level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getY() + 1.5, owner.getZ());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(ATTACK_TARGET, net.minecraft.world.phys.Vec3.ZERO);
        builder.define(ATTACK_TICKS, 0);
    }

    public void setOwner(Player player) {
        this.entityData.set(OWNER_UUID, Optional.of(player.getUUID()));
    }

    public Player getOwner() {
        return this.entityData.get(OWNER_UUID).map(uuid -> this.level().getPlayerByUUID(uuid)).orElse(null);
    }

    public void triggerAttack(net.minecraft.world.phys.Vec3 target) {
        this.entityData.set(ATTACK_TARGET, target);
        this.entityData.set(ATTACK_TICKS, 15);
    }

    @Override
    public void tick() {
        super.tick();

        Player owner = getOwner();
        if (owner == null || !owner.isAlive() || !owner.getData(CathayMod.SKILLS).isFlyingSwordActive()) {
            if (!this.level().isClientSide) {
                this.discard();
            }
            return;
        }

        int attackTicks = this.entityData.get(ATTACK_TICKS);
        if (attackTicks > 0) {
            this.entityData.set(ATTACK_TICKS, attackTicks - 1);
        }

        if (this.level().isClientSide) {
            updateRotationAndPosition(owner);
            
            // Ajouter des particules de traînée si l'épée attaque
            if (this.entityData.get(ATTACK_TICKS) > 0) {
                this.level().addParticle(net.minecraft.core.particles.ParticleTypes.CRIT, 
                        this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            }
        } else {
            // Sur le serveur, on suit grossièrement pour la synchronisation initiale
            this.setPos(owner.getX(), owner.getY() + 1.5, owner.getZ());
        }
    }

    private void updateRotationAndPosition(Player owner) {
        int attackTicks = this.entityData.get(ATTACK_TICKS);
        net.minecraft.world.phys.Vec3 targetPos;

        if (attackTicks > 0) {
            net.minecraft.world.phys.Vec3 attackTarget = this.entityData.get(ATTACK_TARGET);
            float progress = (15 - attackTicks) / 15f;
            
            // L'attaque part de la position des yeux du joueur
            net.minecraft.world.phys.Vec3 startPos = owner.getEyePosition();
            
            // Calculer la position actuelle de l'épée
            float lerp = progress < 0.5f ? progress * 2 : (1 - progress) * 2;
            targetPos = startPos.add(attackTarget.subtract(startPos).scale(lerp));
            
            // Calculer la direction du mouvement pour l'orientation
            // Si progress < 0.5, elle va vers la cible, sinon elle revient
            net.minecraft.world.phys.Vec3 dir;
            if (progress < 0.5f) {
                dir = attackTarget.subtract(startPos).normalize();
            } else {
                dir = startPos.subtract(attackTarget).normalize();
            }
            
            this.setYRot((float) (Math.atan2(dir.z, dir.x) * 180.0 / Math.PI) - 90F);
            this.setXRot((float) (Math.asin(-dir.y) * 180.0 / Math.PI));
        } else {
            // Quand elle n'attaque pas, elle suit simplement le joueur (invisible)
            targetPos = owner.position().add(0, 1.5, 0);
            this.setYRot(owner.getYRot());
            this.setXRot(owner.getXRot());
        }

        // Sur le client, on téléporte l'entité à sa position calculée pour éviter les saccades de lerp du moteur
        this.setPos(targetPos.x, targetPos.y, targetPos.z);
        this.xo = targetPos.x;
        this.yo = targetPos.y;
        this.zo = targetPos.z;
        this.xOld = targetPos.x;
        this.yOld = targetPos.y;
        this.zOld = targetPos.z;
    }

    public boolean shouldBeVisible() {
        // L'épée n'est visible QUE si elle est en train d'attaquer
        return this.entityData.get(ATTACK_TICKS) > 0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.entityData.set(OWNER_UUID, Optional.of(tag.getUUID("Owner")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        this.entityData.get(OWNER_UUID).ifPresent(uuid -> tag.putUUID("Owner", uuid));
    }
}
