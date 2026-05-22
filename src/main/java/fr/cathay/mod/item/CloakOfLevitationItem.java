package fr.cathay.mod.item;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cape de Lévitation (Armure de type plastron en cuir)
 * - Effet passif : Permet de planer (chute lente)
 * - Effet actif : Vol créatif avec consommation de mana
 */
public class CloakOfLevitationItem extends ArmorItem {
    private static final float MANA_COST_PER_TICK = 0.5f; // 0.5 mana par tick (10 mana/seconde)
    private static final String ACTIVE_KEY = "CloakActive";
    private static final String WAS_EQUIPPED_KEY = "WasEquipped";

    public CloakOfLevitationItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);

        if (!(entity instanceof Player player)) return;

        boolean isEquipped = player.getItemBySlot(EquipmentSlot.CHEST).equals(stack);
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
            // Ajouter le sort de vol au menu K
            SkillData skillData = player.getData(CathayMod.SKILLS);
            ResourceLocation cloakFlightId = BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.CLOAK_FLIGHT_EFFECT.get());

            if (cloakFlightId != null && !skillData.hasSkill(CathayMod.CLOAK_FLIGHT_EFFECT.get())) {
                SkillData newSkillData = skillData.learn(CathayMod.CLOAK_FLIGHT_EFFECT.get());
                player.setData(CathayMod.SKILLS, newSkillData);

                if (player instanceof ServerPlayer serverPlayer) {
                    PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                }

                player.displayClientMessage(Component.literal("Cape de Lévitation équipée ! Sort de vol disponible."), true);
            }
        }
    }

    private void onUnequipped(Player player, ItemStack stack) {
        if (!player.level().isClientSide) {
            // Désactiver le vol si actif
            if (isActive(stack) && player instanceof ServerPlayer serverPlayer) {
                setActive(stack, false);
                serverPlayer.getAbilities().mayfly = false;
                serverPlayer.getAbilities().flying = false;
                serverPlayer.onUpdateAbilities();
            }

            // Retirer le sort du menu K
            SkillData skillData = player.getData(CathayMod.SKILLS);
            ResourceLocation cloakFlightId = BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.CLOAK_FLIGHT_EFFECT.get());

            if (cloakFlightId != null && skillData.hasSkill(CathayMod.CLOAK_FLIGHT_EFFECT.get())) {
                SkillData newSkillData = skillData.forget(CathayMod.CLOAK_FLIGHT_EFFECT.get());
                player.setData(CathayMod.SKILLS, newSkillData);

                if (player instanceof ServerPlayer serverPlayer) {
                    PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                }

                player.displayClientMessage(Component.literal("Cape de Lévitation retirée."), true);
            }
        }
    }

    public void onEquippedTick(Level level, Player player, ItemStack stack) {
        if (level.isClientSide) return;

        boolean isActive = isActive(stack);

        if (isActive) {
            // Mode vol créatif activé - consommer du mana
            ManaData manaData = player.getData(CathayMod.MANA);

            if (manaData.mana() >= MANA_COST_PER_TICK) {
                // Consommer le mana
                ManaData newManaData = manaData.subtract(MANA_COST_PER_TICK);
                player.setData(CathayMod.MANA, newManaData);

                if (player instanceof ServerPlayer serverPlayer) {
                    PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(newManaData));

                    // Activer le vol si pas déjà actif
                    if (!serverPlayer.getAbilities().mayfly) {
                        serverPlayer.getAbilities().mayfly = true;
                        serverPlayer.onUpdateAbilities();
                    }

                    // Effets visuels du vol actif (toutes les 5 ticks)
                    if (level.getGameTime() % 5 == 0 && level instanceof ServerLevel serverLevel) {
                        // Particules dorées magiques autour du joueur
                        for (int i = 0; i < 3; i++) {
                            double offsetX = (player.getRandom().nextDouble() - 0.5) * 1.5;
                            double offsetY = player.getRandom().nextDouble() * 2;
                            double offsetZ = (player.getRandom().nextDouble() - 0.5) * 1.5;

                            serverLevel.sendParticles(ParticleTypes.END_ROD,
                                player.getX() + offsetX,
                                player.getY() + offsetY,
                                player.getZ() + offsetZ,
                                1, 0, 0, 0, 0.02);

                            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                                player.getX() + offsetX,
                                player.getY() + offsetY,
                                player.getZ() + offsetZ,
                                1, 0, 0.05, 0, 0.05);
                        }
                    }
                }
            } else {
                // Plus de mana - désactiver le vol
                setActive(stack, false);
                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.getAbilities().mayfly = false;
                    serverPlayer.getAbilities().flying = false;
                    serverPlayer.onUpdateAbilities();
                }
                player.displayClientMessage(Component.literal("Mana épuisé ! Vol désactivé."), true);
            }
        } else {
            // Mode passif : effet de planer (chute lente)
            if (!player.onGround() && player.getDeltaMovement().y < 0) {
                // Ralentir la chute
                player.setDeltaMovement(
                    player.getDeltaMovement().x,
                    Math.max(player.getDeltaMovement().y, -0.3), // Vitesse de chute maximale
                    player.getDeltaMovement().z
                );

                // Réduire les dégâts de chute
                player.fallDistance = 0;

                // Effets visuels du planer passif (toutes les 10 ticks)
                if (level.getGameTime() % 10 == 0 && level instanceof ServerLevel serverLevel) {
                    // Particules bleues claires pour le planer
                    serverLevel.sendParticles(ParticleTypes.CLOUD,
                        player.getX(),
                        player.getY() + 0.2,
                        player.getZ(),
                        2, 0.3, 0.1, 0.3, 0.02);

                    serverLevel.sendParticles(ParticleTypes.DOLPHIN,
                        player.getX(),
                        player.getY() + 0.5,
                        player.getZ(),
                        1, 0.2, 0.2, 0.2, 0.1);
                }
            }
        }
    }

    public boolean isToggleable() {
        return true;
    }

    public boolean toggle(Player player, ItemStack stack, boolean active) {
        if (active) {
            // Vérifier qu'il y a assez de mana pour activer
            ManaData manaData = player.getData(CathayMod.MANA);
            if (manaData.mana() < MANA_COST_PER_TICK * 20) { // Au moins 1 seconde de vol
                player.displayClientMessage(Component.literal("Pas assez de mana !"), true);
                return false;
            }

            setActive(stack, true);
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.getAbilities().mayfly = true;
                serverPlayer.onUpdateAbilities();

                // Effets visuels d'activation
                if (player.level() instanceof ServerLevel serverLevel) {
                    // Explosion de particules dorées
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        30, 0.5, 0.5, 0.5, 0.1);

                    serverLevel.sendParticles(ParticleTypes.ENCHANT,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        20, 0.3, 0.8, 0.3, 0.5);

                    serverLevel.sendParticles(ParticleTypes.GLOW,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        15, 0.4, 0.6, 0.4, 0.05);
                }

                // Son d'activation magique
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.5f);
            }
            player.displayClientMessage(Component.literal("Envol Mystique activé !"), true);
            return true;
        } else {
            setActive(stack, false);
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.getAbilities().mayfly = false;
                serverPlayer.getAbilities().flying = false;
                serverPlayer.onUpdateAbilities();

                // Effets visuels de désactivation
                if (player.level() instanceof ServerLevel serverLevel) {
                    // Particules qui descendent
                    serverLevel.sendParticles(ParticleTypes.CLOUD,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        20, 0.3, 0.5, 0.3, 0.05);

                    serverLevel.sendParticles(ParticleTypes.POOF,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        10, 0.2, 0.3, 0.2, 0.02);
                }

                // Son de désactivation
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.5f, 1.2f);
            }
            player.displayClientMessage(Component.literal("Envol Mystique désactivé."), true);
            return true;
        }
    }

    public boolean isActive(ItemStack stack) {
        return stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY)
            .copyTag()
            .getBoolean(ACTIVE_KEY);
    }

    private void setActive(ItemStack stack, boolean active) {
        stack.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY,
            data -> data.update(tag -> tag.putBoolean(ACTIVE_KEY, active)));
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
