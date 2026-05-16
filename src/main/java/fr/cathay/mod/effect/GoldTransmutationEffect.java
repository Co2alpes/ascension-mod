package fr.cathay.mod.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class GoldTransmutationEffect extends MobEffect {
    public GoldTransmutationEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFD700);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        // Immobilisation : On remet la vélocité à zéro
        entity.setDeltaMovement(Vec3.ZERO);
        
        // Dégâts : 8 HP par seconde. applyEffectTick est appelé selon shouldApplyEffectTickThisTick.
        // Si on l'appelle toutes les secondes (20 ticks), on inflige 8 dégâts.
        // Si on l'appelle toutes les 5 ticks (4 fois par seconde), on inflige 2 dégâts.
        entity.hurt(entity.damageSources().magic(), 2.0F);

        if (entity.level() instanceof ServerLevel serverLevel) {
            // Particules d'or (utilisation de GLOW et WAX_OFF pour simuler l'éclat de l'or)
            serverLevel.sendParticles(ParticleTypes.GLOW, 
                entity.getX(), entity.getY() + entity.getBbHeight() / 2.0D, entity.getZ(), 
                5, 0.4D, 0.5D, 0.4D, 0.05D);
            serverLevel.sendParticles(ParticleTypes.WAX_OFF, 
                entity.getX(), entity.getY() + entity.getBbHeight() / 2.0D, entity.getZ(), 
                3, 0.3D, 0.4D, 0.3D, 0.02D);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        // On applique toutes les 5 ticks (4 fois par seconde)
        return duration % 5 == 0;
    }
}
