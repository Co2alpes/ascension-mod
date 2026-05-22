package fr.cathay.mod.effect;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.entity.TimeRestorationZoneEntity;
import fr.cathay.mod.network.SyncManaPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Effet de Restauration Temporelle
 * Crée une zone qui peut restaurer les blocs à leur état initial
 */
public class TimeRestorationEffect extends MobEffect {
    private static final float MANA_COST = 50.0f;

    public TimeRestorationEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x00FF00); // Couleur verte (temps)
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        // Cet effet est géré par UseBoundSkillPacket avec un système de toggle
        // Ne rien faire ici
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration == 1; // S'applique uniquement au premier tick
    }
}
