package fr.cathay.mod.client;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.ManaData;
import fr.cathay.mod.SkillData;
import net.minecraft.client.gui.GuiGraphics;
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

    public ProfileScreen(Player player) {
        super(Component.translatable("gui.cathaymod.profile_title"));
        this.player = player;
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Utiliser le rendu de fond standard (qui peut inclure le flou dans 1.21)
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        
        int centerX = this.width / 2;
        int y = 40;
        
        // Cadre central (optionnel pour faire ressortir)
        guiGraphics.fill(centerX - 100, 30, centerX + 100, this.height - 30, 0x44000000);
        guiGraphics.renderOutline(centerX - 100, 30, 200, this.height - 60, 0xFFAAAAAA);

        // Titre
        guiGraphics.drawCenteredString(this.font, this.title, centerX, 15, 0xFFFFFF);

        // Informations de Mana, Race et Classe
        ManaData manaData = player.getData(CathayMod.MANA);
        String tierName = manaData.getTierName();
        String raceName = manaData.race().getDisplayName();
        String className = manaData.playerClass().getDisplayName();
        
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.race", raceName), centerX - 80, y, 0xFFD700); // Doré
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.class", className), centerX - 80, y, 0xFFAA00); // Orange
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.tier", tierName), centerX - 80, y, 0xAAAAAA);
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.max_mana", (int)manaData.maxMana()), centerX - 80, y, 0x55FFFF);
        y += 30;

        // Liste des techniques apprises
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.learned_skills"), centerX - 80, y, 0xFFFFFF);
        y += 20;

        SkillData skillData = player.getData(CathayMod.SKILLS);
        List<ResourceLocation> learnedSkills = skillData.learnedSkills();

        if (learnedSkills.isEmpty()) {
            guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.no_skills"), centerX - 70, y, 0x777777);
        } else {
            for (ResourceLocation effectId : learnedSkills) {
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
                if (effect != null) {
                    Component effectName = effect.getDisplayName();
                    guiGraphics.drawString(this.font, Component.literal("- ").append(effectName), centerX - 70, y, 0x00FF00);
                    y += 12;
                    
                    // Si la liste est trop longue, on s'arrête ou on prévoit un défilement (non implémenté ici pour rester simple)
                    if (y > this.height - 40) {
                        guiGraphics.drawString(this.font, Component.literal("..."), centerX - 70, y, 0x777777);
                        break;
                    }
                }
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // En 1.21, renderBackground applique souvent un flou. 
        // Si on veut l'éviter ou le contrôler, on peut dessiner un rectangle plein.
        guiGraphics.fill(0, 0, this.width, this.height, 0xBB000000); // Plus opaque
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
