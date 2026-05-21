package fr.cathay.mod;
 
import fr.cathay.mod.attachment.SkillData;
import fr.cathay.mod.network.SyncSkillsPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;

public class SkillBookItem extends Item {
    private final Holder<MobEffect> effect;

    public SkillBookItem(Holder<MobEffect> effect, Properties properties) {
        super(properties);
        this.effect = effect;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);

        if (!level.isClientSide()) {
            SkillData skills = player.getData(CathayMod.SKILLS);
            if (skills.hasSkill(effect.value())) {
                player.sendSystemMessage(Component.translatable("message.cathaymod.skill_already_learned", Component.translatable(effect.value().getDescriptionId())));
                return InteractionResultHolder.fail(itemstack);
            }

            String effectName = effect.value().getDescriptionId();
            
            SkillData newSkills = skills.learn(effect.value());
            player.setData(CathayMod.SKILLS, newSkills);
            
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkills));
                // Forcer une synchronisation supplémentaire pour être sûr
                PacketDistributor.sendToPlayer(serverPlayer, new fr.cathay.mod.network.SyncManaPacket(player.getData(CathayMod.MANA)));
            }
            
            player.sendSystemMessage(Component.translatable("message.cathaymod.skill_learned", Component.translatable(effectName)));

            // On consomme le livre
            if (!player.getAbilities().instabuild) {
                itemstack.shrink(1);
            }
        }

        return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
    }
}
