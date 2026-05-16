package fr.cathay.mod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.ResourceLocation;
import fr.cathay.mod.CathayMod;

public class LeadSkinEffect extends MobEffect {
    public LeadSkinEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x778899); // Gris ardoise/métallique
        
        // Rend le joueur lent : -50% de vitesse de déplacement
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, 
            ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.lead_skin.movement_speed"), 
            -0.5D, 
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            
        // Rend le joueur résistant : +10 points d'armure
        this.addAttributeModifier(Attributes.ARMOR, 
            ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.lead_skin.armor"), 
            10.0D, 
            AttributeModifier.Operation.ADD_VALUE);
            
        // Rend le joueur résistant : +5 points de robustesse d'armure (armor toughness)
        this.addAttributeModifier(Attributes.ARMOR_TOUGHNESS, 
            ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.lead_skin.toughness"), 
            5.0D, 
            AttributeModifier.Operation.ADD_VALUE);
            
        // Résistance au recul : +1.0 (immunité totale au recul)
        this.addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, 
            ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.lead_skin.knockback_resistance"), 
            1.0D, 
            AttributeModifier.Operation.ADD_VALUE);
    }
}
