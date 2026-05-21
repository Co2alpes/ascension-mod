package fr.cathay.mod.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import java.util.List;
import net.minecraft.core.NonNullList;

public class AlchemyRecipe implements Recipe<SingleRecipeInput> {
    private final Ingredient input1;
    private final Ingredient input2;
    private final Ingredient input3;
    private final ItemStack result;

    private final int cookingTime;

    public AlchemyRecipe(Ingredient input1, Ingredient input2, Ingredient input3, ItemStack result, int cookingTime) {
        this.input1 = input1;
        this.input2 = input2;
        this.input3 = input3;
        this.result = result;
        this.cookingTime = cookingTime;
    }

    public Ingredient getInput1() { return input1; }
    public Ingredient getInput2() { return input2; }
    public Ingredient getInput3() { return input3; }
    public ItemStack getResult() { return result; }
    public int getCookingTime() { return cookingTime; }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        // This method is primarily for recipes that use SingleRecipeInput
        // For our multi-input furnace, we use the custom matches(ItemStack, ItemStack, ItemStack)
        return false; 
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public boolean matches(ItemStack s1, ItemStack s2, ItemStack s3) {
        // Collecte les 3 ingrédients de la recette (même s'ils sont EMPTY)
        List<Ingredient> recipeIngredients = List.of(input1, input2, input3);

        // Collecte les 3 slots d'entrée (même s'ils sont vides)
        List<ItemStack> inputSlots = List.of(s1, s2, s3);

        // Compte combien d'ingrédients non-vides sont requis dans la recette
        int requiredCount = 0;
        for (Ingredient ing : recipeIngredients) {
            if (!ing.isEmpty()) {
                requiredCount++;
            }
        }

        // Compte combien de slots contiennent des items
        int providedCount = 0;
        for (ItemStack stack : inputSlots) {
            if (!stack.isEmpty()) {
                providedCount++;
            }
        }

        // Si le nombre d'items fournis ne correspond pas au nombre requis, échec
        if (providedCount != requiredCount) {
            return false;
        }

        // Vérifie que chaque ingrédient requis peut être trouvé dans les slots
        List<ItemStack> remainingInputs = new java.util.ArrayList<>();
        for (ItemStack stack : inputSlots) {
            if (!stack.isEmpty()) {
                remainingInputs.add(stack);
            }
        }

        for (Ingredient ingredient : recipeIngredients) {
            if (ingredient.isEmpty()) continue; // Ignore les ingrédients vides

            boolean found = false;
            for (int i = 0; i < remainingInputs.size(); i++) {
                if (ingredient.test(remainingInputs.get(i))) {
                    remainingInputs.remove(i);
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }

        return remainingInputs.isEmpty();
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return fr.cathay.mod.CathayMod.ALCHEMY_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return fr.cathay.mod.CathayMod.ALCHEMY_RECIPE_TYPE.get();
    }

    public static class Type implements RecipeType<AlchemyRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "alchemy";
    }

    public static class Serializer implements RecipeSerializer<AlchemyRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        public static final MapCodec<AlchemyRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                Ingredient.CODEC.fieldOf("input1").forGetter(r -> r.input1),
                Ingredient.CODEC.fieldOf("input2").forGetter(r -> r.input2),
                Ingredient.CODEC.fieldOf("input3").forGetter(r -> r.input3),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result),
                Codec.INT.optionalFieldOf("cookingTime", 200).forGetter(r -> r.cookingTime)
        ).apply(inst, AlchemyRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, AlchemyRecipe> STREAM_CODEC = StreamCodec.of(
                Serializer::toNetwork, Serializer::fromNetwork
        );

        @Override
        public MapCodec<AlchemyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AlchemyRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static AlchemyRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            Ingredient input1 = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            Ingredient input2 = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            Ingredient input3 = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
            ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
            int cookingTime = buffer.readInt();
            return new AlchemyRecipe(input1, input2, input3, result, cookingTime);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, AlchemyRecipe recipe) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.input1);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.input2);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.input3);
            ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
            buffer.writeInt(recipe.cookingTime);
        }
    }
}
