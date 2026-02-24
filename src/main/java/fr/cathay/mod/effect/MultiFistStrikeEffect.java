package fr.cathay.mod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.ResourceLocation;
import fr.cathay.mod.CathayMod;

public class MultiFistStrikeEffect extends MobEffect {
    public MultiFistStrikeEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF8C00); // Dark Orange
        // Augmente les dégâts d'attaque de 5 pour compenser l'absence d'épée
        this.addAttributeModifier(Attributes.ATTACK_DAMAGE, 
                ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.multi_fist_strike.attack_damage"), 
                5.0D, AttributeModifier.Operation.ADD_VALUE);
    }
}
