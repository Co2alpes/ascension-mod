package fr.cathay.mod.network;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FlyingSwordAttackPacket() implements CustomPacketPayload {
    public static final Type<FlyingSwordAttackPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "flying_sword_attack"));

    public static final StreamCodec<FriendlyByteBuf, FlyingSwordAttackPacket> STREAM_CODEC = StreamCodec.unit(new FlyingSwordAttackPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            SkillData skillData = player.getData(CathayMod.SKILLS);

            if (skillData.isFlyingSwordActive()) {
                performAttack(player);
            }
        });
    }

    private void performAttack(ServerPlayer player) {
        double range = 25.0; // Augmentation de la portée à 25 blocs
        Vec3 eyePos = player.getEyePosition();
        Vec3 viewVector = player.getViewVector(1.0F);
        Vec3 endPos = eyePos.add(viewVector.x * range, viewVector.y * range, viewVector.z * range);

        EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(
                player.level(),
                player,
                eyePos,
                endPos,
                player.getBoundingBox().expandTowards(viewVector.scale(range)).inflate(1.0D),
                entity -> entity instanceof LivingEntity && !entity.isSpectator() && entity.isPickable()
        );

        Vec3 strikePos = hitResult != null ? hitResult.getLocation() : endPos;

        if (player.level() instanceof ServerLevel serverLevel) {
            // Jouer un son d'attaque
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), 
                    net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.2F);
            
            // Notifier l'entité de l'épée volante pour déclencher l'animation
            for (net.minecraft.world.entity.Entity entity : serverLevel.getAllEntities()) {
                if (entity instanceof fr.cathay.mod.entity.FlyingSwordEntity fse && fse.getOwner() == player) {
                    fse.triggerAttack(strikePos);
                    break;
                }
            }

            // Visual effect of the sword striking
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, 
                    strikePos.x, strikePos.y, strikePos.z, 
                    1, 0.0, 0.0, 0.0, 0.0);
            
            // Critical particles along the line
            int particleCount = (int) (range / 2.0);
            for (int i = 1; i <= particleCount; i++) {
                Vec3 partPos = eyePos.add(viewVector.scale(i * 2.0));
                serverLevel.sendParticles(ParticleTypes.CRIT, partPos.x, partPos.y, partPos.z, 1, 0.1, 0.1, 0.1, 0.05);
            }
        }

        if (hitResult != null && hitResult.getEntity() instanceof LivingEntity target) {
            float damage = 12.0f; // Dégâts augmentés pour l'épée volante
            target.hurt(player.damageSources().magic(), damage);
            
            // Effet d'impact supplémentaire et AOE légère
            if (player.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ(), 15, 0.4, 0.4, 0.4, 0.1);
                
                // Dégâts de zone (3 blocs autour de la cible)
                serverLevel.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3.0D), 
                    e -> e != player && e != target && !e.isAlliedTo(player))
                    .forEach(e -> e.hurt(player.damageSources().magic(), 6.0f));
            }
        } else if (hitResult == null && player.level() instanceof ServerLevel serverLevel) {
             // Si on n'a pas touché d'entité, on peut quand même faire des dégâts de zone au point d'impact du raycast sur le décor
             serverLevel.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(strikePos.x - 2, strikePos.y - 2, strikePos.z - 2, strikePos.x + 2, strikePos.y + 2, strikePos.z + 2),
                 e -> e != player && !e.isAlliedTo(player))
                 .forEach(e -> e.hurt(player.damageSources().magic(), 6.0f));
        }
    }
}
