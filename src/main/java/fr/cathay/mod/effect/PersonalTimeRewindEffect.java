package fr.cathay.mod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Effet de Retour dans le Passé (Personnel)
 * Sauvegarde la position et les PV du joueur
 * Consomme du mana par seconde
 * Restaure à cet état lors de la mort ou réactivation
 */
public class PersonalTimeRewindEffect extends MobEffect {
    public PersonalTimeRewindEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x00FFAA); // Couleur vert cyan (temps personnel)
    }
}
