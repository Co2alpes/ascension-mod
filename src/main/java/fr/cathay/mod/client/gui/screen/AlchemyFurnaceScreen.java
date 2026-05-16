package fr.cathay.mod.client.gui.screen;

import fr.cathay.mod.inventory.menu.AlchemyFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class AlchemyFurnaceScreen extends AbstractContainerScreen<AlchemyFurnaceMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");

    public AlchemyFurnaceScreen(AlchemyFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        // Draw a light background for the furnace area to improve visibility
        // Furnace area is roughly 176x83 (same as inventory height)
        guiGraphics.fill(x, y, x + this.imageWidth, y + 83, 0xB0FFFFFF); // More opaque white

        // Render player inventory background (standard position)
        // Inventory background is at 0, 83 in furnace.png and is 176x83
        guiGraphics.blit(TEXTURE, x, y + 83, 0, 83, 176, 83);

        // Render additional slots
        boolean isValid = this.menu.isValidRecipe();
        // Slot Input 1
        renderSlot(guiGraphics, x + 52, y + 16, isValid);
        // Slot Input 2
        renderSlot(guiGraphics, x + 70, y + 16, isValid);
        // Slot Input 3
        renderSlot(guiGraphics, x + 88, y + 16, isValid);
        
        // Arrow is 24x17. It's at 176, 14 in furnace.png
        // We move it BELOW the ingredients (x=70, y=36)
        int arrowX = x + 70;
        int arrowY = y + 36;
        int l = this.menu.getBurnProgress();
        
        // Draw the background of the arrow (gray/shadow)
        guiGraphics.setColor(0.5f, 0.5f, 0.5f, 0.5f); // semi-transparent gray
        guiGraphics.blit(TEXTURE, arrowX, arrowY, 176, 14, 24, 16);
        guiGraphics.setColor(1.0f, 1.0f, 1.0f, 1.0f); // Reset color to white
        
        // Draw the progress part in white/light
        guiGraphics.blit(TEXTURE, arrowX, arrowY, 176, 14, l + 1, 16);

        // Slot Fuel (17, 53)
        renderSlot(guiGraphics, x + 16, y + 52, false);

        if (this.menu.isLit()) {
            int k = this.menu.getLitProgress();
            // Moved flame to match fuel slot (17, 36 approx, above fuel slot)
            guiGraphics.blit(TEXTURE, x + 18, y + 36 + 12 - k, 176, 0, 14, k + 1);
        }

        // Slot Output (126, 35)
        renderSlot(guiGraphics, x + 125, y + 34, false);
    }

    private void renderSlot(GuiGraphics guiGraphics, int x, int y, boolean highlight) {
        // Draw a slot background. In furnace.png, slots are usually at 55,16 and 55,52.
        // We can steal the slot texture from the inventory part of the same texture (bottom)
        // Standard slot in inventory is 18x18. Inventory starts at 0, 80 in furnace.png.
        // But a cleaner way is to use the slot at 55, 16 if we know its coordinates.
        if (highlight) {
            guiGraphics.setColor(0.0f, 1.0f, 0.0f, 1.0f); // Green
            guiGraphics.fill(x, y, x + 18, y + 18, 0x4000FF00); // Add a subtle green overlay
        }
        guiGraphics.blit(TEXTURE, x, y, 55, 16, 18, 18);
        if (highlight) {
            guiGraphics.setColor(1.0f, 1.0f, 1.0f, 1.0f); // Reset
        }
    }
}
