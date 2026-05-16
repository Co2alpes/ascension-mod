package fr.cathay.mod;
 
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class CelestialDemonSwordItem extends SwordItem {
    public CelestialDemonSwordItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        
        if (!level.isClientSide()) {
            double range = 3.0;
            Vec3 eyePos = player.getEyePosition();
            Vec3 viewVector = player.getViewVector(1.0F);
            Vec3 endPos = eyePos.add(viewVector.x * range, viewVector.y * range, viewVector.z * range);
            
            EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(
                    level,
                    player,
                    eyePos,
                    endPos,
                    player.getBoundingBox().expandTowards(viewVector.scale(range)).inflate(1.0D),
                    entity -> entity instanceof LivingEntity && !entity.isSpectator() && entity.isPickable()
            );

            if (hitResult != null && hitResult.getEntity() instanceof LivingEntity target) {
                // Vérifier et consommer le mana (50 points)
                ManaData manaData = player.getData(CathayMod.MANA);
                float cost = 50.0f;

                if (manaData.mana() >= cost) {
                    // Vérification du palier requis : Première étape (1000+)
                    if (manaData.maxMana() < 1000) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.cathaymod.insufficient_tier", "Première étape"), true);
                        return InteractionResultHolder.fail(itemstack);
                    }

                    // Restriction : Classe Exorciste
                    if (manaData.playerClass() != ManaData.PlayerClass.EXORCIST) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.EXORCIST.getDisplayName()), true);
                        return InteractionResultHolder.fail(itemstack);
                    }

                    // Consommer le mana
                    ManaData newManaData = manaData.subtract(cost);
                    player.setData(CathayMod.MANA, newManaData);

                    // Synchroniser le mana avec le client
                    if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(serverPlayer, new fr.cathay.mod.network.SyncManaPacket(newManaData));
                    }

                    // Initialise l'enchaînement de 25 attaques (1 par tick pendant 25 ticks)
                    SkillData skillData = player.getData(CathayMod.SKILLS);
                    SkillData newSkillData = skillData.startCombo(target.getId(), 25);
                    player.setData(CathayMod.SKILLS, newSkillData);
                    
                    // On peut aussi ajouter un message
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal("Enchaînement du Démon Céleste !"), true);
                } else {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal("Pas assez de mana ! (50 requis)"), true);
                }
            }
        }

        return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        // Effet "Malédiction du Qi de la mort" : Wither + Faiblesse pendant 2 secondes (40 ticks)
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 1));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1));
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }
}
