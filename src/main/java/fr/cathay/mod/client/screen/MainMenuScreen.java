package fr.cathay.mod.client.screen;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import fr.cathay.mod.network.BindSkillPacket;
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
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MainMenuScreen extends Screen {
    private final Player player;
    private Tab currentTab = Tab.COMPETENCES;

    private static final int TAB_WIDTH = 60;
    private static final int TAB_HEIGHT = 25;
    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 350;

    private List<Button> competencesButtons = new ArrayList<>();
    private List<Button> skillTreeButtons = new ArrayList<>();

    private int currentY;

    public MainMenuScreen(Player player) {
        super(Component.translatable("gui.cathaymod.main_menu"));
        this.player = player;
    }

    public enum Tab {
        COMPETENCES,
        SKILL_TREES
    }

    @Override
    protected void init() {
        super.init();

        int panelX = (this.width - PANEL_WIDTH) / 2;
        int panelY = (this.height - PANEL_HEIGHT) / 2 + 20; // Décalage pour centrage

        // Boutons d'onglets
        int tabY = panelY + 5;
        int tabX = panelX + 10;

        // Onglet Compétences (C)
        this.addRenderableWidget(Button.builder(Component.literal("C"), button -> {
            currentTab = Tab.COMPETENCES;
            refreshContent();
        })
        .bounds(tabX, tabY, TAB_WIDTH, TAB_HEIGHT)
        .build());

        // Onglet Skill Trees (S)
        this.addRenderableWidget(Button.builder(Component.literal("S"), button -> {
            currentTab = Tab.SKILL_TREES;
            refreshContent();
        })
        .bounds(tabX + TAB_WIDTH + 5, tabY, TAB_WIDTH, TAB_HEIGHT)
        .build());

        // Initialiser le contenu
        refreshContent();
    }

    private void refreshContent() {
        // Retirer les anciens boutons de contenu
        competencesButtons.forEach(this::removeWidget);
        skillTreeButtons.forEach(this::removeWidget);
        competencesButtons.clear();
        skillTreeButtons.clear();

        if (currentTab == Tab.COMPETENCES) {
            initCompetencesTab();
        } else {
            initSkillTreesTab();
        }
    }

    private void initCompetencesTab() {
        int panelX = (this.width - PANEL_WIDTH) / 2;
        int panelY = (this.height - PANEL_HEIGHT) / 2;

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

        this.currentY = panelY + 110;

        addCompetenceCategory("gui.cathaymod.skills_category_race", raceLearned, panelX);
        addCompetenceCategory("gui.cathaymod.skills_category_class", classLearned, panelX);
        addCompetenceCategory("gui.cathaymod.skills_category_general", generalLearned, panelX);
    }

    private void addCompetenceCategory(String titleKey, List<ResourceLocation> skills, int panelX) {
        if (skills.isEmpty()) return;

        this.currentY += 25; // Espace pour le titre

        int buttonWidth = 260;
        int left = panelX + (PANEL_WIDTH - buttonWidth) / 2;

        for (ResourceLocation effectId : skills) {
            Optional<Holder.Reference<MobEffect>> effectOptional = BuiltInRegistries.MOB_EFFECT.getHolder(effectId);
            MobEffect effect = null;
            if (effectOptional.isPresent()) {
                effect = effectOptional.get().value();
            }
            if (effect == null) continue;

            final MobEffect finalEffect = effect;
            Component skillName = effect.getDisplayName();

            SkillData skillData = player.getData(CathayMod.SKILLS);
            ResourceLocation bound1 = skillData.bindings().get(1);
            ResourceLocation bound2 = skillData.bindings().get(2);
            boolean isBound1 = effectId.equals(bound1);
            boolean isBound2 = effectId.equals(bound2);

            Component buttonLabel = skillName;
            if (isBound1) {
                buttonLabel = Component.literal("[1] ").append(skillName);
            } else if (isBound2) {
                buttonLabel = Component.literal("[2] ").append(skillName);
            }

            Button btn = Button.builder(buttonLabel, button -> {
                // Toggle bind
                SkillData sd = player.getData(CathayMod.SKILLS);
                ResourceLocation current1 = sd.bindings().get(1);
                ResourceLocation current2 = sd.bindings().get(2);

                if (effectId.equals(current1)) {
                    PacketDistributor.sendToServer(new BindSkillPacket(1, Optional.empty()));
                } else if (effectId.equals(current2)) {
                    PacketDistributor.sendToServer(new BindSkillPacket(2, Optional.empty()));
                } else {
                    if (current1 == null) {
                        PacketDistributor.sendToServer(new BindSkillPacket(1, Optional.of(effectId)));
                    } else if (current2 == null) {
                        PacketDistributor.sendToServer(new BindSkillPacket(2, Optional.of(effectId)));
                    } else {
                        PacketDistributor.sendToServer(new BindSkillPacket(1, Optional.of(effectId)));
                    }
                }
                refreshContent();
            })
            .bounds(left, currentY, buttonWidth, 20)
            .build();

            competencesButtons.add(btn);
            this.addRenderableWidget(btn);
            this.currentY += 22;
        }
    }

    private void initSkillTreesTab() {
        int panelX = (this.width - PANEL_WIDTH) / 2;
        int panelY = (this.height - PANEL_HEIGHT) / 2;

        int buttonWidth = 220;
        int left = panelX + (PANEL_WIDTH - buttonWidth) / 2;
        int yBtn = panelY + 110;

        ManaData manaData = player.getData(CathayMod.MANA);

        // Bouton pour l'arbre de race
        Button raceBtn = Button.builder(
            Component.translatable("gui.cathaymod.skill_tree.race", manaData.race().getDisplayName()),
            button -> {
                Minecraft.getInstance().setScreen(
                    new SkillTreeScreen(
                        player,
                        SkillTreeRegistry.getRaceTree(manaData.race()),
                        Component.translatable("gui.cathaymod.skill_tree.race", manaData.race().getDisplayName())
                    )
                );
            })
            .bounds(left, yBtn, buttonWidth, 20)
            .build();

        skillTreeButtons.add(raceBtn);
        this.addRenderableWidget(raceBtn);

        // Bouton pour l'arbre de classe
        Button classBtn = Button.builder(
            Component.translatable("gui.cathaymod.skill_tree.class", manaData.playerClass().getDisplayName()),
            button -> {
                Minecraft.getInstance().setScreen(
                    new SkillTreeScreen(
                        player,
                        SkillTreeRegistry.getClassTree(manaData.playerClass()),
                        Component.translatable("gui.cathaymod.skill_tree.class", manaData.playerClass().getDisplayName())
                    )
                );
            })
            .bounds(left, yBtn + 30, buttonWidth, 20)
            .build();

        skillTreeButtons.add(classBtn);
        this.addRenderableWidget(classBtn);

        // Afficher les infos du joueur
        currentY = yBtn + 80;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        int panelX = (this.width - PANEL_WIDTH) / 2;
        int panelY = (this.height - PANEL_HEIGHT) / 2;

        // Panneau principal
        guiGraphics.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xDD333333);
        guiGraphics.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 2, 0xFF00AAFF); // Bordure top

        // Titre de l'onglet actif
        String tabTitle = currentTab == Tab.COMPETENCES ? "Compétences" : "Arbres de Talents";
        guiGraphics.drawCenteredString(this.font, tabTitle, panelX + PANEL_WIDTH / 2, panelY + 15, 0xFFFFFF);

        if (currentTab == Tab.COMPETENCES) {
            renderCompetencesContent(guiGraphics, panelX, panelY);
        } else {
            renderSkillTreesContent(guiGraphics, panelX, panelY);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderCompetencesContent(GuiGraphics guiGraphics, int panelX, int panelY) {
        SkillData skillData = player.getData(CathayMod.SKILLS);
        ManaData manaData = player.getData(CathayMod.MANA);
        List<ResourceLocation> learnedSkills = skillData.learnedSkills();

        // Afficher les infos de base du joueur
        int textLeft = panelX + 20;
        int y = panelY + 40;

        guiGraphics.drawString(this.font, Component.literal("Nom: " + player.getName().getString()), textLeft, y, 0xFFFFFF);
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.max_mana", (int)manaData.maxMana()), textLeft, y, 0x55FFFF);
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.class", manaData.playerClass().getDisplayName()), textLeft, y, 0xAAAAAA);
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.race", manaData.race().getDisplayName()), textLeft, y, 0xAAAAAA);
        y += 25;

        if (learnedSkills.isEmpty()) {
            guiGraphics.drawCenteredString(
                this.font,
                Component.translatable("gui.cathaymod.no_skills"),
                panelX + PANEL_WIDTH / 2,
                y + 20,
                0x888888
            );
            return;
        }

        // Titres des catégories
        List<ResourceLocation> raceSkillsIds = SkillTreeRegistry.getRaceSkillIds(manaData.race());
        List<ResourceLocation> classSkillsIds = SkillTreeRegistry.getClassSkillIds(manaData.playerClass());

        boolean hasRace = learnedSkills.stream().anyMatch(raceSkillsIds::contains);
        if (hasRace) {
            guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.skills_category_race"), textLeft, y + 5, 0xFFAA00);
            y += 25 + (int)(learnedSkills.stream().filter(raceSkillsIds::contains).count() * 22);
        }

        boolean hasClass = learnedSkills.stream().anyMatch(classSkillsIds::contains);
        if (hasClass) {
            guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.skills_category_class"), textLeft, y + 5, 0xFFAA00);
            y += 25 + (int)(learnedSkills.stream().filter(classSkillsIds::contains).count() * 22);
        }

        boolean hasGeneral = learnedSkills.stream().anyMatch(id -> !raceSkillsIds.contains(id) && !classSkillsIds.contains(id));
        if (hasGeneral) {
            guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.skills_category_general"), textLeft, y + 5, 0xFFAA00);
        }
    }

    private void renderSkillTreesContent(GuiGraphics guiGraphics, int panelX, int panelY) {
        ManaData manaData = player.getData(CathayMod.MANA);

        int textLeft = panelX + 20;
        int y = panelY + 40;

        guiGraphics.drawString(this.font, Component.literal("Nom: " + player.getName().getString()), textLeft, y, 0xFFFFFF);
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.max_mana", (int)manaData.maxMana()), textLeft, y, 0x55FFFF);
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.class", manaData.playerClass().getDisplayName()), textLeft, y, 0xAAAAAA);
        y += 15;
        guiGraphics.drawString(this.font, Component.translatable("gui.cathaymod.profile.race", manaData.race().getDisplayName()), textLeft, y, 0xAAAAAA);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xAA000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
