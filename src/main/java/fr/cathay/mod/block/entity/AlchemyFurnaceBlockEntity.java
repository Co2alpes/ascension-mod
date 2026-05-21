package fr.cathay.mod.block.entity;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.recipe.AlchemyRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import java.util.Optional;
import java.util.List;
import net.minecraft.world.item.crafting.Ingredient;
import fr.cathay.mod.inventory.menu.AlchemyFurnaceMenu;
import net.minecraft.world.item.Item;
import fr.cathay.mod.block.AlchemyFurnaceBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.Nullable;

public class AlchemyFurnaceBlockEntity extends BlockEntity implements MenuProvider, WorldlyContainer {
    private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY); // 3 inputs + 1 output
    private boolean isValidRecipe;

    protected final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> AlchemyFurnaceBlockEntity.this.isValidRecipe ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> AlchemyFurnaceBlockEntity.this.isValidRecipe = value != 0;
            }
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public AlchemyFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(CathayMod.ALCHEMY_FURNACE_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.cathaymod.alchemy_furnace");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new AlchemyFurnaceMenu(id, playerInventory, this, this.data);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, AlchemyFurnaceBlockEntity blockEntity) {
        boolean changed = false;

        if (!level.isClientSide) {
            boolean hadValidRecipe = blockEntity.isValidRecipe;
            blockEntity.isValidRecipe = blockEntity.canBurn();

            // Debug
            if (!blockEntity.items.get(0).isEmpty() || !blockEntity.items.get(1).isEmpty() || !blockEntity.items.get(2).isEmpty()) {
                CathayMod.LOGGER.info("AlchemyFurnace tick: isValidRecipe={}, items=[{}, {}, {}]",
                    blockEntity.isValidRecipe,
                    blockEntity.items.get(0).isEmpty() ? "empty" : blockEntity.items.get(0).getItem(),
                    blockEntity.items.get(1).isEmpty() ? "empty" : blockEntity.items.get(1).getItem(),
                    blockEntity.items.get(2).isEmpty() ? "empty" : blockEntity.items.get(2).getItem());
            }

            // Craft instantané : si une recette est valide, on craft immédiatement
            if (blockEntity.isValidRecipe) {
                CathayMod.LOGGER.info("AlchemyFurnace: Crafting now!");
                blockEntity.burn();
                changed = true;
                blockEntity.isValidRecipe = false; // Reset pour éviter de crafter en boucle
            }

            // Mise à jour du bloc LIT si la recette est valide
            boolean shouldBeLit = blockEntity.isValidRecipe;
            if (state.getValue(AlchemyFurnaceBlock.LIT) != shouldBeLit) {
                state = state.setValue(AlchemyFurnaceBlock.LIT, shouldBeLit);
                level.setBlock(pos, state, 3);
                changed = true;
            }

            if (hadValidRecipe != blockEntity.isValidRecipe) {
                changed = true;
            }
        }

        if (changed) {
            setChanged(level, pos, state);
        }
    }

    private AlchemyRecipe currentRecipe;

    private boolean canBurn() {
        if (this.level == null) return false;
        ItemStack s1 = items.get(0);
        ItemStack s2 = items.get(1);
        ItemStack s3 = items.get(2);

        if (s1.isEmpty() && s2.isEmpty() && s3.isEmpty()) return false;

        var allRecipes = this.level.getRecipeManager().getAllRecipesFor(CathayMod.ALCHEMY_RECIPE_TYPE.get());
        CathayMod.LOGGER.info("AlchemyFurnace canBurn: Found {} alchemy recipes total", allRecipes.size());

        Optional<RecipeHolder<AlchemyRecipe>> recipe = allRecipes
                .stream()
                .filter(r -> {
                    boolean matches = r.value().matches(s1, s2, s3);
                    CathayMod.LOGGER.info("Testing recipe, matches={}", matches);
                    return matches;
                })
                .findFirst();

        if (recipe.isPresent()) {
            this.currentRecipe = recipe.get().value();
            ItemStack recipeOutput = this.currentRecipe.getResultItem(this.level.registryAccess());
            ItemStack currentOutput = items.get(3); // Slot 3 = output

            CathayMod.LOGGER.info("Recipe found! Output: {}", recipeOutput.getItem());

            if (currentOutput.isEmpty()) {
                return true;
            } else if (currentOutput.is(recipeOutput.getItem()) && currentOutput.getCount() < currentOutput.getMaxStackSize()) {
                return true;
            }
        } else {
            CathayMod.LOGGER.info("No matching recipe found");
        }

        this.currentRecipe = null;
        return false;
    }

    private void burn() {
        if (this.currentRecipe != null) {
            ItemStack result = this.currentRecipe.assemble(null, this.level.registryAccess());
            ItemStack currentOutput = items.get(3); // Slot 3 = output

            if (currentOutput.isEmpty()) {
                items.set(3, result.copy());
            } else if (currentOutput.is(result.getItem())) {
                currentOutput.grow(result.getCount());
            }

            // Consume inputs
            List<Ingredient> ingredients = List.of(currentRecipe.getInput1(), currentRecipe.getInput2(), currentRecipe.getInput3());
            for (Ingredient ingredient : ingredients) {
                for (int i = 0; i < 3; i++) {
                    ItemStack stack = items.get(i);
                    if (!stack.isEmpty() && ingredient.test(stack)) {
                        stack.shrink(1);
                        break;
                    }
                }
            }
        }
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            return new int[]{3}; // Output only
        } else {
            return new int[]{0, 1, 2}; // Inputs only
        }
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
        return index >= 0 && index <= 2; // Only input slots
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return index == 3; // Only output slot
    }

    @Override
    public int getContainerSize() {
        return 4; // 3 inputs + 1 output
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack itemstack : this.items) {
            if (!itemstack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int index) {
        return this.items.get(index);
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        return net.minecraft.world.ContainerHelper.removeItem(this.items, index, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        return net.minecraft.world.ContainerHelper.takeItem(this.items, index);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        this.items.set(index, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        net.minecraft.world.ContainerHelper.loadAllItems(tag, this.items, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        net.minecraft.world.ContainerHelper.saveAllItems(tag, this.items, registries);
    }
}
