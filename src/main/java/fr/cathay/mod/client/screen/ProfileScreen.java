package fr.cathay.mod.client.screen;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import fr.cathay.mod.registry.SkillTreeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Optional;

public class ProfileScreen extends Screen {
    private final Player player;
    private static final ResourceLocation PROFILE_BG = ResourceLocation.fromNamespaceAndPath("cathaymod", "textures/gui/profile.png");

    public ProfileScreen(Player player) {
        super(Component.translatable("gui.cathaymod.profile_title"));
        this.player = player;
    }

    @Override
    protected void init() {
        super.init();
        
        int panelWidth = 256;
        int panelHeight = 256;
        int panelX = (this.width - panelWidth) / 2;
        int panelY = (this.height - panelHeight) / 2;
        int buttonWidth = 180;
        int left = panelX + (panelWidth - buttonWidth) / 2;
        int yBtn = panelY + 60;

        fr.cathay.mod.attachment.ManaData manaData = player.getData(CathayMod.MANA);

        // Bouton pour l'arbre de race
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cathaymod.skill_tree.race", manaData.race().getDisplayName()), button -> {
            Minecraft.getInstance().setScreen(new SkillTreeScreen(player, SkillTreeRegistry.getRaceTree(manaData.race()), Component.translatable("gui.cathaymod.skill_tree.race", manaData.race().getDisplayName())));
        })
        .bounds(left, yBtn, buttonWidth, 20)
        .build());

        // Bouton pour l'arbre de classe
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cathaymod.skill_tree.class", manaData.playerClass().getDisplayName()), button -> {
            Minecraft.getInstance().setScreen(new SkillTreeScreen(player, SkillTreeRegistry.getClassTree(manaData.playerClass()), Component.translatable("gui.cathaymod.skill_tree.class", manaData.playerClass().getDisplayName())));
        })
        .bounds(left, yBtn + 25, buttonWidth, 20)
        .build());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Fond assombri
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        // Zone du panneau
        int panelWidth = 256;
        int panelHeight = 256;
        int panelX = (this.width - panelWidth) / 2;
        int panelY = (this.height - panelHeight) / 2;

        // Dessin de la texture de fond du profil
        guiGraphics.blit(PROFILE_BG, panelX, panelY, 0, 0, panelWidth, panelHeight, 256, 256);

        // Titre
        guiGraphics.drawCenteredString(this.font, this.title, panelX + panelWidth / 2, panelY + 25, 0xFFFFFF);

        // Informations de Mana, Race et Classe
        fr.cathay.mod.attachment.ManaData manaData2 = player.getData(CathayMod.MANA);
        String tierName = manaData2.getTierName();

        int textLeft = panelX + 38;
        int y = panelY + 110; // sous les boutons
        
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.tier", tierName), textLeft, y, 0xAAAAAA);
        y += 12;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.race", manaData2.race().getDisplayName()), textLeft, y, 0xAAAAAA);
        y += 12;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.class", manaData2.playerClass().getDisplayName()), textLeft, y, 0xAAAAAA);
        y += 14;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.max_mana", (int)manaData2.maxMana()), textLeft, y, 0x55FFFF);
        y += 20;

        // Liste des techniques apprises
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.learned_skills"), textLeft, y, 0xFFFFFF);
        y += 14;

        fr.cathay.mod.attachment.SkillData skillData = player.getData(CathayMod.SKILLS);
        List<ResourceLocation> learnedSkills = skillData.learnedSkills();

        if (learnedSkills.isEmpty()) {
            guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.no_skills"), textLeft + 10, y, 0x777777);
        } else {
            for (ResourceLocation effectId : learnedSkills) {
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
                if (effect != null) {
                    Component effectName = effect.getDisplayName();
                    guiGraphics.drawString(this.font, Component.literal("- ").append(effectName), textLeft + 10, y, 0x00FF00);
                    y += 12;
                    if (y > panelY + panelHeight - 16) {
                        guiGraphics.drawString(this.font, Component.literal("..."), textLeft + 10, y, 0x777777);
                        break;
                    }
                }
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Assombrissement de l'arrière-plan
        guiGraphics.fill(0, 0, this.width, this.height, 0xBB000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
