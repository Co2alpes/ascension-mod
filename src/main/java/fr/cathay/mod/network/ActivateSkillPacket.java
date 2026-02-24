package fr.cathay.mod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.SkillData;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import fr.cathay.mod.ManaData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ActivateSkillPacket(ResourceLocation effectId) implements CustomPacketPayload {
    public static final Type<ActivateSkillPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "activate_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActivateSkillPacket> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC,
            ActivateSkillPacket::effectId,
            ActivateSkillPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
            if (effect != null) {
                SkillData skillData = player.getData(CathayMod.SKILLS);
                if (skillData.hasSkill(effect)) {
                    // Gestion de la Concentration de combat (Toggle)
                    if (effectId.equals(CathayMod.COMBAT_FOCUS_EFFECT.getId())) {
                        boolean nowActive = !skillData.isCombatFocusActive();
                        SkillData newSkillData = skillData.setCombatFocusActive(nowActive);
                        player.setData(CathayMod.SKILLS, newSkillData);
                        
                        if (player instanceof ServerPlayer serverPlayer) {
                            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                            if (nowActive) {
                                player.displayClientMessage(Component.literal("Concentration de combat activée."), true);
                            } else {
                                player.displayClientMessage(Component.literal("Concentration de combat désactivée."), true);
                            }
                        }
                        return;
                    }

                    // Gestion de l'Épée Volante (Toggle)
                    if (effectId.equals(CathayMod.FLYING_SWORD_EFFECT.getId())) {
                        ManaData manaData = player.getData(CathayMod.MANA);
                        // Restriction : Première étape (1000+)
                        if (manaData.maxMana() < 1000) {
                            player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_tier", "Première étape"), true);
                            return;
                        }
                        // Restriction : Classe Épéiste
                        if (manaData.playerClass() != ManaData.PlayerClass.SWORDSMAN) {
                            player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.SWORDSMAN.getDisplayName()), true);
                            return;
                        }

                        boolean nowActive = !skillData.isFlyingSwordActive();
                        SkillData newSkillData = skillData.setFlyingSwordActive(nowActive);
                        player.setData(CathayMod.SKILLS, newSkillData);
                        
                        if (player instanceof ServerPlayer serverPlayer) {
                            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                            if (nowActive) {
                                player.displayClientMessage(Component.literal("Épée Volante invoquée."), true);
                            } else {
                                player.displayClientMessage(Component.literal("Épée Volante renvoyée."), true);
                            }
                        }
                        return;
                    }

                    // Les compétences avec effet instantané (comme Blink Strike) doivent être gérées différemment
                    if (effectId.equals(CathayMod.BLINK_STRIKE_EFFECT.getId())) {
                        // On pourrait appeler performBlinkStrike ici, mais le bouton "Activer" 
                        // dans le GUI n'est pas idéal pour une compétence ciblée.
                        // Pour l'instant, on informe le joueur.
                        player.displayClientMessage(Component.literal("Utilisez les touches de raccourci (V ou B) pour cette compétence."), true);
                        return;
                    }

                    ManaData manaData = player.getData(CathayMod.MANA);
                    float cost = 20.0f;

                    if (skillData.getCooldown(effectId) > 0) {
                        player.displayClientMessage(Component.literal("Compétence en recharge !"), true);
                        return;
                    }

                    if (manaData.mana() >= cost) {
                        // Vérification du palier requis
                        String requiredTier = "";
                        float requiredManaMax = 0;
                        
                        if (effectId.equals(CathayMod.BLINK_STRIKE_EFFECT.getId())) {
                            requiredTier = "Deuxième étape";
                            requiredManaMax = 500;
                        } else if (effectId.equals(CathayMod.MULTI_SWORD_STRIKE_EFFECT.getId())) {
                            requiredTier = "Deuxième étape";
                            requiredManaMax = 500;
                        } else if (effectId.equals(CathayMod.MULTI_FIST_STRIKE_EFFECT.getId())) {
                            requiredTier = "Deuxième étape";
                            requiredManaMax = 500;
                        } else if (effectId.equals(CathayMod.QI_SHOT_EFFECT.getId())) {
                            requiredTier = "Ascendant";
                            requiredManaMax = 5000;
                        } else if (effectId.equals(CathayMod.COMBAT_FOCUS_EFFECT.getId())) {
                            // Concentration de combat requiert la Première étape
                            requiredTier = "Première étape";
                            requiredManaMax = 1000;
                        } else if (effectId.equals(CathayMod.REINFORCEMENT_EFFECT.getId())) {
                            // Renforcement requiert la Troisième étape
                            requiredTier = "Troisième étape";
                            requiredManaMax = 100;
                        } else if (effectId.equals(CathayMod.SWORD_REINFORCEMENT_EFFECT.getId())) {
                            // Renforcement d'épée requiert Ascendant
                            requiredTier = "Ascendant";
                            requiredManaMax = 5000;
                        } else if (effectId.equals(CathayMod.FIST_REINFORCEMENT_EFFECT.getId())) {
                            // Renforcement des poings requiert Ascendant
                            requiredTier = "Ascendant";
                            requiredManaMax = 5000;
                        } else {
                            // Force et Vitesse requièrent la Troisième étape
                            requiredTier = "Troisième étape";
                            requiredManaMax = 100;
                        }
                        
                        if (manaData.maxMana() < requiredManaMax) {
                            player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_tier", requiredTier), true);
                            return;
                        }

                        // Vérification des restrictions de Race et Classe
                        if (effectId.equals(CathayMod.BLINK_STRIKE_EFFECT.getId())) {
                            if (manaData.race() != ManaData.Race.DRAGON) {
                                player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_race", ManaData.Race.DRAGON.getDisplayName()), true);
                                return;
                            }
                        } else if (effectId.equals(CathayMod.MULTI_FIST_STRIKE_EFFECT.getId())) {
                            if (manaData.playerClass() != ManaData.PlayerClass.MARTIAL_ARTIST) {
                                player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.MARTIAL_ARTIST.getDisplayName()), true);
                                return;
                            }
                        } else if (effectId.equals(CathayMod.QI_SHOT_EFFECT.getId())) {
                            if (manaData.playerClass() != ManaData.PlayerClass.MARTIAL_ARTIST) {
                                player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.MARTIAL_ARTIST.getDisplayName()), true);
                                return;
                            }
                        } else if (effectId.equals(CathayMod.FIST_REINFORCEMENT_EFFECT.getId())) {
                            if (manaData.playerClass() != ManaData.PlayerClass.MARTIAL_ARTIST) {
                                player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.MARTIAL_ARTIST.getDisplayName()), true);
                                return;
                            }
                        } else if (effectId.equals(CathayMod.SWORD_REINFORCEMENT_EFFECT.getId())) {
                            if (manaData.playerClass() != ManaData.PlayerClass.MARTIAL_ARTIST) {
                                player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.MARTIAL_ARTIST.getDisplayName()), true);
                                return;
                            }
                        } else if (effectId.equals(CathayMod.COMBAT_FOCUS_EFFECT.getId())) {
                            if (manaData.playerClass() != ManaData.PlayerClass.MARTIAL_ARTIST) {
                                player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.MARTIAL_ARTIST.getDisplayName()), true);
                                return;
                            }
                        }

                        // Consommer le mana
                        ManaData newManaData = manaData.subtract(cost);
                        player.setData(CathayMod.MANA, newManaData);
                        
                        // Appliquer le cooldown
                        SkillData newSkillData = skillData.setCooldown(effectId, 300);
                        player.setData(CathayMod.SKILLS, newSkillData);

                        if (player instanceof ServerPlayer serverPlayer) {
                            PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(newManaData));
                            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                        }

                        // Appliquer l'effet (10 secondes)
                        player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), 200, 0, false, false, true));
                    } else {
                        player.displayClientMessage(Component.literal("Pas assez de mana !"), true);
                    }
                }
            }
        });
    }
}
