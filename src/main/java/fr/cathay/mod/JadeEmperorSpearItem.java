package fr.cathay.mod;
 
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class JadeEmperorSpearItem extends SwordItem {
    public JadeEmperorSpearItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        
        if (!level.isClientSide()) {
            ManaData manaData = player.getData(CathayMod.MANA);
            // Vérification du palier requis : Première étape (1000+)
            if (manaData.maxMana() < 1000) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.cathaymod.insufficient_tier", "Première étape"), true);
                return InteractionResultHolder.fail(itemstack);
            }

            // Restriction : Race Dragon OU Classe Épéiste
            if (manaData.race() != ManaData.Race.DRAGON && manaData.playerClass() != ManaData.PlayerClass.SWORDSMAN) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("Cette arme nécessite d'être un Dragon ou un Épéiste !"), true);
                return InteractionResultHolder.fail(itemstack);
            }

            // Zone d'effet de 32 blocs autour du joueur
            AABB area = player.getBoundingBox().inflate(32.0D);
            List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, area, 
                entity -> entity != player && !entity.isAlliedTo(player));

            if (level instanceof ServerLevel serverLevel) {
                for (LivingEntity entity : entities) {
                    // Immobilisation : Lenteur standard
                    // Un amplificateur de 6 (Lenteur VII) réduit la vitesse de 105% (7 * 15%)
                    entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 6, false, false, true));

                    // Particules vertes (HAPPY_VILLAGER est vert par défaut)
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, 
                        entity.getX(), entity.getY() + entity.getBbHeight() / 2.0, entity.getZ(), 
                        20, 0.5, 0.5, 0.5, 0.1);
                }
            }

            // Cooldown de 1 minute (1200 ticks)
            player.getCooldowns().addCooldown(this, 1200);
        }

        return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
    }
    
    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
