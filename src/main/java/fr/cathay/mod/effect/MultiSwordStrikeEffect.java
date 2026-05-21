package fr.cathay.mod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

public class MultiSwordStrikeEffect extends MobEffect {
    public MultiSwordStrikeEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF0000);
    }
}
