package fr.cathay.mod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.SkillData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import fr.cathay.mod.ManaData;
import fr.cathay.mod.network.SyncManaPacket;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.Entity;

public record UseBoundSkillPacket(int slot) implements CustomPacketPayload {
    public static final Type<UseBoundSkillPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "use_bound_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UseBoundSkillPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            UseBoundSkillPacket::slot,
            UseBoundSkillPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            SkillData skillData = player.getData(CathayMod.SKILLS);
            ResourceLocation effectId = skillData.bindings().get(slot);
            
            if (effectId != null) {
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
                if (effect != null && skillData.hasSkill(effect)) {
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

                    ManaData manaData = player.getData(CathayMod.MANA);
                    float cost = 20.0f; // Coût fixe pour l'exemple

                        if (skillData.getCooldown(effectId) > 0) {
                            player.displayClientMessage(Component.literal("Compétence en recharge ! (" + (skillData.getCooldown(effectId) / 20 + 1) + "s)"), true);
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
                            } else if (effectId.equals(CathayMod.SWORD_REINFORCEMENT_EFFECT.getId())) {
                                // Renforcement d'épée requiert Ascendant
                                requiredTier = "Ascendant";
                                requiredManaMax = 5000;
                            } else if (effectId.equals(CathayMod.FIST_REINFORCEMENT_EFFECT.getId())) {
                                // Renforcement des poings requiert Ascendant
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
                            } else if (effectId.equals(CathayMod.MULTI_SWORD_STRIKE_EFFECT.getId())) {
                                if (manaData.playerClass() != ManaData.PlayerClass.MARTIAL_ARTIST) {
                                    player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.MARTIAL_ARTIST.getDisplayName()), true);
                                    return;
                                }
                                if (!(player.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem)) {
                                    player.displayClientMessage(Component.literal("Vous devez tenir une épée !"), true);
                                    return;
                                }
                            } else if (effectId.equals(CathayMod.MULTI_FIST_STRIKE_EFFECT.getId())) {
                                if (manaData.playerClass() != ManaData.PlayerClass.MARTIAL_ARTIST) {
                                    player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", ManaData.PlayerClass.MARTIAL_ARTIST.getDisplayName()), true);
                                    return;
                                }
                                if (!player.getMainHandItem().isEmpty()) {
                                    player.displayClientMessage(Component.literal("Vos mains doivent être vides !"), true);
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
                                if (!player.getMainHandItem().isEmpty()) {
                                    player.displayClientMessage(Component.literal("Vos mains doivent être vides !"), true);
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

                            // Logique spécifique aux compétences
                            boolean success = true;
                            if (effectId.equals(CathayMod.BLINK_STRIKE_EFFECT.getId())) {
                                success = performBlinkStrike(player);
                            } else if (effectId.equals(CathayMod.MULTI_SWORD_STRIKE_EFFECT.getId())) {
                                success = true;
                                player.addEffect(new MobEffectInstance(CathayMod.MULTI_SWORD_STRIKE_EFFECT, 30, 0, false, false, true));
                                // On lance les 6 coups (par exemple toutes les 5 ticks -> 30 ticks total)
                                SkillData newSkillData = skillData.startMultiStrike(30);
                                player.setData(CathayMod.SKILLS, newSkillData);
                                skillData = newSkillData; // Mettre à jour pour la suite (cooldown etc)
                            } else if (effectId.equals(CathayMod.MULTI_FIST_STRIKE_EFFECT.getId())) {
                                success = true;
                                player.addEffect(new MobEffectInstance(CathayMod.MULTI_FIST_STRIKE_EFFECT, 30, 0, false, false, true));
                                // On lance les 6 coups
                                SkillData newSkillData = skillData.startMultiFistStrike(30);
                                player.setData(CathayMod.SKILLS, newSkillData);
                                skillData = newSkillData;
                            } else if (effectId.equals(CathayMod.QI_SHOT_EFFECT.getId())) {
                                success = true;
                                if (!player.level().isClientSide) {
                                    fr.cathay.mod.entity.QiShotEntity qiShot = new fr.cathay.mod.entity.QiShotEntity(player.level(), player);
                                    Vec3 look = player.getLookAngle();
                                    qiShot.setDeltaMovement(look.scale(1.0));
                                    player.level().addFreshEntity(qiShot);
                                }
                            } else if (effectId.equals(CathayMod.SWORD_REINFORCEMENT_EFFECT.getId())) {
                                success = true;
                                player.addEffect(new MobEffectInstance(CathayMod.SWORD_REINFORCEMENT_EFFECT, 300, 0, false, false, true));
                                SkillData newSkillData = skillData.startSwordReinforcement(300);
                                player.setData(CathayMod.SKILLS, newSkillData);
                                skillData = newSkillData;
                            } else if (effectId.equals(CathayMod.FIST_REINFORCEMENT_EFFECT.getId())) {
                                success = true;
                                player.addEffect(new MobEffectInstance(CathayMod.FIST_REINFORCEMENT_EFFECT, 300, 0, false, false, true));
                                SkillData newSkillData = skillData.startFistReinforcement(300);
                                player.setData(CathayMod.SKILLS, newSkillData);
                                skillData = newSkillData;
                            } else {
                                // Activer l'effet standard (10 secondes = 200 ticks)
                                player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), 200, 0, false, false, true));
                            }

