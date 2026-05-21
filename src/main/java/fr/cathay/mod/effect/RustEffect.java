package fr.cathay.mod.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class RustEffect extends MobEffect {
    public RustEffect() {
        super(MobEffectCategory.HARMFUL, 0x4A3B2F);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, 
                entity.getX(), entity.getY() + entity.getBbHeight() / 2.0D, entity.getZ(), 
                2, 0.3D, 0.3D, 0.3D, 0.02D);
            serverLevel.sendParticles(ParticleTypes.SQUID_INK, 
                entity.getX(), entity.getY() + entity.getBbHeight() / 2.0D, entity.getZ(), 
                1, 0.2D, 0.2D, 0.2D, 0.01D);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        // Appliquer l'effet tous les 5 ticks pour ne pas surcharger de particules
        return duration % 5 == 0;
    }
}
