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

    @Override
    protected void init() {
        super.init();
        
        fr.cathay.mod.attachment.SkillData skillData = player.getData(CathayMod.SKILLS);
        List<ResourceLocation> learnedSkills = skillData.learnedSkills();

        int yOffset = 50;
        for (ResourceLocation effectId : learnedSkills) {
            Optional<Holder.Reference<MobEffect>> effectOptional = BuiltInRegistries.MOB_EFFECT.getHolder(effectId);
            if (effectOptional.isEmpty()) {
                // Si l'effet n'est pas trouvé par son ResourceLocation directement (cas des effets du mod),
                // on essaie de le chercher manuellement ou via le registre.
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
                if (effect == null) continue;
                
                addSkillButtons(effect, effectId, yOffset);
            } else {
                MobEffect effect = effectOptional.get().value();
                addSkillButtons(effect, effectId, yOffset);
            }
            yOffset += 25;
        }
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
                    PacketDistributor.sendToServer(new BindSkillPacket(1, effectId));
                })
                .bounds(this.width / 2 + 25, yOffset, 20, 20)
                .build());

        // Bouton Bind Slot 2
        this.addRenderableWidget(Button.builder(
                Component.literal("2"),
                button -> {
                    PacketDistributor.sendToServer(new BindSkillPacket(2, effectId));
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

        // Si pas de compétences apprises, on affiche le message
        fr.cathay.mod.attachment.SkillData skillData2 = player.getData(CathayMod.SKILLS);
        
        if (skillData2.learnedSkills().isEmpty()) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("gui.cathaymod.no_skills"), this.width / 2, 50, 0xAAAAAA);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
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