                            if (success) {
                                // Consommer le mana
                                ManaData newManaData = manaData.subtract(cost);
                                player.setData(CathayMod.MANA, newManaData);
                                
                                // Appliquer le cooldown (15 secondes = 300 ticks)
                                SkillData newSkillData = skillData.setCooldown(effectId, 300);
                                player.setData(CathayMod.SKILLS, newSkillData);

                                if (player instanceof ServerPlayer serverPlayer) {
                                    PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(newManaData));
                                    PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                                }
                            }
                        } else {
                            player.displayClientMessage(Component.literal("Pas assez de mana !"), true);
                        }
                }
            }
        });
    }

    private boolean performBlinkStrike(Player player) {
        double range = 10.0;
        Vec3 eyePos = player.getEyePosition();
        Vec3 viewVector = player.getViewVector(1.0F);
        Vec3 endPos = eyePos.add(viewVector.x * range, viewVector.y * range, viewVector.z * range);
        
        EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(
                player.level(),
                player,
                eyePos,
                endPos,
                player.getBoundingBox().expandTowards(viewVector.scale(range)).inflate(1.0D),
                entity -> entity instanceof LivingEntity && !entity.isSpectator() && entity.isPickable()
        );

        if (hitResult != null && hitResult.getEntity() instanceof LivingEntity target) {
            // Téléporter derrière ou à côté de la cible
            Vec3 targetPos = target.position();
            Vec3 direction = player.position().subtract(targetPos).normalize();
            Vec3 teleportPos = targetPos.add(direction.scale(1.5)); // 1.5 blocks de distance

            player.teleportTo(teleportPos.x, teleportPos.y, teleportPos.z);
            
            // Calculer les dégâts : 10.0 de base + dégâts de l'objet en main
            float baseDamage = 10.0F;
            float weaponDamage = 0.0F;
            
            ItemStack mainHandItem = player.getMainHandItem();
            if (!mainHandItem.isEmpty()) {
                // Récupérer les dégâts de l'objet via les attributs
                weaponDamage = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
                // On soustrait 1.0 car la valeur d'attribut inclut les dégâts de base de la main nue (1.0)
                // Mais pour être plus précis et ne pas se tromper si d'autres bonus sont présents,
                // on pourrait utiliser l'attribut de l'item lui même, mais getAttributeValue sur le joueur est plus complet (potions, etc.)
            }
            
            target.hurt(player.damageSources().playerAttack(player), baseDamage + weaponDamage);
            
            player.displayClientMessage(Component.literal("Blink Strike !"), true);
            return true;
        } else {
            player.displayClientMessage(Component.literal("Aucune cible à portée !"), true);
            return false;
        }
    }
}
