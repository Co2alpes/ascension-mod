package fr.cathay.mod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.ResourceLocation;
import fr.cathay.mod.CathayMod;

public class CombatFocusEffect extends MobEffect {
    public CombatFocusEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF4500); // Orange rouge
        
        // Ajouter les attributs de Force (+3 dégâts d'attaque)
        this.addAttributeModifier(Attributes.ATTACK_DAMAGE, 
                ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.combat_focus.attack_damage"), 
                3.0D, AttributeModifier.Operation.ADD_VALUE);
        
        // Ajouter les attributs de Vitesse (+20% vitesse de mouvement)
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, 
                ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.combat_focus.movement_speed"), 
                0.2D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        
        // Ajouter les attributs de Renforcement (+4 Armure, +2 Dureté)
        this.addAttributeModifier(Attributes.ARMOR, 
                ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.combat_focus.armor"), 
                4.0D, AttributeModifier.Operation.ADD_VALUE);
        this.addAttributeModifier(Attributes.ARMOR_TOUGHNESS, 
                ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.combat_focus.armor_toughness"), 
                2.0D, AttributeModifier.Operation.ADD_VALUE);
    }
}
