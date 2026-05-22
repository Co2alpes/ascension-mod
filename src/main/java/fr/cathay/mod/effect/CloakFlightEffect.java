package fr.cathay.mod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Effet représentant le vol de la Cape de Lévitation
 * Cet effet est uniquement utilisé pour l'interface et ne fait rien par lui-même
 * Le véritable vol est géré par la Cape de Lévitation directement
 */
public class CloakFlightEffect extends MobEffect {
    public CloakFlightEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x87CEEB); // Couleur bleu ciel
    }
}
