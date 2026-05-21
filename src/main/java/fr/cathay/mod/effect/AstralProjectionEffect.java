package fr.cathay.mod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Effet de Projection Astrale
 * L'esprit du joueur se sépare de son corps pour explorer en mode fantôme
 */
public class AstralProjectionEffect extends MobEffect {
    public AstralProjectionEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x9B7FFF); // Couleur violette mystique
    }
}
