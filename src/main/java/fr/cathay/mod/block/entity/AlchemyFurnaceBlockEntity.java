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
    private final NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    private int litTime;
    private int litDuration;
    private int cookingProgress;
    private int cookingTotalTime = 200;
    private boolean isValidRecipe;

    protected final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> AlchemyFurnaceBlockEntity.this.litTime;
                case 1 -> AlchemyFurnaceBlockEntity.this.litDuration;
                case 2 -> AlchemyFurnaceBlockEntity.this.cookingProgress;
                case 3 -> AlchemyFurnaceBlockEntity.this.cookingTotalTime;
                case 4 -> AlchemyFurnaceBlockEntity.this.isValidRecipe ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> AlchemyFurnaceBlockEntity.this.litTime = value;
                case 1 -> AlchemyFurnaceBlockEntity.this.litDuration = value;
                case 2 -> AlchemyFurnaceBlockEntity.this.cookingProgress = value;
                case 3 -> AlchemyFurnaceBlockEntity.this.cookingTotalTime = value;
                case 4 -> AlchemyFurnaceBlockEntity.this.isValidRecipe = value != 0;
            }
        }

        @Override
        public int getCount() {
            return 5;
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
        boolean isLit = blockEntity.litTime > 0;
        boolean changed = false;

        if (isLit) {
            blockEntity.litTime--;
        }

        if (!level.isClientSide) {
            ItemStack fuelStack = blockEntity.items.get(3);
            boolean hasInputs = !blockEntity.items.get(0).isEmpty() || !blockEntity.items.get(1).isEmpty() || !blockEntity.items.get(2).isEmpty();
            blockEntity.isValidRecipe = blockEntity.canBurn();

            if (blockEntity.isValidRecipe) {
                blockEntity.cookingTotalTime = blockEntity.getTotalCookTime();
            }

            if (blockEntity.litTime > 0 || (!fuelStack.isEmpty() && blockEntity.isValidRecipe)) {
                if (blockEntity.litTime <= 0 && blockEntity.isValidRecipe) {
                    blockEntity.litTime = blockEntity.getBurnDuration(fuelStack);
                    blockEntity.litDuration = blockEntity.litTime;
                    if (blockEntity.litTime > 0) {
                        changed = true;
                        if (!fuelStack.isEmpty()) {
                            fuelStack.shrink(1);
                        }
                    }
                }

                if (blockEntity.litTime > 0 && blockEntity.isValidRecipe) {
                    blockEntity.cookingProgress++;
                    if (blockEntity.cookingProgress >= blockEntity.cookingTotalTime) {
                        blockEntity.cookingProgress = 0;
                        blockEntity.cookingTotalTime = blockEntity.getTotalCookTime();
                        blockEntity.burn();
                        changed = true;
                    }
                } else {
                    blockEntity.cookingProgress = 0;
                }
            } else if (blockEntity.cookingProgress > 0) {
                blockEntity.cookingProgress = 0;
            }

            if (isLit != (blockEntity.litTime > 0)) {
                changed = true;
                state = state.setValue(AlchemyFurnaceBlock.LIT, blockEntity.litTime > 0);
                level.setBlock(pos, state, 3);
            }
        }

        if (changed) {
            setChanged(level, pos, state);
        }
    }

    private AlchemyRecipe currentRecipe;

    private int getTotalCookTime() {
        return this.currentRecipe != null ? this.currentRecipe.getCookingTime() : 200;
    }

    private boolean canBurn() {
        if (this.level == null) return false;
        ItemStack s1 = items.get(0);
        ItemStack s2 = items.get(1);
        ItemStack s3 = items.get(2);
        
        if (s1.isEmpty() && s2.isEmpty() && s3.isEmpty()) return false;

        Optional<RecipeHolder<AlchemyRecipe>> recipe = this.level.getRecipeManager()
                .getAllRecipesFor(CathayMod.ALCHEMY_RECIPE_TYPE.get())
                .stream()
                .filter(r -> r.value().matches(s1, s2, s3))
                .findFirst();

        if (recipe.isPresent()) {
            this.currentRecipe = recipe.get().value();
            ItemStack recipeOutput = this.currentRecipe.getResultItem(this.level.registryAccess());
            ItemStack currentOutput = items.get(4);
            
            if (currentOutput.isEmpty()) {
                return true;
            } else if (currentOutput.is(recipeOutput.getItem()) && currentOutput.getCount() < currentOutput.getMaxStackSize()) {
                return true;
            }
        }
        
        this.currentRecipe = null;
        return false;
    }

    private void burn() {
        if (this.currentRecipe != null) {
            ItemStack result = this.currentRecipe.assemble(null, this.level.registryAccess());
            ItemStack currentOutput = items.get(4);
            
            if (currentOutput.isEmpty()) {
                items.set(4, result.copy());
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

    protected int getBurnDuration(ItemStack fuel) {
        if (fuel.isEmpty()) return 0;
        return fuel.getBurnTime(RecipeType.SMELTING);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            return new int[]{4, 3}; // Output and fuel
        } else {
            return new int[]{0, 1, 2, 3}; // Inputs and fuel
        }
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
        if (index == 4) return false;
        if (index == 3) return stack.getBurnTime(RecipeType.SMELTING) > 0;
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        return index == 4;
    }

    @Override
    public int getContainerSize() {
        return 5;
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
        this.litTime = tag.getInt("BurnTime");
        this.cookingProgress = tag.getInt("CookTime");
        this.cookingTotalTime = tag.getInt("CookTimeTotal");
        this.litDuration = tag.getInt("BurnTimeTotal");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("BurnTime", this.litTime);
        tag.putInt("CookTime", this.cookingProgress);
        tag.putInt("CookTimeTotal", this.cookingTotalTime);
        tag.putInt("BurnTimeTotal", this.litDuration);
        net.minecraft.world.ContainerHelper.saveAllItems(tag, this.items, registries);
    }
}
