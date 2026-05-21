package fr.cathay.mod.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class CloakOfFlamesEffect extends MobEffect {
    public CloakOfFlamesEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF4500); // Orange-Red color
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            // Emit flame particles around the entity
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                    5, 0.3, 0.5, 0.3, 0.05);
            
            // Also some smoke
            serverLevel.sendParticles(ParticleTypes.SMALL_FLAME,
                    entity.getX(), entity.getY() + entity.getBbHeight() / 2, entity.getZ(),
                    2, 0.2, 0.4, 0.2, 0.02);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0; // Every 5 ticks
    }
}
