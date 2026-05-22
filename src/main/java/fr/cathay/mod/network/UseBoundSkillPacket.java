package fr.cathay.mod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.core.particles.ParticleTypes;
import java.util.List;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.network.SyncManaPacket;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.Entity;
import java.util.UUID;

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

    private static LivingEntity findLookTarget(Player player, double maxDistance) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 endPos = eyePos.add(lookVec.scale(maxDistance));

        EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(
            player.level(),
            player,
            eyePos,
            endPos,
            new AABB(eyePos, endPos).inflate(1.0),
            entity -> entity instanceof LivingEntity && entity != player && entity.isAlive()
        );

        if (hitResult != null && hitResult.getEntity() instanceof LivingEntity target) {
            return target;
        }
        return null;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            SkillData skillData = player.getData(CathayMod.SKILLS);
            ResourceLocation effectId = skillData.bindings().get(slot);

            if (effectId != null) {
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
                if (effect != null && skillData.hasSkill(effect)) {
                    // Si le joueur est en projection astrale, seul le sort de projection astrale peut être utilisé
                    if (player.hasEffect(CathayMod.ASTRAL_PROJECTION_EFFECT)) {
                        if (!effectId.equals(CathayMod.ASTRAL_PROJECTION_EFFECT.getId())) {
                            player.displayClientMessage(Component.literal("Impossible d'utiliser ce pouvoir en projection astrale !"), true);
                            return;
                        }
                    }
                    // Gestion du Vol de la Cape de Lévitation (Toggle)
                    if (effectId.equals(CathayMod.CLOAK_FLIGHT_EFFECT.getId())) {
                        // Vérifier que le joueur porte la Cape de Lévitation
                        ItemStack chestStack = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
                        if (!chestStack.isEmpty() && chestStack.getItem() instanceof fr.cathay.mod.item.CloakOfLevitationItem cloak) {
                            // Toggle l'état actif de la cape
                            boolean currentlyActive = cloak.isActive(chestStack);
                            cloak.toggle(player, chestStack, !currentlyActive);
                        } else {
                            player.displayClientMessage(Component.literal("Vous devez porter la Cape de Lévitation !"), true);
                        }
                        return;
                    }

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
                            // Cooldown actif, ne rien faire
                            return;
                        }

                        if (manaData.mana() >= cost) {
                            // Éclat Perforant : Canalisation
                            if (effectId.equals(CathayMod.METAL_SPIKE_EFFECT.getId())) {
                                SkillData newSkillData = skillData.setChanneling(effectId);
                                player.setData(CathayMod.SKILLS, newSkillData);
                                if (player instanceof ServerPlayer serverPlayer) {
                                    PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                                }
                                player.displayClientMessage(Component.literal("Éclat Perforant activé !"), true);
                                return;
                            }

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
                            } else if (effectId.equals(CathayMod.LEAD_SKIN_EFFECT.getId())) {
                                requiredTier = "Deuxième étape";
                                requiredManaMax = 500;
                            } else if (effectId.equals(CathayMod.METAL_SPIKE_EFFECT.getId())) {
                                requiredTier = "Deuxième étape";
                                requiredManaMax = 500;
                            } else if (effectId.equals(CathayMod.RUST_EFFECT.getId())) {
                                requiredTier = "Deuxième étape";
                                requiredManaMax = 500;
                            } else if (effectId.equals(CathayMod.GOLD_TRANSMUTATION_EFFECT.getId())) {
                                requiredTier = "Première étape";
                                requiredManaMax = 1000;
                            } else if (effectId.equals(CathayMod.TRANSMUTATION_EFFECT.getId())) {
                                requiredTier = "Troisième étape";
                                requiredManaMax = 100;
                            } else if (effectId.equals(CathayMod.FIREBALL_EFFECT.getId())) {
                                requiredTier = "Première étape";
                                requiredManaMax = 1000;
                            } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                                requiredTier = "Deuxième étape";
                                requiredManaMax = 500;
                            } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                                requiredTier = "Deuxième étape";
                                requiredManaMax = 500;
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
                            } else if (effectId.equals(CathayMod.MIRROR_DIMENSION_EFFECT.getId())) {
                                // Dimension Miroir - pouvoir ultime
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
                            } else if (effectId.equals(CathayMod.RUST_EFFECT.getId())) {
                                if (manaData.playerClass() != ManaData.PlayerClass.METAL_MAGE) {
                                    player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", "Mage de Métal"), true);
                                    return;
                                }
                            } else if (effectId.equals(CathayMod.GOLD_TRANSMUTATION_EFFECT.getId())) {
                                if (manaData.playerClass() != ManaData.PlayerClass.METAL_MAGE) {
                                    player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", "Mage de Métal"), true);
                                    return;
                                }
                            } else if (effectId.equals(CathayMod.TRANSMUTATION_EFFECT.getId())) {
                                if (manaData.playerClass() != ManaData.PlayerClass.METAL_MAGE) {
                                    player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", "Mage de Métal"), true);
                                    return;
                                }
                            } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                                if (manaData.playerClass() != ManaData.PlayerClass.FIRE_MAGE) {
                                    player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", "Mage de Feu"), true);
                                    return;
                                }
                            } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                                if (manaData.playerClass() != ManaData.PlayerClass.FIRE_MAGE) {
                                    player.displayClientMessage(Component.translatable("message.cathaymod.insufficient_class", "Mage de Feu"), true);
                                    return;
                                }
                            }

                            // Logique spécifique aux compétences
                            boolean success = true;
                            if (effectId.equals(CathayMod.BLINK_STRIKE_EFFECT.getId())) {
                                success = performBlinkStrike(player);
                            } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                                player.displayClientMessage(Component.literal("Souffle du Dragon !"), true);
                                if (!player.level().isClientSide) {
                                    SkillData newSkillData = skillData.startDragonBreath(100); // 5 secondes
                                    player.setData(CathayMod.SKILLS, newSkillData);
                                    skillData = newSkillData; // Mettre à jour pour la suite (cooldown etc)
                                    if (player instanceof ServerPlayer serverPlayer) {
                                        PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                                    }

                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                        SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.0f, 0.8f);

                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        serverLevel.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
                                    }
                                }
                                success = true;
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

                                    // Trouver la cible regardée et notifier les clones
                                    LivingEntity target = findLookTarget(player, 20.0);
                                    if (target != null) {
                                        fr.cathay.mod.entity.CloneEntity.notifySkillUsed(player.level(), player.getUUID(), effectId, target);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.LIGHTNING_STRIKE_EFFECT.getId())) {
                                // Activation uniquement (pas de désactivation manuelle)
                                if (!skillData.isLightningStrikeActive()) {
                                    // Activation: trouver la cible la plus proche
                                    double searchRadius = 20.0;
                                    List<LivingEntity> nearbyEntities = player.level().getEntitiesOfClass(LivingEntity.class,
                                        player.getBoundingBox().inflate(searchRadius),
                                        e -> e != player && e.isAlive() && !e.isAlliedTo(player));

                                    LivingEntity closestTarget = null;
                                    double minDist = Double.MAX_VALUE;
                                    for (LivingEntity entity : nearbyEntities) {
                                        double dist = player.distanceToSqr(entity);
                                        if (dist < minDist) {
                                            minDist = dist;
                                            closestTarget = entity;
                                        }
                                    }

                                    if (closestTarget != null) {
                                        // Verrouiller la cible et activer pour 5 secondes
                                        SkillData newSkillData = skillData.setLightningStrikeTarget(closestTarget.getUUID())
                                            .setLightningStrikeActive(true);
                                        player.setData(CathayMod.SKILLS, newSkillData);
                                        if (player instanceof ServerPlayer serverPlayer) {
                                            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                                        }
                                        player.displayClientMessage(Component.literal("Frappe d'Éclair activée !"), true);
                                    } else {
                                        player.displayClientMessage(Component.literal("Aucune cible à portée !"), true);
                                    }
                                }
                                return;
                            } else if (effectId.equals(CathayMod.STORM_EFFECT.getId())) {
                                // Tempête : zone persistante pendant 10 secondes
                                success = true;
                                if (player.level() instanceof ServerLevel serverLevel) {
                                    // Obtenir la position ciblée par le joueur
                                    Vec3 start = player.getEyePosition();
                                    Vec3 look = player.getLookAngle();
                                    Vec3 end = start.add(look.scale(20.0));

                                    net.minecraft.world.level.ClipContext clipContext = new net.minecraft.world.level.ClipContext(
                                        start, end,
                                        net.minecraft.world.level.ClipContext.Block.OUTLINE,
                                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                                        player
                                    );
                                    net.minecraft.world.phys.BlockHitResult hitResult = player.level().clip(clipContext);
                                    Vec3 targetPos = hitResult.getLocation();

                                    // Créer l'entité de tempête qui durera 10 secondes (rayon de 15 blocs)
                                    fr.cathay.mod.entity.StormEntity storm = new fr.cathay.mod.entity.StormEntity(
                                        player.level(), targetPos, 15.0f, player);
                                    player.level().addFreshEntity(storm);

                                    // Son de tonnerre initial massif
                                    serverLevel.playSound(null, targetPos.x, targetPos.y, targetPos.z,
                                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 3.0f, 0.6f);

                                    // Éclairs initiaux impressionnants
                                    for (int i = 0; i < 8; i++) {
                                        double offsetX = (player.getRandom().nextDouble() - 0.5) * 30.0;
                                        double offsetZ = (player.getRandom().nextDouble() - 0.5) * 30.0;
                                        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                            targetPos.x + offsetX, targetPos.y + 3, targetPos.z + offsetZ,
                                            50, 0.5, 2.0, 0.5, 0.5);
                                    }

                                    player.displayClientMessage(Component.literal("Tempête déclenchée !"), true);
                                }
                            } else if (effectId.equals(CathayMod.WITHER_GRASP_EFFECT.getId())) {
                                success = true;

                                if (player.level() instanceof ServerLevel serverLevel) {
                                    // Obtenir la position ciblée par le joueur
                                    Vec3 start = player.getEyePosition();
                                    Vec3 look = player.getLookAngle();
                                    Vec3 end = start.add(look.scale(20.0));

                                    net.minecraft.world.level.ClipContext clipContext = new net.minecraft.world.level.ClipContext(
                                        start, end,
                                        net.minecraft.world.level.ClipContext.Block.OUTLINE,
                                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                                        player
                                    );
                                    net.minecraft.world.phys.BlockHitResult hitResult = player.level().clip(clipContext);
                                    Vec3 targetPos = hitResult.getLocation();

                                    // Créer l'entité Serre de la Nuit - ULTIME MASSIF (10 secondes, rayon de 20 blocs)
                                    fr.cathay.mod.entity.WitherGraspEntity witherGrasp = new fr.cathay.mod.entity.WitherGraspEntity(
                                        player.level(), targetPos, 20.0f, player);
                                    player.level().addFreshEntity(witherGrasp);

                                    // Cercle massif de particules sombres au sol
                                    for (int i = 0; i < 100; i++) {
                                        double angle = (i / 100.0) * Math.PI * 2;
                                        double radius = 20.0;
                                        double offsetX = Math.cos(angle) * radius;
                                        double offsetZ = Math.sin(angle) * radius;

                                        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                                            targetPos.x + offsetX, targetPos.y + 0.1, targetPos.z + offsetZ,
                                            5, 0.2, 0.1, 0.2, 0.03);

                                        serverLevel.sendParticles(ParticleTypes.SMOKE,
                                            targetPos.x + offsetX, targetPos.y + 0.1, targetPos.z + offsetZ,
                                            4, 0.2, 0.1, 0.2, 0.06);

                                        // Âmes qui s'élèvent
                                        if (i % 3 == 0) {
                                            serverLevel.sendParticles(ParticleTypes.SOUL,
                                                targetPos.x + offsetX, targetPos.y + 0.1, targetPos.z + offsetZ,
                                                2, 0.1, 0.5, 0.1, 0.02);
                                        }
                                    }

                                    // Son de Wither puissant
                                    serverLevel.playSound(null, targetPos.x, targetPos.y, targetPos.z,
                                        SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2.0f, 0.7f);

                                    // Son additionnel dramatique
                                    serverLevel.playSound(null, targetPos.x, targetPos.y, targetPos.z,
                                        SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.5f, 0.5f);

                                    player.displayClientMessage(Component.literal("Serre de la Nuit invoquée !"), true);
                                }
                            } else if (effectId.equals(CathayMod.TORNADO_EFFECT.getId())) {
                                success = true;

                                if (player.level() instanceof ServerLevel serverLevel) {
                                    // Obtenir la position ciblée par le joueur
                                    Vec3 start = player.getEyePosition();
                                    Vec3 look = player.getLookAngle();
                                    Vec3 end = start.add(look.scale(20.0));

                                    net.minecraft.world.level.ClipContext clipContext = new net.minecraft.world.level.ClipContext(
                                        start, end,
                                        net.minecraft.world.level.ClipContext.Block.OUTLINE,
                                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                                        player
                                    );
                                    net.minecraft.world.phys.BlockHitResult hitResult = player.level().clip(clipContext);
                                    Vec3 targetPos = hitResult.getLocation();

                                    // Créer l'entité Tornade (7 secondes, rayon 4 blocs, hauteur 15 blocs)
                                    fr.cathay.mod.entity.TornadoEntity tornado = new fr.cathay.mod.entity.TornadoEntity(
                                        player.level(), targetPos, 4.0f, 15.0f, player);
                                    player.level().addFreshEntity(tornado);

                                    // Effets visuels initiaux massifs
                                    // Explosion de vent au sol
                                    for (int i = 0; i < 60; i++) {
                                        double angle = (i / 60.0) * Math.PI * 2;
                                        double radius = 5.0;
                                        double offsetX = Math.cos(angle) * radius;
                                        double offsetZ = Math.sin(angle) * radius;

                                        serverLevel.sendParticles(ParticleTypes.CLOUD,
                                            targetPos.x + offsetX, targetPos.y + 0.5, targetPos.z + offsetZ,
                                            4, 0.3, 0.3, 0.3, 0.1);

                                        serverLevel.sendParticles(ParticleTypes.POOF,
                                            targetPos.x + offsetX, targetPos.y + 0.1, targetPos.z + offsetZ,
                                            3, 0.2, 0.1, 0.2, 0.05);
                                    }

                                    // Spirale montante initiale
                                    for (int h = 0; h < 20; h++) {
                                        double spiralAngle = (h / 20.0) * Math.PI * 4;
                                        double spiralRadius = 3.0 * (1.0 - h / 20.0);
                                        double spiralX = targetPos.x + Math.cos(spiralAngle) * spiralRadius;
                                        double spiralZ = targetPos.z + Math.sin(spiralAngle) * spiralRadius;
                                        double spiralY = targetPos.y + (h / 20.0) * 15.0;

                                        serverLevel.sendParticles(ParticleTypes.CLOUD,
                                            spiralX, spiralY, spiralZ,
                                            3, 0.2, 0.2, 0.2, 0.02);
                                    }

                                    // Sons de formation de tornade
                                    serverLevel.playSound(null, targetPos.x, targetPos.y, targetPos.z,
                                        SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, 2.0f, 0.5f);

                                    serverLevel.playSound(null, targetPos.x, targetPos.y, targetPos.z,
                                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.0f, 1.2f);

                                    player.displayClientMessage(Component.literal("Tornade invoquée !"), true);
                                }
                            } else if (effectId.equals(CathayMod.LIGHTNING_CHAIN_EFFECT.getId())) {
                                success = true;

                                // Trouver la cible la plus proche
                                double searchRadius = 20.0;
                                Vec3 eyePos = player.getEyePosition();

                                java.util.List<LivingEntity> nearbyEntities = player.level().getEntitiesOfClass(LivingEntity.class,
                                    new AABB(eyePos.add(-searchRadius, -searchRadius, -searchRadius),
                                             eyePos.add(searchRadius, searchRadius, searchRadius)),
                                    e -> e != player && e.isAlive());

                                LivingEntity closestTarget = null;
                                double closestDistance = searchRadius;

                                for (LivingEntity entity : nearbyEntities) {
                                    double distance = player.distanceTo(entity);
                                    if (distance < closestDistance) {
                                        closestTarget = entity;
                                        closestDistance = distance;
                                    }
                                }

                                if (closestTarget != null && player.level() instanceof ServerLevel serverLevel) {
                                    // Créer la première entité de chaîne d'éclairs
                                    fr.cathay.mod.entity.LightningChainEntity lightningChain =
                                        new fr.cathay.mod.entity.LightningChainEntity(
                                            player.level(), player, closestTarget, 0, new java.util.ArrayList<>(), player.getUUID());
                                    player.level().addFreshEntity(lightningChain);

                                    // Effets visuels initiaux
                                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                        player.getX(), player.getEyeY(), player.getZ(),
                                        30, 0.5, 0.5, 0.5, 0.2);

                                    // Son de lancement
                                    serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0f, 1.5f);

                                    player.displayClientMessage(Component.literal("Chaîne d'Éclairs lancée !"), true);
                                } else {
                                    player.displayClientMessage(Component.literal("Aucune cible à portée !"), true);
                                }
                            } else if (effectId.equals(CathayMod.CLONE_EFFECT.getId())) {
                                success = true;

                                if (player.level() instanceof ServerLevel serverLevel) {
                                    // Créer un clone du joueur
                                    fr.cathay.mod.entity.CloneEntity clone =
                                        new fr.cathay.mod.entity.CloneEntity(player.level(), player);
                                    player.level().addFreshEntity(clone);

                                    // Effets visuels de création
                                    serverLevel.sendParticles(ParticleTypes.POOF,
                                        clone.getX(), clone.getY() + 1, clone.getZ(),
                                        40, 0.5, 1.0, 0.5, 0.1);

                                    serverLevel.sendParticles(ParticleTypes.PORTAL,
                                        clone.getX(), clone.getY() + 1, clone.getZ(),
                                        30, 0.3, 0.8, 0.3, 0.5);

                                    // Son mystique
                                    serverLevel.playSound(null, clone.getX(), clone.getY(), clone.getZ(),
                                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.8f);

                                    player.displayClientMessage(Component.literal("Clone créé !"), true);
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
                            } else if (effectId.equals(CathayMod.LEAD_SKIN_EFFECT.getId())) {
                                success = true;
                                player.addEffect(new MobEffectInstance(CathayMod.LEAD_SKIN_EFFECT, 600, 0, false, false, true));
                                player.displayClientMessage(Component.literal("Peau de Plomb activée !"), true);
                                    
                                // Son d'enclume
                                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 1.0f);
                                    
                                // Particules
                                if (player.level() instanceof ServerLevel serverLevel) {
                                    serverLevel.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
                                    serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 0.5, player.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
                                }
                            } else if (effectId.equals(CathayMod.METAL_SPIKE_EFFECT.getId())) {
                                success = true;
                                player.displayClientMessage(Component.literal("Éclat Perforant !"), true);
                                if (!player.level().isClientSide) {
                                    Vec3 look = player.getLookAngle();
                                    for (int i = 0; i < 5; i++) {
                                        fr.cathay.mod.entity.MetalSpikeEntity spike = new fr.cathay.mod.entity.MetalSpikeEntity(player.level(), player);
                                        Vec3 velocity = look.add((player.getRandom().nextDouble() - 0.5) * 0.2, 
                                                               (player.getRandom().nextDouble() - 0.5) * 0.2, 
                                                               (player.getRandom().nextDouble() - 0.5) * 0.2).normalize().scale(1.5);
                                        spike.setDeltaMovement(velocity);
                                        player.level().addFreshEntity(spike);
                                    }
                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                        SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.PLAYERS, 1.0f, 1.5f);
                                }
                            } else if (effectId.equals(CathayMod.RUST_EFFECT.getId())) {
                                success = true;
                                player.displayClientMessage(Component.literal("Rouille !"), true);
                                if (!player.level().isClientSide) {
                                    double radius = 16.0;
                                    List<net.minecraft.world.entity.LivingEntity> entities = player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, 
                                        player.getBoundingBox().inflate(radius));
                                    
                                    for (net.minecraft.world.entity.LivingEntity target : entities) {
                                        if (target != player) {
                                            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
                                            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 400, 1));
                                            
                                            if (player.level() instanceof ServerLevel serverLevel) {
                                                serverLevel.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
                                            }
                                        }
                                    }
                                    
                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                        SoundEvents.COPPER_BREAK, SoundSource.PLAYERS, 1.0f, 0.8f);
                                    
                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 50, 4.0, 1.0, 4.0, 0.05);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.GOLD_TRANSMUTATION_EFFECT.getId())) {
                                success = true;
                                player.displayClientMessage(Component.literal("Ultime Transmutation !"), true);
                                if (!player.level().isClientSide) {
                                    double radius = 16.0;
                                    List<net.minecraft.world.entity.LivingEntity> entities = player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, 
                                        player.getBoundingBox().inflate(radius));
                                    
                                    for (net.minecraft.world.entity.LivingEntity target : entities) {
                                        if (target != player) {
                                            target.addEffect(new MobEffectInstance(CathayMod.GOLD_TRANSMUTATION_EFFECT, 300, 0)); // 15 secondes
                                            
                                            if (player.level() instanceof ServerLevel serverLevel) {
                                                serverLevel.sendParticles(ParticleTypes.GLOW, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
                                            }
                                        }
                                    }
                                    
                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 0.5f);
                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                        SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5f, 0.5f);
                                    
                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        serverLevel.sendParticles(ParticleTypes.WAX_OFF, player.getX(), player.getY() + 1.0, player.getZ(), 100, 8.0, 2.0, 8.0, 0.1);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.TRANSMUTATION_EFFECT.getId())) {
                                success = true;
                                if (!player.level().isClientSide) {
                                    net.minecraft.world.phys.HitResult hit = player.pick(5.0D, 0.0F, false);
                                    if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                                        net.minecraft.world.phys.BlockHitResult blockHit = (net.minecraft.world.phys.BlockHitResult) hit;
                                        net.minecraft.core.BlockPos pos = blockHit.getBlockPos();
                                        net.minecraft.world.level.block.state.BlockState state = player.level().getBlockState(pos);
                                        net.minecraft.world.level.block.Block block = state.getBlock();
                                        
                                        net.minecraft.world.level.block.Block nextBlock = null;
                                        if (block == net.minecraft.world.level.block.Blocks.STONE) {
                                            nextBlock = net.minecraft.world.level.block.Blocks.IRON_ORE;
                                        } else if (block == net.minecraft.world.level.block.Blocks.IRON_ORE) {
                                            nextBlock = net.minecraft.world.level.block.Blocks.GOLD_ORE;
                                        } else if (block == net.minecraft.world.level.block.Blocks.GOLD_ORE) {
                                            nextBlock = net.minecraft.world.level.block.Blocks.DIAMOND_ORE;
                                        } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE) {
                                            nextBlock = net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE;
                                        } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE) {
                                            nextBlock = net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE;
                                        } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE) {
                                            nextBlock = net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE;
                                        }
                                        
                                        if (nextBlock != null) {
                                            player.level().setBlockAndUpdate(pos, nextBlock.defaultBlockState());
                                            player.level().playSound(null, pos, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.BLOCKS, 1.0f, 1.5f);
                                            if (player.level() instanceof ServerLevel serverLevel) {
                                                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.05);
                                            }
                                        } else {
                                            player.displayClientMessage(Component.literal("Ce bloc ne peut pas être transmuté."), true);
                                            success = false;
                                        }
                                    } else {
                                        success = false;
                                    }
                                }
                            } else if (effectId.equals(CathayMod.FIREBALL_EFFECT.getId())) {
                                success = true;
                                player.displayClientMessage(Component.literal("Boule de Feu !"), true);
                                if (!player.level().isClientSide) {
                                    fr.cathay.mod.entity.FireballEntity fireball = new fr.cathay.mod.entity.FireballEntity(player.level(), player);
                                    Vec3 look = player.getLookAngle();
                                    fireball.setDeltaMovement(look.scale(1.2));
                                    player.level().addFreshEntity(fireball);

                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                        SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.0f, 1.0f);

                                    // Notifier les clones
                                    LivingEntity target = findLookTarget(player, 30.0);
                                    if (target != null) {
                                        fr.cathay.mod.entity.CloneEntity.notifySkillUsed(player.level(), player.getUUID(), effectId, target);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.BOLTS_OF_BALTHAKK_EFFECT.getId())) {
                                success = true;
                                player.displayClientMessage(Component.literal("Bolts of Balthakk !"), true);
                                if (!player.level().isClientSide) {
                                    fr.cathay.mod.entity.BoltsOfBalthakkEntity bolt = new fr.cathay.mod.entity.BoltsOfBalthakkEntity(player.level(), player);
                                    Vec3 look = player.getLookAngle();
                                    bolt.setDeltaMovement(look.scale(1.2));
                                    player.level().addFreshEntity(bolt);

                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                        SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0f, 1.2f);

                                    // Notifier les clones
                                    LivingEntity target = findLookTarget(player, 30.0);
                                    if (target != null) {
                                        fr.cathay.mod.entity.CloneEntity.notifySkillUsed(player.level(), player.getUUID(), effectId, target);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.CRIMSON_BANDS_EFFECT.getId())) {
                                success = true;
                                // Trouver la cible regardée par le joueur
                                LivingEntity target = findLookTarget(player, 20.0);

                                if (target != null && player.level() instanceof ServerLevel serverLevel) {
                                    // Créer l'entité Crimson Bands entre le joueur et la cible
                                    fr.cathay.mod.entity.CrimsonBandsEntity bands =
                                        new fr.cathay.mod.entity.CrimsonBandsEntity(player.level(), player, target);
                                    player.level().addFreshEntity(bands);

                                    // Effets visuels initiaux
                                    serverLevel.sendParticles(ParticleTypes.CRIMSON_SPORE,
                                        player.getX(), player.getEyeY(), player.getZ(),
                                        30, 0.3, 0.3, 0.3, 0.1);

                                    // Son de lancement
                                    serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                        SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0f, 1.2f);

                                    player.displayClientMessage(Component.literal("Bandes Cramoisies de Cyttorak !"), true);
                                } else {
                                    player.displayClientMessage(Component.literal("Aucune cible à portée !"), true);
                                    success = false;
                                }
                            } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                                success = true;
                                player.displayClientMessage(Component.literal("Manteau de Flammes !"), true);
                                if (!player.level().isClientSide) {
                                    player.addEffect(new MobEffectInstance(CathayMod.CLOAK_OF_FLAMES_EFFECT, 400, 0)); // 20 secondes
                                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
                                        
                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                        SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
                                        
                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        serverLevel.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.ASTRAL_PROJECTION_EFFECT.getId())) {
                                // Gestion de la Projection Astrale (Toggle)
                                success = true;

                                if (player.hasEffect(CathayMod.ASTRAL_PROJECTION_EFFECT)) {
                                    // Désactiver la projection astrale
                                    if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                                        // Trouver et supprimer le corps astral
                                        List<fr.cathay.mod.entity.AstralBodyEntity> astralBodies = player.level().getEntitiesOfClass(
                                            fr.cathay.mod.entity.AstralBodyEntity.class,
                                            player.getBoundingBox().inflate(200.0),
                                            body -> body.getOwnerUUID() != null && body.getOwnerUUID().equals(player.getUUID())
                                        );

                                        if (!astralBodies.isEmpty()) {
                                            fr.cathay.mod.entity.AstralBodyEntity astralBody = astralBodies.get(0);

                                            // Téléporter le joueur au corps
                                            serverPlayer.teleportTo(astralBody.getX(), astralBody.getY(), astralBody.getZ());
                                            serverPlayer.setYRot(astralBody.getYRot());
                                            serverPlayer.setXRot(astralBody.getXRot());

                                            // Supprimer le corps astral
                                            astralBody.discard();
                                        }

                                        // Restaurer le mode de jeu précédent (Survival par défaut)
                                        serverPlayer.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);

                                        player.removeEffect(CathayMod.ASTRAL_PROJECTION_EFFECT);
                                        player.displayClientMessage(Component.literal("Retour au corps physique."), true);

                                        // Effets visuels de retour
                                        if (player.level() instanceof ServerLevel serverLevel) {
                                            serverLevel.sendParticles(ParticleTypes.PORTAL,
                                                player.getX(), player.getY() + 1.0, player.getZ(),
                                                30, 0.5, 1.0, 0.5, 0.05);
                                        }

                                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                            SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.5f, 1.5f);
                                    }
                                } else {
                                    // Activer la projection astrale
                                    if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                                        // Créer le corps astral inerte à la position actuelle
                                        fr.cathay.mod.entity.AstralBodyEntity astralBody =
                                            new fr.cathay.mod.entity.AstralBodyEntity(player.level(), player);
                                        astralBody.setPos(player.getX(), player.getY(), player.getZ());
                                        astralBody.setYRot(player.getYRot());
                                        astralBody.setXRot(player.getXRot());
                                        player.level().addFreshEntity(astralBody);

                                        // Passer en mode spectateur
                                        serverPlayer.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);

                                        // Appliquer l'effet (durée infinie jusqu'à désactivation manuelle)
                                        player.addEffect(new MobEffectInstance(CathayMod.ASTRAL_PROJECTION_EFFECT,
                                            Integer.MAX_VALUE, 0, false, false, true));

                                        player.displayClientMessage(Component.literal("Projection Astrale activée !"), true);

                                        // Effets visuels
                                        if (player.level() instanceof ServerLevel serverLevel) {
                                            serverLevel.sendParticles(ParticleTypes.SOUL,
                                                player.getX(), player.getY() + 1.0, player.getZ(),
                                                50, 0.5, 1.0, 0.5, 0.1);
                                            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                                                player.getX(), player.getY() + 1.0, player.getZ(),
                                                30, 0.3, 0.8, 0.3, 0.05);
                                        }

                                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                            SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 1.0f, 1.5f);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.MIRROR_DIMENSION_EFFECT.getId())) {
                                // Gestion de la Dimension Miroir (Toggle)
                                // Vérifier si une dimension existe réellement
                                boolean hasActiveDimension = false;
                                if (skillData.hasMirrorDimension() && skillData.mirrorDimensionEntityUUID().isPresent()) {
                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        UUID entityUUID = skillData.mirrorDimensionEntityUUID().get();
                                        Entity entity = serverLevel.getEntity(entityUUID);
                                        hasActiveDimension = (entity instanceof fr.cathay.mod.entity.MirrorDimensionEntity);

                                        if (!hasActiveDimension) {
                                            // L'entité n'existe plus, nettoyer l'UUID
                                            SkillData cleanedSkillData = skillData.clearMirrorDimensionEntity();
                                            player.setData(CathayMod.SKILLS, cleanedSkillData);
                                            skillData = cleanedSkillData;
                                        }
                                    }
                                }

                                if (hasActiveDimension) {
                                    // Désactiver la dimension miroir - ne consomme pas de mana mais applique un cooldown
                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        UUID entityUUID = skillData.mirrorDimensionEntityUUID().get();
                                        Entity entity = serverLevel.getEntity(entityUUID);

                                        if (entity instanceof fr.cathay.mod.entity.MirrorDimensionEntity mirrorDimension) {
                                            // Forcer la restauration et la suppression
                                            mirrorDimension.forceEnd();
                                            player.displayClientMessage(Component.literal("Dimension Miroir désactivée."), true);
                                        }

                                        // Nettoyer l'UUID stocké et appliquer le cooldown
                                        SkillData newSkillData = skillData.clearMirrorDimensionEntity();
                                        newSkillData = newSkillData.setCooldown(effectId, 12000); // 10 minutes
                                        player.setData(CathayMod.SKILLS, newSkillData);

                                        if (player instanceof ServerPlayer serverPlayer) {
                                            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                                        }
                                    }
                                    return;
                                } else {
                                    // Activer la dimension miroir - consomme du mana et applique un cooldown
                                    success = true;

                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        // Créer la Dimension Miroir centrée sur le joueur
                                        BlockPos center = player.blockPosition();
                                        int radius = 50; // Rayon de 50 blocs

                                        fr.cathay.mod.entity.MirrorDimensionEntity mirrorDimension =
                                            new fr.cathay.mod.entity.MirrorDimensionEntity(player.level(), center, radius, player.getUUID());
                                        player.level().addFreshEntity(mirrorDimension);

                                        // Stocker l'UUID de l'entité
                                        SkillData newSkillData = skillData.setMirrorDimensionEntity(mirrorDimension.getUUID());
                                        player.setData(CathayMod.SKILLS, newSkillData);
                                        skillData = newSkillData;

                                        if (player instanceof ServerPlayer serverPlayer) {
                                            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                                        }

                                        // Effets visuels de création améliorés
                                        // Particules en cercle au niveau du sol (plus dense)
                                        for (int i = 0; i < 120; i++) {
                                            double angle = (i / 120.0) * Math.PI * 2;
                                            double x = center.getX() + radius * Math.cos(angle);
                                            double z = center.getZ() + radius * Math.sin(angle);

                                            serverLevel.sendParticles(ParticleTypes.GLOW,
                                                x, center.getY() + 1, z,
                                                5, 0.3, 0.8, 0.3, 0.03);

                                            serverLevel.sendParticles(ParticleTypes.END_ROD,
                                                x, center.getY() + 1, z,
                                                3, 0.2, 0.5, 0.2, 0.08);

                                            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                                                x, center.getY() + 1, z,
                                                2, 0.1, 0.3, 0.1, 0.5);
                                        }

                                        // Particules verticales montantes en spirale
                                        for (int i = 0; i < 80; i++) {
                                            double angle = (i / 80.0) * Math.PI * 4; // Spirale
                                            double currentRadius = radius * (1 - i / 80.0);
                                            double x = center.getX() + currentRadius * Math.cos(angle);
                                            double z = center.getZ() + currentRadius * Math.sin(angle);
                                            double y = center.getY() + (i / 80.0) * radius;

                                            serverLevel.sendParticles(ParticleTypes.PORTAL,
                                                x, y, z,
                                                5, 0.1, 0.1, 0.1, 0.5);
                                        }

                                        // Explosion de particules au centre
                                        serverLevel.sendParticles(ParticleTypes.FLASH,
                                            center.getX(), center.getY() + 1, center.getZ(),
                                            1, 0, 0, 0, 0);

                                        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                                            center.getX(), center.getY() + 1, center.getZ(),
                                            3, 2, 2, 2, 0);

                                        // Sons mystiques superposés
                                        serverLevel.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 2.0f, 1.2f);
                                        serverLevel.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 0.8f);
                                        serverLevel.playSound(null, center, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.5f, 0.7f);

                                        player.displayClientMessage(Component.literal("Dimension Miroir créée !"), true);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.TIME_RESTORATION_EFFECT.getId())) {
                                // Gestion de la Restauration Temporelle (Toggle)
                                // Chercher une zone active dans le monde
                                boolean hasActiveZone = false;
                                fr.cathay.mod.entity.TimeRestorationZoneEntity existingZone = null;

                                if (player.level() instanceof ServerLevel serverLevel) {
                                    for (Entity entity : serverLevel.getAllEntities()) {
                                        if (entity instanceof fr.cathay.mod.entity.TimeRestorationZoneEntity zone &&
                                            zone.getOwnerUUID() != null && zone.getOwnerUUID().equals(player.getUUID())) {
                                            hasActiveZone = true;
                                            existingZone = zone;
                                            break;
                                        }
                                    }
                                }

                                if (hasActiveZone && existingZone != null && existingZone.canRestore()) {
                                    // Désactiver et restaurer la zone - ne consomme pas de mana mais applique un cooldown
                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        existingZone.restoreBlockStates();
                                        player.displayClientMessage(Component.literal("Zone restaurée à son état initial !"), true);
                                    }
                                    return;
                                } else if (hasActiveZone) {
                                    player.displayClientMessage(Component.literal("La zone n'est pas encore prête à être restaurée."), true);
                                    return;
                                } else {
                                    // Activer la zone - consomme du mana, pas de cooldown à l'activation
                                    success = true;

                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        // Créer la zone de restauration temporelle
                                        fr.cathay.mod.entity.TimeRestorationZoneEntity zone = new fr.cathay.mod.entity.TimeRestorationZoneEntity(player.level(), player);
                                        player.level().addFreshEntity(zone);

                                        player.displayClientMessage(Component.literal("Zone de Restauration Temporelle créée !"), true);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.PERSONAL_TIME_REWIND_EFFECT.getId())) {
                                // Gestion du Retour dans le Passé Personnel (Toggle)
                                if (player.hasEffect(CathayMod.PERSONAL_TIME_REWIND_EFFECT)) {
                                    // Désactiver et restaurer maintenant - ne consomme pas de mana mais applique un cooldown
                                    net.minecraft.nbt.CompoundTag data = player.getPersistentData();

                                    if (data.contains("TimeRewindX") && data.contains("TimeRewindY") &&
                                        data.contains("TimeRewindZ") && data.contains("TimeRewindHealth")) {

                                        // Restaurer la santé
                                        float savedHealth = data.getFloat("TimeRewindHealth");
                                        player.setHealth(savedHealth);

                                        // Téléporter à la position sauvegardée
                                        double x = data.getDouble("TimeRewindX");
                                        double y = data.getDouble("TimeRewindY");
                                        double z = data.getDouble("TimeRewindZ");
                                        player.teleportTo(x, y, z);

                                        // Effets visuels et sonores
                                        if (player.level() instanceof ServerLevel serverLevel) {
                                            serverLevel.sendParticles(ParticleTypes.GLOW,
                                                x, y + 1, z,
                                                100, 0.5, 1.0, 0.5, 0.2);
                                            serverLevel.sendParticles(ParticleTypes.END_ROD,
                                                x, y + 1, z,
                                                50, 0.3, 0.8, 0.3, 0.1);
                                            serverLevel.sendParticles(ParticleTypes.FLASH,
                                                x, y + 1, z,
                                                1, 0, 0, 0, 0);

                                            player.level().playSound(null, x, y, z,
                                                SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.5f, 1.2f);
                                        }

                                        player.displayClientMessage(Component.literal("Retour dans le passé activé !"), true);
                                    }

                                    // Retirer l'effet et nettoyer les données
                                    player.removeEffect(CathayMod.PERSONAL_TIME_REWIND_EFFECT);
                                    data.remove("TimeRewindX");
                                    data.remove("TimeRewindY");
                                    data.remove("TimeRewindZ");
                                    data.remove("TimeRewindHealth");

                                    // Appliquer un cooldown
                                    SkillData newSkillData = skillData.setCooldown(effectId, 1200); // 1 minute
                                    player.setData(CathayMod.SKILLS, newSkillData);
                                    if (player instanceof ServerPlayer serverPlayer) {
                                        PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                                    }

                                    return;
                                } else {
                                    // Activer le retour dans le passé - consomme du mana
                                    success = true;

                                    // Sauvegarder la position et les PV actuels
                                    net.minecraft.nbt.CompoundTag data = player.getPersistentData();
                                    data.putDouble("TimeRewindX", player.getX());
                                    data.putDouble("TimeRewindY", player.getY());
                                    data.putDouble("TimeRewindZ", player.getZ());
                                    data.putFloat("TimeRewindHealth", player.getHealth());

                                    // Appliquer l'effet (durée infinie, géré par la consommation de mana)
                                    player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), -1, 0, false, false, true));

                                    player.displayClientMessage(Component.literal("Point de retour dans le temps enregistré !"), true);

                                    // Effets visuels
                                    if (player.level() instanceof ServerLevel serverLevel) {
                                        serverLevel.sendParticles(ParticleTypes.GLOW,
                                            player.getX(), player.getY() + 1, player.getZ(),
                                            50, 0.5, 1.0, 0.5, 0.1);
                                        serverLevel.sendParticles(ParticleTypes.END_ROD,
                                            player.getX(), player.getY() + 1, player.getZ(),
                                            30, 0.3, 0.8, 0.3, 0.05);

                                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                            SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.5f);
                                    }
                                }
                            } else if (effectId.equals(CathayMod.TEMPORAL_MANIPULATION_EFFECT.getId())) {
                                // Manipulation Temporelle : vérifier si déjà en cours de charge
                                if (player.hasEffect(CathayMod.TEMPORAL_MANIPULATION_EFFECT)) {
                                    // Déjà en charge : forcer l'activation immédiate
                                    net.minecraft.nbt.CompoundTag data = player.getPersistentData();
                                    data.putBoolean("TemporalManipForceActivate", true);
                                    player.displayClientMessage(Component.literal("Activation immédiate !"), true);
                                    success = true;
                                } else {
                                    // Démarrer la charge : 2 secondes maximum
                                    success = true;
                                    player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), 40, 0, false, false, true));
                                    player.displayClientMessage(Component.literal("Manipulation Temporelle en cours..."), true);
                                }
                            } else {
                                // Activer l'effet standard (10 secondes = 200 ticks)
                                player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), 200, 0, false, false, true));
                            }

                            if (success) {
                                // Consommer le mana
                                float finalCost = cost;
                                if (effectId.equals(CathayMod.LEAD_SKIN_EFFECT.getId())) {
                                    finalCost = 30.0f;
                                } else if (effectId.equals(CathayMod.METAL_SPIKE_EFFECT.getId())) {
                                    finalCost = 25.0f;
                                } else if (effectId.equals(CathayMod.RUST_EFFECT.getId())) {
                                    finalCost = 40.0f;
                                } else if (effectId.equals(CathayMod.GOLD_TRANSMUTATION_EFFECT.getId())) {
                                    finalCost = 100.0f;
                                } else if (effectId.equals(CathayMod.TRANSMUTATION_EFFECT.getId())) {
                                    finalCost = 10.0f;
                                } else if (effectId.equals(CathayMod.FIREBALL_EFFECT.getId())) {
                                    finalCost = 30.0f;
                                } else if (effectId.equals(CathayMod.BOLTS_OF_BALTHAKK_EFFECT.getId())) {
                                    finalCost = 15.0f;
                                } else if (effectId.equals(CathayMod.CRIMSON_BANDS_EFFECT.getId())) {
                                    finalCost = 35.0f;
                                } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                                    finalCost = 40.0f;
                                } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                                    finalCost = 60.0f;
                                } else if (effectId.equals(CathayMod.LIGHTNING_STRIKE_EFFECT.getId())) {
                                    finalCost = 0.0f; // Pas de coût initial, consomme pendant la canalisation
                                } else if (effectId.equals(CathayMod.STORM_EFFECT.getId())) {
                                    finalCost = 40.0f; // Coût élevé pour une zone d'effet
                                } else if (effectId.equals(CathayMod.MIRROR_DIMENSION_EFFECT.getId())) {
                                    finalCost = 150.0f; // Coût très élevé pour sauvegarder/restaurer une zone
                                } else if (effectId.equals(CathayMod.TIME_RESTORATION_EFFECT.getId())) {
                                    finalCost = 50.0f; // Coût pour créer la zone de restauration
                                } else if (effectId.equals(CathayMod.PERSONAL_TIME_REWIND_EFFECT.getId())) {
                                    finalCost = 30.0f; // Coût initial pour enregistrer le point de retour
                                } else if (effectId.equals(CathayMod.TEMPORAL_MANIPULATION_EFFECT.getId())) {
                                    finalCost = 0.0f; // Pas de coût initial, consommé après la charge (40 mana)
                                }
                                ManaData newManaData = manaData.subtract(finalCost);
                                player.setData(CathayMod.MANA, newManaData);
                                
                                // Appliquer le cooldown
                                int cooldown = 300;
                                if (effectId.equals(CathayMod.LEAD_SKIN_EFFECT.getId())) {
                                    cooldown = 1200; // 1 minute
                                } else if (effectId.equals(CathayMod.METAL_SPIKE_EFFECT.getId())) {
                                    cooldown = 200; // 10 secondes
                                } else if (effectId.equals(CathayMod.RUST_EFFECT.getId())) {
                                    cooldown = 600; // 30 secondes
                                } else if (effectId.equals(CathayMod.GOLD_TRANSMUTATION_EFFECT.getId())) {
                                    cooldown = 2400; // 2 minutes
                                } else if (effectId.equals(CathayMod.TRANSMUTATION_EFFECT.getId())) {
                                    cooldown = 20; // 1 seconde
                                } else if (effectId.equals(CathayMod.FIREBALL_EFFECT.getId())) {
                                    cooldown = 100; // 5 secondes
                                } else if (effectId.equals(CathayMod.BOLTS_OF_BALTHAKK_EFFECT.getId())) {
                                    cooldown = 60; // 3 secondes
                                } else if (effectId.equals(CathayMod.CRIMSON_BANDS_EFFECT.getId())) {
                                    cooldown = 200; // 10 secondes
                                } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                                    cooldown = 600; // 30 secondes
                                } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                                    cooldown = 300; // 15 secondes
                                } else if (effectId.equals(CathayMod.LIGHTNING_STRIKE_EFFECT.getId())) {
                                    cooldown = 0; // Pas de cooldown initial, géré à l'arrêt de la canalisation
                                } else if (effectId.equals(CathayMod.STORM_EFFECT.getId())) {
                                    cooldown = 400; // 20 secondes
                                } else if (effectId.equals(CathayMod.MIRROR_DIMENSION_EFFECT.getId())) {
                                    cooldown = 0; // Pas de cooldown à l'activation, seulement à la désactivation
                                } else if (effectId.equals(CathayMod.TIME_RESTORATION_EFFECT.getId())) {
                                    cooldown = 0; // Pas de cooldown à l'activation, seulement à la désactivation
                                } else if (effectId.equals(CathayMod.PERSONAL_TIME_REWIND_EFFECT.getId())) {
                                    cooldown = 0; // Pas de cooldown à l'activation, seulement à la désactivation/mort
                                } else if (effectId.equals(CathayMod.TEMPORAL_MANIPULATION_EFFECT.getId())) {
                                    cooldown = 400; // 20 secondes
                                }
                                SkillData newSkillData = skillData.setCooldown(effectId, cooldown);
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
            
            ManaData manaData = player.getData(CathayMod.MANA);
            float totalDamage = (baseDamage + weaponDamage) * manaData.powerMultiplier();
            target.hurt(player.damageSources().playerAttack(player), totalDamage);
            
            player.displayClientMessage(Component.literal("Blink Strike !"), true);
            return true;
        } else {
            player.displayClientMessage(Component.literal("Aucune cible à portée !"), true);
            return false;
        }
    }
}
