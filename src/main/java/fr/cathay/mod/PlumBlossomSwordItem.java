package fr.cathay.mod;
 
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class PlumBlossomSwordItem extends SwordItem {
    public PlumBlossomSwordItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        
        if (!level.isClientSide()) {
            ManaData manaData = player.getData(CathayMod.MANA);
            // Vérification du palier requis : Deuxième étape (500+)
            if (manaData.maxMana() < 500) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.cathaymod.insufficient_tier", "Deuxième étape"), true);
                return InteractionResultHolder.fail(itemstack);
            }

            // Restriction : Classe Artiste martial
            if (manaData.playerClass() != ManaData.PlayerClass.MARTIAL_ARTIST) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.MARTIAL_ARTIST.getDisplayName()), true);
                return InteractionResultHolder.fail(itemstack);
            }

            SkillData skillData = player.getData(CathayMod.SKILLS);
            
            // Activer la zone (10 secondes = 200 ticks)
            SkillData newSkillData = skillData.startPlumBlossom(200);
            player.setData(CathayMod.SKILLS, newSkillData);

            // Cooldown de 2 minutes (2400 ticks)
            player.getCooldowns().addCooldown(this, 2400);
            
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("Zone des fleurs de Pruniers activée !"), true);
        }

        return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
    }
    
    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
