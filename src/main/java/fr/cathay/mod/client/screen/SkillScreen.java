package fr.cathay.mod.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.gui.components.Button;
import fr.cathay.mod.network.ActivateSkillPacket;
import fr.cathay.mod.network.BindSkillPacket;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.registries.BuiltInRegistries;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillData;
import fr.cathay.mod.attachment.ManaData;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.resources.ResourceLocation;
import fr.cathay.mod.registry.SkillTreeRegistry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class SkillScreen extends Screen {
    private final Player player;

    public SkillScreen(Player player) {
        super(Component.translatable("gui.cathaymod.skills_title"));
        this.player = player;
    }

    private int currentY;

    @Override
    protected void init() {
        super.init();
        
        SkillData skillData = player.getData(CathayMod.SKILLS);
        ManaData manaData = player.getData(CathayMod.MANA);
        List<ResourceLocation> learnedSkills = skillData.learnedSkills();

        if (learnedSkills.isEmpty()) return;

        List<ResourceLocation> raceSkillsIds = SkillTreeRegistry.getRaceSkillIds(manaData.race());
        List<ResourceLocation> classSkillsIds = SkillTreeRegistry.getClassSkillIds(manaData.playerClass());

        List<ResourceLocation> raceLearned = new ArrayList<>();
        List<ResourceLocation> classLearned = new ArrayList<>();
        List<ResourceLocation> generalLearned = new ArrayList<>();

        for (ResourceLocation id : learnedSkills) {
            if (raceSkillsIds.contains(id)) {
                raceLearned.add(id);
            } else if (classSkillsIds.contains(id)) {
                classLearned.add(id);
            } else {
                generalLearned.add(id);
            }
        }

        this.currentY = 45;
        
        addCategorySection("gui.cathaymod.skills_category_race", raceLearned);
        addCategorySection("gui.cathaymod.skills_category_class", classLearned);
        addCategorySection("gui.cathaymod.skills_category_general", generalLearned);
    }

    private void addCategorySection(String titleKey, List<ResourceLocation> skills) {
        if (skills.isEmpty()) return;

        // On ne peut pas ajouter de texte statique comme widget facilement ici pour le rendu, 
        // on va juste ajuster l'offset pour laisser la place au titre dessiné dans render()
        // Mais on a besoin de savoir où sont les boutons pour render()
        
        this.currentY += 20; // Espace pour le titre

        for (ResourceLocation effectId : skills) {
            Optional<Holder.Reference<MobEffect>> effectOptional = BuiltInRegistries.MOB_EFFECT.getHolder(effectId);
            MobEffect effect = null;
            if (effectOptional.isEmpty()) {
                effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
            } else {
                effect = effectOptional.get().value();
            }

            if (effect != null) {
                addSkillButtons(effect, effectId, this.currentY);
                this.currentY += 25;
            }
        }
        this.currentY += 10; // Espace entre les catégories
    }

    private void addSkillButtons(MobEffect effect, ResourceLocation effectId, int yOffset) {
        Component effectName = effect.getDisplayName();
        
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.cathaymod.activate_skill", effectName),
                button -> {
                    PacketDistributor.sendToServer(new ActivateSkillPacket(effectId));
                    this.onClose();
                })
                .bounds(this.width / 2 - 100, yOffset, 120, 20)
                .build());
        
        // Bouton Bind Slot 1
        this.addRenderableWidget(Button.builder(
                Component.literal("1"),
                button -> {
                    PacketDistributor.sendToServer(new BindSkillPacket(1, java.util.Optional.of(effectId)));
                })
                .bounds(this.width / 2 + 25, yOffset, 20, 20)
                .build());

        // Bouton Bind Slot 2
        this.addRenderableWidget(Button.builder(
                Component.literal("2"),
                button -> {
                    PacketDistributor.sendToServer(new BindSkillPacket(2, java.util.Optional.of(effectId)));
                })
                .bounds(this.width / 2 + 50, yOffset, 20, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Fond sombre par défaut
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        
        // Titre
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);

        SkillData skillData = player.getData(CathayMod.SKILLS);
        ManaData manaData = player.getData(CathayMod.MANA);
        List<ResourceLocation> learnedSkills = skillData.learnedSkills();
        
        if (learnedSkills.isEmpty()) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("gui.cathaymod.no_skills"), this.width / 2, 50, 0xAAAAAA);
        } else {
            List<ResourceLocation> raceSkillsIds = SkillTreeRegistry.getRaceSkillIds(manaData.race());
            List<ResourceLocation> classSkillsIds = SkillTreeRegistry.getClassSkillIds(manaData.playerClass());

            List<ResourceLocation> raceLearned = new ArrayList<>();
            List<ResourceLocation> classLearned = new ArrayList<>();
            List<ResourceLocation> generalLearned = new ArrayList<>();

            for (ResourceLocation id : learnedSkills) {
                if (raceSkillsIds.contains(id)) {
                    raceLearned.add(id);
                } else if (classSkillsIds.contains(id)) {
                    classLearned.add(id);
                } else {
                    generalLearned.add(id);
                }
            }

            int y = 45;
            y = renderCategoryTitle(guiGraphics, "gui.cathaymod.skills_category_race", raceLearned, y);
            y = renderCategoryTitle(guiGraphics, "gui.cathaymod.skills_category_class", classLearned, y);
            y = renderCategoryTitle(guiGraphics, "gui.cathaymod.skills_category_general", generalLearned, y);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private int renderCategoryTitle(GuiGraphics guiGraphics, String titleKey, List<ResourceLocation> skills, int y) {
        if (skills.isEmpty()) return y;
        
        y += 20;
        guiGraphics.drawString(this.font, Component.translatable(titleKey), this.width / 2 - 100, y - 12, 0xFFFF00);
        // Ligne de séparation
        guiGraphics.fill(this.width / 2 - 100, y - 2, this.width / 2 + 100, y - 1, 0x55FFFFFF);
        
        for (int i = 0; i < skills.size(); i++) {
            y += 25;
        }
        return y + 10;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Supprime le flou par défaut de 1.21 en dessinant un fond plat
        guiGraphics.fill(0, 0, this.width, this.height, 0xBB000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
