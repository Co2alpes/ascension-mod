package fr.cathay.mod.client.gui.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.recipe.AlchemyRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.List;
import java.util.stream.Collectors;

public class AlchemyRecipeBookScreen extends Screen {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/villager.png"); // Using villager GUI as a base for list-like view
    private static final ResourceLocation BOOK_TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/book.png");
    
    private List<AlchemyRecipe> recipes;
    private int currPage = 0;
    private final int itemsPerPage = 4;

    public AlchemyRecipeBookScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        super.init();
        if (Minecraft.getInstance().level != null) {
            RecipeManager recipeManager = Minecraft.getInstance().level.getRecipeManager();
            this.recipes = recipeManager.getAllRecipesFor(CathayMod.ALCHEMY_RECIPE_TYPE.get())
                    .stream()
                    .map(RecipeHolder::value)
                    .collect(Collectors.toList());
        } else {
            this.recipes = List.of();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        
        int x = (this.width - 146) / 2;
        int y = (this.height - 180) / 2;

        RenderSystem.setShaderTexture(0, BOOK_TEXTURE);
        guiGraphics.blit(BOOK_TEXTURE, x, y, 0, 0, 146, 180);

        guiGraphics.drawString(this.font, this.title, x + (146 - this.font.width(this.title)) / 2, y + 15, 0x000000, false);

        if (recipes == null || recipes.isEmpty()) {
            Component noRecipes = Component.literal("Aucune recette");
            guiGraphics.drawString(this.font, noRecipes, x + (146 - this.font.width(noRecipes)) / 2, y + 80, 0x888888, false);
        } else {
            int startIdx = currPage * itemsPerPage;
            for (int i = 0; i < itemsPerPage && (startIdx + i) < recipes.size(); i++) {
                renderRecipe(guiGraphics, recipes.get(startIdx + i), x + 20, y + 35 + (i * 35));
            }

            if (recipes.size() > itemsPerPage) {
                 String pageText = (currPage + 1) + "/" + ((recipes.size() - 1) / itemsPerPage + 1);
                 guiGraphics.drawString(this.font, pageText, x + (146 - this.font.width(pageText)) / 2, y + 160, 0x000000, false);
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderRecipe(GuiGraphics guiGraphics, AlchemyRecipe recipe, int x, int y) {
        // Draw inputs
        renderIngredient(guiGraphics, recipe.getInput1(), x, y);
        guiGraphics.drawString(this.font, "+", x + 18, y + 5, 0x000000, false);
        renderIngredient(guiGraphics, recipe.getInput2(), x + 25, y);
        guiGraphics.drawString(this.font, "+", x + 43, y + 5, 0x000000, false);
        renderIngredient(guiGraphics, recipe.getInput3(), x + 50, y);
        
        guiGraphics.drawString(this.font, "->", x + 70, y + 5, 0x000000, false);
        
        // Draw output
        renderItemStack(guiGraphics, recipe.getResult(), x + 85, y);
    }

    private void renderIngredient(GuiGraphics guiGraphics, net.minecraft.world.item.crafting.Ingredient ingredient, int x, int y) {
        ItemStack[] items = ingredient.getItems();
        if (items.length > 0) {
            // Cycle through items if it's a tag or multiple items
            ItemStack stack = items[(int) (System.currentTimeMillis() / 1000 % items.length)];
            renderItemStack(guiGraphics, stack, x, y);
        }
    }

    private void renderItemStack(GuiGraphics guiGraphics, ItemStack stack, int x, int y) {
        guiGraphics.renderItem(stack, x, y);
        guiGraphics.renderItemDecorations(this.font, stack, x, y);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (this.width - 146) / 2;
        int y = (this.height - 180) / 2;
        
        // Simple page navigation click areas
        if (mouseY > y + 155 && mouseY < y + 175) {
            // Left button
            if (mouseX > x + 15 && mouseX < x + 45 && currPage > 0) {
                currPage--;
                return true;
            }
            // Right button
            if (mouseX > x + 100 && mouseX < x + 130 && recipes != null && (currPage + 1) * itemsPerPage < recipes.size()) {
                currPage++;
                return true;
            }
        }
        
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
