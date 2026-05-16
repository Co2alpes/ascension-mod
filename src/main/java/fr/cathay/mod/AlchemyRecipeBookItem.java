package fr.cathay.mod;

import fr.cathay.mod.client.gui.screen.AlchemyRecipeBookScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class AlchemyRecipeBookItem extends Item {
    public AlchemyRecipeBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        if (level.isClientSide) {
            openScreen();
        }
        return InteractionResultHolder.success(itemstack);
    }

    private void openScreen() {
        Minecraft.getInstance().setScreen(new AlchemyRecipeBookScreen(Component.translatable("item.cathaymod.alchemy_recipe_book")));
    }
}
