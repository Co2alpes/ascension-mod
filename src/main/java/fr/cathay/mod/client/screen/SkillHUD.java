package fr.cathay.mod.client.screen;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.Map;

@EventBusSubscriber(modid = CathayMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class SkillHUD {

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) {
            return;
        }

        SkillData skillData = mc.player.getData(CathayMod.SKILLS);
        Map<Integer, ResourceLocation> bindings = skillData.bindings();

        GuiGraphics guiGraphics = event.getGuiGraphics();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        
        // Affichage de la barre de mana
        ManaData manaData = mc.player.getData(CathayMod.MANA);
        
        // Positionnement en bas à droite
        int manaBarWidth = 100;
        int manaBarHeight = 8;
        int margin = 10;
        int manaX = screenWidth - manaBarWidth - margin;
        int manaY = screenHeight - 20;
        
        // Fond de la barre (gris/noir)
        guiGraphics.fill(manaX - 1, manaY - 1, manaX + manaBarWidth + 1, manaY + manaBarHeight + 1, 0xFF000000);
        // Barre actuelle (bleue)
        int currentManaWidth = (int) ((manaData.mana() / manaData.maxMana()) * manaBarWidth);
        guiGraphics.fill(manaX, manaY, manaX + currentManaWidth, manaY + manaBarHeight, 0xFF0000FF);
        
        // Texte du mana (centré sur la barre)
        String manaText = String.format("%.0f/%.0f", manaData.mana(), manaData.maxMana());
        int textWidth = mc.font.width(manaText);
        guiGraphics.drawString(mc.font, Component.literal(manaText), manaX + (manaBarWidth / 2) - (textWidth / 2), manaY, 0xFFFFFF);

        // Affichage du palier de mana (au dessus de la barre)
        String tierName = manaData.getTierName();
        int tierWidth = mc.font.width(tierName);
        guiGraphics.drawString(mc.font, Component.literal(tierName), manaX + (manaBarWidth / 2) - (tierWidth / 2), manaY - 10, 0xAAAAAA);

        if (skillData.isMeditating()) {
            String meditatingText = "Méditation...";
            int medWidth = mc.font.width(meditatingText);
            guiGraphics.drawString(mc.font, Component.literal(meditatingText), manaX + (manaBarWidth / 2) - (medWidth / 2), manaY - 20, 0x00FF00);
        }

        if (bindings.isEmpty()) {
            return;
        }

        int y = screenHeight - 40;
        int x = 10;

        guiGraphics.drawString(mc.font, Component.literal("Compétences :"), x, y - 15, 0xFFFFFF);

        for (int slot = 1; slot <= 2; slot++) {
            ResourceLocation effectId = bindings.get(slot);
            if (effectId != null) {
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
                if (effect != null) {
                    String keyName = slot == 1 ? CathayMod.SKILL_SLOT_1.getTranslatedKeyMessage().getString() : CathayMod.SKILL_SLOT_2.getTranslatedKeyMessage().getString();
                    Component text = Component.literal("[" + keyName + "] ")
                            .append(effect.getDisplayName());
                    
                    int cooldown = skillData.getCooldown(effectId);
                    if (cooldown > 0) {
                        text = text.copy().append(Component.literal(String.format(" (%ds)", cooldown / 20 + 1)));
                        guiGraphics.drawString(mc.font, text, x, y, 0xFF0000); // Rouge si en cooldown
                    } else {
                        guiGraphics.drawString(mc.font, text, x, y, 0x00FF00); // Vert si disponible
                    }
                    y += 12;
                }
            }
        }

        // Affichage du cooldown de l'arme à droite
        ItemStack mainHandItem = mc.player.getMainHandItem();
        if (!mainHandItem.isEmpty()) {
            float cooldownPercent = mc.player.getCooldowns().getCooldownPercent(mainHandItem.getItem(), event.getPartialTick().getGameTimeDeltaTicks());
            
            // Si l'item n'a pas de cooldown via getCooldownPercent (qui peut être capricieux selon l'implémentation),
            // on pourrait aussi vérifier si c'est un de nos items et si on gère le cooldown différemment.
            // Mais normalement getCooldowns().addCooldown() devrait suffire pour getCooldownPercent.

            if (cooldownPercent > 0) {
                String itemName = mainHandItem.getHoverName().getString();
                Component itemCooldownText = Component.literal(itemName + " : en recharge");
                int itemTextWidth = mc.font.width(itemCooldownText);
                int itemX = screenWidth - itemTextWidth - 10;
                int itemY = screenHeight - 80; // Remonté pour éviter la barre de mana
                
                // Fond pour la lisibilité
                guiGraphics.fill(itemX - 2, itemY - 2, screenWidth - 5, itemY + 15, 0x88000000);
                
                guiGraphics.drawString(mc.font, itemCooldownText, itemX, itemY, 0xFF0000);
                
                // Petite barre de progression sous le texte
                int barWidth = itemTextWidth;
                int barHeight = 2;
                guiGraphics.fill(itemX, itemY + 11, itemX + barWidth, itemY + 11 + barHeight, 0xFF555555);
                guiGraphics.fill(itemX, itemY + 11, itemX + (int)(barWidth * cooldownPercent), itemY + 11 + barHeight, 0xFFFF0000);
            }
        }
    }
}
