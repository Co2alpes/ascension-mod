package fr.cathay.mod.item;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import fr.cathay.mod.entity.TimeRestorationZoneEntity;
import fr.cathay.mod.network.SyncManaPacket;
import fr.cathay.mod.network.SyncSkillsPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * L'Œil d'Agamotto (Casque)
 * - Effet passif : Régénération accélérée
 * - Effet actif 1 : Restauration Temporelle (zone qui peut revenir à l'état initial)
 * - Effet actif 2 : Retour dans le Passé Personnel (sauvegarde position/PV, restaure à la mort ou réactivation)
 * - Effet actif 3 : Manipulation Temporelle (accélère ou inverse le temps : bébés↔adultes, crops, cuivre...)
 */
public class EyeOfAgamottoItem extends ArmorItem {
    private static final String WAS_EQUIPPED_KEY = "WasEquipped";
    private static final int REGENERATION_INTERVAL = 40; // Toutes les 2 secondes

    public EyeOfAgamottoItem(Properties properties) {
        super(ArmorMaterials.DIAMOND, Type.HELMET, properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);

        if (!(entity instanceof Player player)) return;

        boolean isEquipped = player.getItemBySlot(EquipmentSlot.HEAD).equals(stack);
        boolean wasEquipped = wasEquipped(stack);

        // Détecter l'équipement
        if (isEquipped && !wasEquipped) {
            onEquipped(player, stack);
            setWasEquipped(stack, true);
        }
        // Détecter le déséquipement
        else if (!isEquipped && wasEquipped) {
            onUnequipped(player, stack);
            setWasEquipped(stack, false);
        }

        // Appliquer les effets si équipé
        if (isEquipped) {
            onEquippedTick(level, player, stack);
        }
    }

    private void onEquipped(Player player, ItemStack stack) {
        if (!player.level().isClientSide) {
            SkillData skillData = player.getData(CathayMod.SKILLS);
            SkillData newSkillData = skillData;
            boolean skillsAdded = false;

            // Ajouter le sort de restauration temporelle au menu K
            ResourceLocation timeRestorationId = BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.TIME_RESTORATION_EFFECT.get());
            if (timeRestorationId != null && !skillData.hasSkill(CathayMod.TIME_RESTORATION_EFFECT.get())) {
                newSkillData = newSkillData.learn(CathayMod.TIME_RESTORATION_EFFECT.get());
                skillsAdded = true;
            }

            // Ajouter le sort de retour dans le passé personnel au menu K
            ResourceLocation personalTimeRewindId = BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.PERSONAL_TIME_REWIND_EFFECT.get());
            if (personalTimeRewindId != null && !newSkillData.hasSkill(CathayMod.PERSONAL_TIME_REWIND_EFFECT.get())) {
                newSkillData = newSkillData.learn(CathayMod.PERSONAL_TIME_REWIND_EFFECT.get());
                skillsAdded = true;
            }

            // Ajouter le sort de manipulation temporelle au menu K
            ResourceLocation temporalManipulationId = BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.TEMPORAL_MANIPULATION_EFFECT.get());
            if (temporalManipulationId != null && !newSkillData.hasSkill(CathayMod.TEMPORAL_MANIPULATION_EFFECT.get())) {
                newSkillData = newSkillData.learn(CathayMod.TEMPORAL_MANIPULATION_EFFECT.get());
                skillsAdded = true;
            }

            if (skillsAdded) {
                player.setData(CathayMod.SKILLS, newSkillData);

                if (player instanceof ServerPlayer serverPlayer) {
                    PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                }

                player.displayClientMessage(Component.literal("Œil d'Agamotto équipé ! Sorts de manipulation temporelle disponibles."), true);
            }
        }
    }

    private void onUnequipped(Player player, ItemStack stack) {
        if (!player.level().isClientSide) {
            SkillData skillData = player.getData(CathayMod.SKILLS);
            SkillData newSkillData = skillData;
            boolean skillsRemoved = false;

            // Retirer le sort de restauration temporelle du menu K
            ResourceLocation timeRestorationId = BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.TIME_RESTORATION_EFFECT.get());
            if (timeRestorationId != null && skillData.hasSkill(CathayMod.TIME_RESTORATION_EFFECT.get())) {
                newSkillData = newSkillData.forget(CathayMod.TIME_RESTORATION_EFFECT.get());
                skillsRemoved = true;
            }

            // Retirer le sort de retour dans le passé personnel du menu K
            ResourceLocation personalTimeRewindId = BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.PERSONAL_TIME_REWIND_EFFECT.get());
            if (personalTimeRewindId != null && newSkillData.hasSkill(CathayMod.PERSONAL_TIME_REWIND_EFFECT.get())) {
                newSkillData = newSkillData.forget(CathayMod.PERSONAL_TIME_REWIND_EFFECT.get());
                skillsRemoved = true;
            }

            // Retirer le sort de manipulation temporelle du menu K
            ResourceLocation temporalManipulationId = BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.TEMPORAL_MANIPULATION_EFFECT.get());
            if (temporalManipulationId != null && newSkillData.hasSkill(CathayMod.TEMPORAL_MANIPULATION_EFFECT.get())) {
                newSkillData = newSkillData.forget(CathayMod.TEMPORAL_MANIPULATION_EFFECT.get());
                skillsRemoved = true;
            }

            if (skillsRemoved) {
                player.setData(CathayMod.SKILLS, newSkillData);

                if (player instanceof ServerPlayer serverPlayer) {
                    PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                }

                player.displayClientMessage(Component.literal("Œil d'Agamotto retiré."), true);
            }

            // Désactiver le retour dans le passé s'il est actif
            if (player.hasEffect(CathayMod.PERSONAL_TIME_REWIND_EFFECT)) {
                player.removeEffect(CathayMod.PERSONAL_TIME_REWIND_EFFECT);
                // Nettoyer les données sauvegardées
                net.minecraft.nbt.CompoundTag data = player.getPersistentData();
                data.remove("TimeRewindX");
                data.remove("TimeRewindY");
                data.remove("TimeRewindZ");
                data.remove("TimeRewindHealth");
            }
        }
    }

    private void onEquippedTick(Level level, Player player, ItemStack stack) {
        if (level.isClientSide) return;

        // Effet passif : Régénération accélérée
        if (level.getGameTime() % REGENERATION_INTERVAL == 0) {
            // Appliquer un effet de régénération II (plus puissant que la régénération normale)
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, false, false, false));
        }
    }

    private boolean wasEquipped(ItemStack stack) {
        return stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY)
            .copyTag()
            .getBoolean(WAS_EQUIPPED_KEY);
    }

    private void setWasEquipped(ItemStack stack, boolean wasEquipped) {
        stack.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY,
            data -> data.update(tag -> tag.putBoolean(WAS_EQUIPPED_KEY, wasEquipped)));
    }
}
