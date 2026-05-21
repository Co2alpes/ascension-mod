package fr.cathay.mod.inventory.menu;

import fr.cathay.mod.CathayMod;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

public class AlchemyFurnaceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public AlchemyFurnaceMenu(int id, Inventory playerInventory, FriendlyByteBuf buf) {
        this(id, playerInventory, new SimpleContainer(4), new SimpleContainerData(1));
    }

    public AlchemyFurnaceMenu(int id, Inventory playerInventory, Container container, ContainerData data) {
        super(CathayMod.ALCHEMY_FURNACE_MENU.get(), id);
        checkContainerSize(container, 4);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, 0, 53, 17)); // Input 1
        this.addSlot(new Slot(container, 1, 71, 17)); // Input 2
        this.addSlot(new Slot(container, 2, 89, 17)); // Input 3
        this.addSlot(new Slot(container, 3, 126, 35)); // Output

        // Player Inventory
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }

        // Player Hotbar
        for (int k = 0; k < 9; ++k) {
            this.addSlot(new Slot(playerInventory, k, 8 + k * 18, 142));
        }

        this.addDataSlots(data);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();

            // Si on clique sur le slot de sortie
            if (index == 3) {
                if (!this.moveItemStackTo(itemstack1, 4, 40, true)) {
                    return ItemStack.EMPTY;
                }
            }
            // Si on clique sur un slot d'entrée
            else if (index < 3) {
                if (!this.moveItemStackTo(itemstack1, 4, 40, true)) {
                    return ItemStack.EMPTY;
                }
            }
            // Si on clique depuis l'inventaire du joueur
            else {
                // Essaie de mettre dans les slots d'entrée
                if (!this.moveItemStackTo(itemstack1, 0, 3, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (itemstack1.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (itemstack1.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, itemstack1);
        }

        return itemstack;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    public boolean isValidRecipe() {
        return this.data.get(0) > 0;
    }
}
