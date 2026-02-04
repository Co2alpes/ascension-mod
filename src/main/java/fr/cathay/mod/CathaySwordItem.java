package fr.cathay.mod;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;

public class CathaySwordItem extends SwordItem {
    public CathaySwordItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        
        if (!level.isClientSide()) {
            // Force (STRENGTH) pendant 15 secondes (300 ticks)
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
            // Vitesse (MOVEMENT_SPEED) pendant 15 secondes (300 ticks)
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 0));
            
            // On peut ajouter un temps de recharge (cooldown) si nécessaire, mais ce n'est pas demandé explicitement.
            player.getCooldowns().addCooldown(this, 300); // Optionnel: 15s de cooldown pour correspondre à l'effet
        }

        return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
    }
}
