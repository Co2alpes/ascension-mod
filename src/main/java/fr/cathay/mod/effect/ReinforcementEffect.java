package fr.cathay.mod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.ResourceLocation;
import fr.cathay.mod.CathayMod;

public class ReinforcementEffect extends MobEffect {
    public ReinforcementEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFFF00);
        // Ajout d'un bonus d'armure et de résistance aux dégâts via les attributs si nécessaire, 
        // ou on peut simplement utiliser l'effet pour donner Résistance de Minecraft lors de l'activation.
        // Pour faire simple et efficace, on va ajouter de l'armure.
        this.addAttributeModifier(Attributes.ARMOR, ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.reinforcement.armor"), 4.0D, AttributeModifier.Operation.ADD_VALUE);
        this.addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "effect.reinforcement.toughness"), 2.0D, AttributeModifier.Operation.ADD_VALUE);
    }
}
