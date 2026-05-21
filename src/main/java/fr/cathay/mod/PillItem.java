package fr.cathay.mod;
 
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.network.SyncManaPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.BiConsumer;

public class PillItem extends Item {
    private final BiConsumer<Player, ItemStack> effect;
    private final String descriptionKey;

    public PillItem(Properties properties, String descriptionKey, BiConsumer<Player, ItemStack> effect) {
        super(properties);
        this.descriptionKey = descriptionKey;
        this.effect = effect;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        
        if (!level.isClientSide()) {
            effect.accept(player, itemstack);
            
            // Jouer un son de consommation
            level.playSound(null, player.getX(), player.getY(), player.getZ(), 
                    net.minecraft.sounds.SoundEvents.PLAYER_BURP, net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
            
            // Effets visuels
            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, 
                        player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
            }

            if (!player.getAbilities().instabuild) {
                itemstack.shrink(1);
            }
            
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(player.getData(CathayMod.MANA)));
            }
        }
        
        return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
    }

    public static void manaEffect(Player player, ItemStack stack) {
        ManaData data = player.getData(CathayMod.MANA);
        player.setData(CathayMod.MANA, data.add(50.0f));
        player.displayClientMessage(Component.literal("§bLa Pilule de Mana restaure votre énergie !"), true);
    }

    public static void cultivationEffect(Player player, ItemStack stack) {
        ManaData data = player.getData(CathayMod.MANA);
        ManaData newData = data.withMaxMana(data.maxMana() + 5.0f);
        player.setData(CathayMod.MANA, newData);
        player.displayClientMessage(Component.literal("§6La Pilule de Cultivation renforce vos fondations (+5 Max Mana) !"), true);
    }
}
