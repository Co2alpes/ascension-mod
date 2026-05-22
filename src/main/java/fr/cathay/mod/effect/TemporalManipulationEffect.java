package fr.cathay.mod.effect;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.network.SyncManaPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Effet de Manipulation Temporelle
 * Accélère le temps : bébés → adultes, crops croissent, blocs vieillissent
 * Inverse le temps (accroupi) : adultes → bébés, crops régressent
 */
public class TemporalManipulationEffect extends MobEffect {
    private static final float MANA_COST = 40.0f;
    private static final int RADIUS = 10;
    private static final int CHARGE_DURATION = 40; // 2 secondes de charge (40 ticks)

    public TemporalManipulationEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFD700); // Couleur dorée (manipulation du temps)
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide && entity instanceof ServerPlayer player) {
            ManaData manaData = player.getData(CathayMod.MANA);

            // Obtenir le temps écoulé depuis l'activation (duration diminue, donc inverser)
            int effectDuration = player.getEffect(CathayMod.TEMPORAL_MANIPULATION_EFFECT).getDuration();
            int ticksElapsed = CHARGE_DURATION - effectDuration + 1;

            // Vérifier si activation forcée (joueur réactive le sort pendant la charge)
            net.minecraft.nbt.CompoundTag data = player.getPersistentData();
            boolean forceActivate = data.getBoolean("TemporalManipForceActivate");

            // Phase de charge : afficher des particules croissantes
            if (ticksElapsed < CHARGE_DURATION && !forceActivate) {
                ServerLevel serverLevel = (ServerLevel) player.level();
                BlockPos center = player.blockPosition();
                boolean reverse = player.isCrouching();

                // Compter les ticks pour déterminer le stade (pour accélération et inversion)
                boolean isCtrlPressed = player.getPersistentData().getBoolean("IsCtrlPressed");

                // Vérifier si un mode a été verrouillé
                String lockedMode = data.getString("TemporalManipLockedMode");

                if (lockedMode.isEmpty()) {
                    // Aucun mode verrouillé encore
                    if (reverse) {
                        // Mode inversion : compter les ticks de Shift
                        int shiftTicks = data.getInt("TemporalManipShiftTicks");
                        data.putInt("TemporalManipShiftTicks", shiftTicks + 1);
                        // Verrouiller en mode inversion dès qu'on appuie sur Shift
                        data.putString("TemporalManipLockedMode", "reverse");
                    } else if (isCtrlPressed) {
                        // Mode accélération avec Ctrl : compter les ticks de Ctrl
                        int ctrlTicks = data.getInt("TemporalManipCtrlTicks");
                        data.putInt("TemporalManipCtrlTicks", ctrlTicks + 1);
                        // Verrouiller en mode accélération dès qu'on appuie sur Ctrl
                        data.putString("TemporalManipLockedMode", "forward");
                    } else {
                        // Ni Shift ni Ctrl : annuler l'effet immédiatement
                        player.removeEffect(CathayMod.TEMPORAL_MANIPULATION_EFFECT);
                        return true;
                    }
                } else if (lockedMode.equals("reverse")) {
                    // Mode verrouillé en inversion : continuer seulement si Shift encore appuyé
                    if (reverse) {
                        int shiftTicks = data.getInt("TemporalManipShiftTicks");
                        data.putInt("TemporalManipShiftTicks", shiftTicks + 1);
                    } else {
                        // Shift relâché : sauvegarder le stade actuel
                        int shiftTicks = data.getInt("TemporalManipShiftTicks");
                        int finalStage = 1;
                        if (shiftTicks >= 27) {
                            finalStage = 3;
                        } else if (shiftTicks >= 14) {
                            finalStage = 2;
                        }
                        data.putInt("TemporalManipLockedStage", finalStage);
                    }
                } else if (lockedMode.equals("forward")) {
                    // Mode verrouillé en accélération : continuer seulement si Ctrl encore appuyé
                    if (isCtrlPressed) {
                        int ctrlTicks = data.getInt("TemporalManipCtrlTicks");
                        data.putInt("TemporalManipCtrlTicks", ctrlTicks + 1);
                    } else {
                        // Ctrl relâché : sauvegarder le stade actuel
                        int ctrlTicks = data.getInt("TemporalManipCtrlTicks");
                        int finalStage = 1;
                        if (ctrlTicks >= 27) {
                            finalStage = 3;
                        } else if (ctrlTicks >= 14) {
                            finalStage = 2;
                        }
                        data.putInt("TemporalManipLockedStage", finalStage);
                    }
                }

                // Calculer l'intensité des particules (de 0 à 1)
                float intensity = (float) ticksElapsed / CHARGE_DURATION;
                int particleCount = (int) (5 + intensity * 25); // De 5 à 30 particules
                double radius = 1.0 + intensity * 2.0; // De 1 à 3 blocs de rayon

                // Afficher le niveau de charge actuel selon le mode verrouillé
                int currentStage = 1;
                String displayMode = "§aAccélération"; // Par défaut

                // Vérifier si un stade a déjà été verrouillé
                if (data.contains("TemporalManipLockedStage")) {
                    // Utiliser le stade sauvegardé
                    currentStage = data.getInt("TemporalManipLockedStage");
                    if (lockedMode.equals("reverse")) {
                        displayMode = "§cInversion";
                    } else if (lockedMode.equals("forward")) {
                        displayMode = "§aAccélération";
                    }
                } else if (lockedMode.equals("reverse")) {
                    // Mode verrouillé en inversion, stade non encore sauvegardé
                    displayMode = "§cInversion";
                    int shiftTicks = data.getInt("TemporalManipShiftTicks");
                    if (shiftTicks >= 27) {
                        currentStage = 3;
                    } else if (shiftTicks >= 14) {
                        currentStage = 2;
                    }
                } else if (lockedMode.equals("forward")) {
                    // Mode verrouillé en accélération, stade non encore sauvegardé
                    displayMode = "§aAccélération";
                    int ctrlTicks = data.getInt("TemporalManipCtrlTicks");
                    if (ctrlTicks >= 27) {
                        currentStage = 3;
                    } else if (ctrlTicks >= 14) {
                        currentStage = 2;
                    }
                } else {
                    // Pas encore de mode verrouillé, afficher selon l'état actuel
                    if (reverse) {
                        displayMode = "§cInversion";
                        int shiftTicks = data.getInt("TemporalManipShiftTicks");
                        if (shiftTicks >= 27) {
                            currentStage = 3;
                        } else if (shiftTicks >= 14) {
                            currentStage = 2;
                        }
                    } else if (isCtrlPressed) {
                        displayMode = "§aAccélération";
                        int ctrlTicks = data.getInt("TemporalManipCtrlTicks");
                        if (ctrlTicks >= 27) {
                            currentStage = 3;
                        } else if (ctrlTicks >= 14) {
                            currentStage = 2;
                        }
                    } else {
                        displayMode = "§aAccélération";
                        currentStage = 1;
                    }
                }

                String stageIndicator = currentStage == 1 ? "▮" : (currentStage == 2 ? "▮▮" : "▮▮▮");
                String stageText = currentStage == 1 ? "Faible" : (currentStage == 2 ? "Moyen" : "Fort");
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    displayMode + " §7| §e" + stageIndicator + " §7- §f" + stageText), true);

                // Particules en spirale autour du joueur
                for (int i = 0; i < particleCount; i++) {
                    double angle = (ticksElapsed * 0.3 + i * (360.0 / particleCount)) * Math.PI / 180.0;
                    double xOffset = Math.cos(angle) * radius;
                    double zOffset = Math.sin(angle) * radius;
                    double yOffset = Math.sin(ticksElapsed * 0.2) * 0.5 + 1.0;

                    if (reverse) {
                        serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                            center.getX() + xOffset, center.getY() + yOffset, center.getZ() + zOffset,
                            1, 0.1, 0.1, 0.1, 0.02);
                    } else {
                        serverLevel.sendParticles(ParticleTypes.PORTAL,
                            center.getX() + xOffset, center.getY() + yOffset, center.getZ() + zOffset,
                            1, 0.1, 0.1, 0.1, 0.02);
                    }
                }

                // Particules dorées au centre qui augmentent
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                    center.getX(), center.getY() + 1.0, center.getZ(),
                    (int) (intensity * 10), 0.2 * intensity, 0.3 * intensity, 0.2 * intensity, 0.05);

                // Son de charge progressif
                if (ticksElapsed % 10 == 0) {
                    float pitch = 0.5f + intensity * 0.7f; // Pitch monte avec l'intensité
                    player.level().playSound(null, center, SoundEvents.NOTE_BLOCK_CHIME.value(),
                        SoundSource.PLAYERS, 0.3f * intensity, pitch);
                }

                return true;
            }

            // Nettoyer le flag d'activation forcée
            data.remove("TemporalManipForceActivate");

            // Phase d'activation : effet complet après la charge
            // Vérifier si le joueur a assez de mana
            if (manaData.mana() >= MANA_COST) {
                // Consommer le mana
                ManaData newManaData = manaData.subtract(MANA_COST);
                player.setData(CathayMod.MANA, newManaData);
                PacketDistributor.sendToPlayer(player, new SyncManaPacket(newManaData));

                ServerLevel serverLevel = (ServerLevel) player.level();
                BlockPos center = player.blockPosition();

                // Récupérer le niveau d'intensité basé sur le temps écoulé
                int shiftTicks = data.getInt("TemporalManipShiftTicks");
                int ctrlTicks = data.getInt("TemporalManipCtrlTicks");

                // Déterminer le mode basé sur le mode verrouillé, pas sur l'état actuel
                String lockedMode = data.getString("TemporalManipLockedMode");
                boolean reverse = lockedMode.equals("reverse");

                // Calculer le stade selon la durée de charge
                // Si un stade a été verrouillé, utiliser celui-ci, sinon calculer
                int stage = 1;

                if (data.contains("TemporalManipLockedStage")) {
                    // Utiliser le stade sauvegardé quand le joueur a relâché la touche
                    stage = data.getInt("TemporalManipLockedStage");
                } else if (reverse) {
                    // Mode inversion : stade basé sur le temps de Shift maintenu
                    // 0-13 ticks (0-0.65s) = stade 1
                    // 14-26 ticks (0.7-1.3s) = stade 2
                    // 27+ ticks (1.35s+) = stade 3
                    if (shiftTicks >= 27) {
                        stage = 3;
                    } else if (shiftTicks >= 14) {
                        stage = 2;
                    }
                } else {
                    // Mode accélération : stade basé sur le temps de Ctrl maintenu
                    // 0-13 ticks (0-0.65s) = stade 1
                    // 14-26 ticks (0.7-1.3s) = stade 2
                    // 27+ ticks (1.35s+) = stade 3
                    if (ctrlTicks >= 27) {
                        stage = 3;
                    } else if (ctrlTicks >= 14) {
                        stage = 2;
                    }
                }

                // Nettoyer les données temporaires
                data.remove("TemporalManipShiftTicks");
                data.remove("TemporalManipCtrlTicks");
                data.remove("TemporalManipLockedMode");
                data.remove("TemporalManipLockedStage");

                // Manipuler les entités
                AABB area = new AABB(center).inflate(RADIUS);
                List<AgeableMob> ageables = serverLevel.getEntitiesOfClass(AgeableMob.class, area);

                for (AgeableMob mob : ageables) {
                    if (reverse) {
                        // Inverser le temps : adulte → bébé
                        if (!mob.isBaby()) {
                            mob.setAge(-24000); // Devenir bébé
                            spawnParticles(serverLevel, mob.position().x, mob.position().y + 1, mob.position().z, true);
                        }
                    } else {
                        // Accélérer le temps : bébé → adulte
                        if (mob.isBaby()) {
                            mob.setAge(0); // Devenir adulte instantanément
                            spawnParticles(serverLevel, mob.position().x, mob.position().y + 1, mob.position().z, false);
                        }
                    }
                }

                // Manipuler les blocs avec le stade approprié
                int blocksAffected = 0;
                for (int x = -RADIUS; x <= RADIUS; x++) {
                    for (int y = -RADIUS; y <= RADIUS; y++) {
                        for (int z = -RADIUS; z <= RADIUS; z++) {
                            BlockPos pos = center.offset(x, y, z);
                            if (center.distSqr(pos) <= RADIUS * RADIUS) {
                                if (manipulateBlock(serverLevel, pos, reverse, stage)) {
                                    blocksAffected++;
                                    if (blocksAffected % 5 == 0) { // Particules tous les 5 blocs
                                        spawnParticles(serverLevel, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, reverse);
                                    }
                                }
                            }
                        }
                    }
                }

                // Effets visuels et sonores
                serverLevel.sendParticles(reverse ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.PORTAL,
                    center.getX(), center.getY() + 1, center.getZ(),
                    100, RADIUS / 2.0, RADIUS / 2.0, RADIUS / 2.0, 0.1);

                player.level().playSound(null, center,
                    reverse ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.BEACON_ACTIVATE,
                    SoundSource.PLAYERS, 1.0f, reverse ? 0.8f : 1.2f);

                String stageText = stage == 1 ? "Faible" : (stage == 2 ? "Moyen" : "Fort");
                String message = reverse ? "Temps inversé ! (Stade " + stage + " - " + stageText + ")" : "Temps accéléré ! (Stade " + stage + " - " + stageText + ")";
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(message), true);
            } else {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("Pas assez de mana !"), true);
            }

            // Retirer l'effet après une utilisation
            player.removeEffect(CathayMod.TEMPORAL_MANIPULATION_EFFECT);
        }
        return true;
    }

    private boolean manipulateBlock(ServerLevel level, BlockPos pos, boolean reverse, int stage) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        // Crops et plantes
        if (block instanceof CropBlock crop) {
            // Utiliser BlockStateProperties pour accéder à l'age property
            try {
                IntegerProperty ageProperty = (IntegerProperty) state.getProperties().stream()
                    .filter(prop -> prop.getName().equals("age"))
                    .findFirst()
                    .orElse(null);

                if (ageProperty != null && state.hasProperty(ageProperty)) {
                    int currentAge = state.getValue(ageProperty);
                    int maxAge = crop.getMaxAge();

                    if (reverse) {
                        // Régression : retour au début (stade = nombre de niveaux à régresser)
                        if (currentAge > 0) {
                            level.setBlock(pos, state.setValue(ageProperty, Math.max(0, currentAge - stage)), 3);
                            return true;
                        }
                    } else {
                        // Croissance : avancer selon le stade
                        if (currentAge < maxAge) {
                            int newAge = Math.min(maxAge, currentAge + stage);
                            level.setBlock(pos, state.setValue(ageProperty, newAge), 3);
                            return true;
                        }
                    }
                }
            } catch (Exception e) {
                // Si l'accès échoue, ignorer ce bloc
            }
        }

        // Sapling → Arbre (seulement en accélération) - RAPIDE
        if (!reverse && block instanceof SaplingBlock) {
            SaplingBlock sapling = (SaplingBlock) block;
            // Faire pousser plusieurs arbres autour si possible
            level.removeBlock(pos, false);
            sapling.advanceTree(level, pos, state, level.random);

            // 50% de chance de faire pousser un autre arbre à côté
            if (level.random.nextFloat() < 0.5f) {
                BlockPos[] adjacent = {pos.north(), pos.south(), pos.east(), pos.west()};
                BlockPos randomPos = adjacent[level.random.nextInt(adjacent.length)];
                if (level.isEmptyBlock(randomPos) && level.getBlockState(randomPos.below()).getBlock() == net.minecraft.world.level.block.Blocks.GRASS_BLOCK) {
                    level.setBlock(randomPos, state, 3);
                }
            }
            return true;
        }

        // Bamboo, Cactus, Sugar Cane (croissance)
        if (!reverse && (block instanceof BambooStalkBlock || block instanceof CactusBlock || block instanceof SugarCaneBlock)) {
            // Faire pousser vers le haut si possible
            BlockPos above = pos.above();
            if (level.isEmptyBlock(above) && level.getBlockState(pos.below()).getBlock() == block) {
                level.setBlock(above, block.defaultBlockState(), 3);
                return true;
            }
        }

        // Feu (accélération = allumer, inversion = éteindre)
        if (block instanceof FireBlock) {
            if (reverse) {
                level.removeBlock(pos, false);
                return true;
            }
        } else if (!reverse && block instanceof net.minecraft.world.level.block.CampfireBlock campfire) {
            // Allumer le feu de camp
            if (!state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) {
                level.setBlock(pos, state.setValue(net.minecraft.world.level.block.CampfireBlock.LIT, true), 3);
                return true;
            }
        }

        // Évolution de la terre et de la pierre
        if (!reverse) {
            // ACCÉLÉRATION : Herbe courte → Arbre mort (les arbres morts restent morts)
            if (block == net.minecraft.world.level.block.Blocks.SHORT_GRASS || block == net.minecraft.world.level.block.Blocks.TALL_GRASS) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState(), 3);
                return true;
            }
            // Terre → Podzol, Stone → Deepslate → Coal → Iron → Gold → Diamond (avec stades)
            else if (block == net.minecraft.world.level.block.Blocks.DIRT || block == net.minecraft.world.level.block.Blocks.GRASS_BLOCK) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.PODZOL.defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.STONE) {
                // Stone: stade 1 = Deepslate, stade 2 = Coal, stade 3 = Iron
                Block[] progression = {net.minecraft.world.level.block.Blocks.DEEPSLATE,
                                      net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE,
                                      net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE};
                level.setBlock(pos, progression[Math.min(stage - 1, progression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE) {
                // Deepslate: stade 1 = Coal, stade 2 = Iron, stade 3 = Gold
                Block[] progression = {net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE,
                                      net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE,
                                      net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE};
                level.setBlock(pos, progression[Math.min(stage - 1, progression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE) {
                // Coal: stade 1 = Iron, stade 2 = Gold, stade 3 = Diamond
                Block[] progression = {net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE,
                                      net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE,
                                      net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE};
                level.setBlock(pos, progression[Math.min(stage - 1, progression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE) {
                // Iron: stade 1 = Gold, stade 2-3 = Diamond
                Block[] progression = {net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE,
                                      net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE,
                                      net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE};
                level.setBlock(pos, progression[Math.min(stage - 1, progression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE) {
                // Gold: stade 1-3 = Diamond
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState(), 3);
                return true;
            }
            // Oxydation du cuivre : Copper → Exposed → Weathered → Oxidized (avec stades)
            else if (block == net.minecraft.world.level.block.Blocks.COPPER_BLOCK) {
                // Copper: stade 1 = Exposed, stade 2 = Weathered, stade 3 = Oxidized
                Block[] progression = {net.minecraft.world.level.block.Blocks.EXPOSED_COPPER,
                                      net.minecraft.world.level.block.Blocks.WEATHERED_COPPER,
                                      net.minecraft.world.level.block.Blocks.OXIDIZED_COPPER};
                level.setBlock(pos, progression[Math.min(stage - 1, progression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.EXPOSED_COPPER) {
                // Exposed: stade 1 = Weathered, stade 2-3 = Oxidized
                Block[] progression = {net.minecraft.world.level.block.Blocks.WEATHERED_COPPER,
                                      net.minecraft.world.level.block.Blocks.OXIDIZED_COPPER,
                                      net.minecraft.world.level.block.Blocks.OXIDIZED_COPPER};
                level.setBlock(pos, progression[Math.min(stage - 1, progression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.WEATHERED_COPPER) {
                // Weathered: stade 1-3 = Oxidized
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.OXIDIZED_COPPER.defaultBlockState(), 3);
                return true;
            }
            // Oxydation du cuivre coupé (avec stades)
            else if (block == net.minecraft.world.level.block.Blocks.CUT_COPPER) {
                Block[] progression = {net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER,
                                      net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER,
                                      net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER};
                level.setBlock(pos, progression[Math.min(stage - 1, progression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER) {
                Block[] progression = {net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER,
                                      net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER,
                                      net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER};
                level.setBlock(pos, progression[Math.min(stage - 1, progression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER.defaultBlockState(), 3);
                return true;
            }
            // Oxydation des escaliers de cuivre
            else if (block == net.minecraft.world.level.block.Blocks.CUT_COPPER_STAIRS) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, state.getValue(net.minecraft.world.level.block.StairBlock.FACING)).setValue(net.minecraft.world.level.block.StairBlock.HALF, state.getValue(net.minecraft.world.level.block.StairBlock.HALF)).setValue(net.minecraft.world.level.block.StairBlock.SHAPE, state.getValue(net.minecraft.world.level.block.StairBlock.SHAPE)), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER_STAIRS) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, state.getValue(net.minecraft.world.level.block.StairBlock.FACING)).setValue(net.minecraft.world.level.block.StairBlock.HALF, state.getValue(net.minecraft.world.level.block.StairBlock.HALF)).setValue(net.minecraft.world.level.block.StairBlock.SHAPE, state.getValue(net.minecraft.world.level.block.StairBlock.SHAPE)), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER_STAIRS) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, state.getValue(net.minecraft.world.level.block.StairBlock.FACING)).setValue(net.minecraft.world.level.block.StairBlock.HALF, state.getValue(net.minecraft.world.level.block.StairBlock.HALF)).setValue(net.minecraft.world.level.block.StairBlock.SHAPE, state.getValue(net.minecraft.world.level.block.StairBlock.SHAPE)), 3);
                return true;
            }
            // Oxydation des dalles de cuivre
            else if (block == net.minecraft.world.level.block.Blocks.CUT_COPPER_SLAB) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)).setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, state.getValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED)), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER_SLAB) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)).setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, state.getValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED)), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER_SLAB) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)).setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, state.getValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED)), 3);
                return true;
            }
        } else {
            // INVERSION : Arbre mort → Fleur (quelque soit le stade), Fleur → Herbe courte
            if (block == net.minecraft.world.level.block.Blocks.DEAD_BUSH) {
                // En rajeunissement, l'arbre mort devient une fleur (quelque soit le stade)
                Block[] flowers = {
                    net.minecraft.world.level.block.Blocks.DANDELION,
                    net.minecraft.world.level.block.Blocks.POPPY,
                    net.minecraft.world.level.block.Blocks.BLUE_ORCHID,
                    net.minecraft.world.level.block.Blocks.ALLIUM,
                    net.minecraft.world.level.block.Blocks.AZURE_BLUET,
                    net.minecraft.world.level.block.Blocks.RED_TULIP,
                    net.minecraft.world.level.block.Blocks.ORANGE_TULIP,
                    net.minecraft.world.level.block.Blocks.WHITE_TULIP,
                    net.minecraft.world.level.block.Blocks.PINK_TULIP,
                    net.minecraft.world.level.block.Blocks.OXEYE_DAISY
                };
                Block flower = flowers[level.random.nextInt(flowers.length)];
                level.setBlock(pos, flower.defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DANDELION || block == net.minecraft.world.level.block.Blocks.POPPY ||
                block == net.minecraft.world.level.block.Blocks.BLUE_ORCHID || block == net.minecraft.world.level.block.Blocks.ALLIUM ||
                block == net.minecraft.world.level.block.Blocks.AZURE_BLUET || block == net.minecraft.world.level.block.Blocks.RED_TULIP ||
                block == net.minecraft.world.level.block.Blocks.ORANGE_TULIP || block == net.minecraft.world.level.block.Blocks.WHITE_TULIP ||
                block == net.minecraft.world.level.block.Blocks.PINK_TULIP || block == net.minecraft.world.level.block.Blocks.OXEYE_DAISY ||
                block == net.minecraft.world.level.block.Blocks.CORNFLOWER || block == net.minecraft.world.level.block.Blocks.LILY_OF_THE_VALLEY) {
                // Les fleurs rajeunissent en herbe courte
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.SHORT_GRASS.defaultBlockState(), 3);
                return true;
            }
            // INVERSION : Diamond → Gold → Iron → Coal → Deepslate → Stone, Podzol → Dirt/Grass (avec stades)
            else if (block == net.minecraft.world.level.block.Blocks.PODZOL) {
                // Podzol régresse vers Grass Block (plus logique que Dirt)
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.DEEPSLATE.defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE) {
                // Iron: stade 1 = Coal, stade 2 = Deepslate, stade 3 = Stone
                Block[] regression = {net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE,
                                     net.minecraft.world.level.block.Blocks.DEEPSLATE,
                                     net.minecraft.world.level.block.Blocks.STONE};
                level.setBlock(pos, regression[Math.min(stage - 1, regression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE) {
                // Gold: stade 1 = Iron, stade 2 = Coal, stade 3 = Deepslate
                Block[] regression = {net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE,
                                     net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE,
                                     net.minecraft.world.level.block.Blocks.DEEPSLATE};
                level.setBlock(pos, regression[Math.min(stage - 1, regression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE) {
                // Diamond: stade 1 = Gold, stade 2 = Iron, stade 3 = Coal
                Block[] regression = {net.minecraft.world.level.block.Blocks.DEEPSLATE_GOLD_ORE,
                                     net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE,
                                     net.minecraft.world.level.block.Blocks.DEEPSLATE_COAL_ORE};
                level.setBlock(pos, regression[Math.min(stage - 1, regression.length - 1)].defaultBlockState(), 3);
                return true;
            }
            // Dé-oxydation du cuivre : Oxidized → Weathered → Exposed → Copper (avec stades)
            else if (block == net.minecraft.world.level.block.Blocks.OXIDIZED_COPPER) {
                // Oxidized: stade 1 = Weathered, stade 2 = Exposed, stade 3 = Copper
                Block[] regression = {net.minecraft.world.level.block.Blocks.WEATHERED_COPPER,
                                     net.minecraft.world.level.block.Blocks.EXPOSED_COPPER,
                                     net.minecraft.world.level.block.Blocks.COPPER_BLOCK};
                level.setBlock(pos, regression[Math.min(stage - 1, regression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.WEATHERED_COPPER) {
                // Weathered: stade 1 = Exposed, stade 2-3 = Copper
                Block[] regression = {net.minecraft.world.level.block.Blocks.EXPOSED_COPPER,
                                     net.minecraft.world.level.block.Blocks.COPPER_BLOCK,
                                     net.minecraft.world.level.block.Blocks.COPPER_BLOCK};
                level.setBlock(pos, regression[Math.min(stage - 1, regression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.EXPOSED_COPPER) {
                // Exposed: stade 1-3 = Copper
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.COPPER_BLOCK.defaultBlockState(), 3);
                return true;
            }
            // Dé-oxydation du cuivre coupé (avec stades)
            else if (block == net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER) {
                Block[] regression = {net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER,
                                     net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER,
                                     net.minecraft.world.level.block.Blocks.CUT_COPPER};
                level.setBlock(pos, regression[Math.min(stage - 1, regression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER) {
                Block[] regression = {net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER,
                                     net.minecraft.world.level.block.Blocks.CUT_COPPER,
                                     net.minecraft.world.level.block.Blocks.CUT_COPPER};
                level.setBlock(pos, regression[Math.min(stage - 1, regression.length - 1)].defaultBlockState(), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.CUT_COPPER.defaultBlockState(), 3);
                return true;
            }
            // Dé-oxydation des escaliers de cuivre
            else if (block == net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER_STAIRS) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, state.getValue(net.minecraft.world.level.block.StairBlock.FACING)).setValue(net.minecraft.world.level.block.StairBlock.HALF, state.getValue(net.minecraft.world.level.block.StairBlock.HALF)).setValue(net.minecraft.world.level.block.StairBlock.SHAPE, state.getValue(net.minecraft.world.level.block.StairBlock.SHAPE)), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER_STAIRS) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, state.getValue(net.minecraft.world.level.block.StairBlock.FACING)).setValue(net.minecraft.world.level.block.StairBlock.HALF, state.getValue(net.minecraft.world.level.block.StairBlock.HALF)).setValue(net.minecraft.world.level.block.StairBlock.SHAPE, state.getValue(net.minecraft.world.level.block.StairBlock.SHAPE)), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER_STAIRS) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.CUT_COPPER_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, state.getValue(net.minecraft.world.level.block.StairBlock.FACING)).setValue(net.minecraft.world.level.block.StairBlock.HALF, state.getValue(net.minecraft.world.level.block.StairBlock.HALF)).setValue(net.minecraft.world.level.block.StairBlock.SHAPE, state.getValue(net.minecraft.world.level.block.StairBlock.SHAPE)), 3);
                return true;
            }
            // Dé-oxydation des dalles de cuivre
            else if (block == net.minecraft.world.level.block.Blocks.OXIDIZED_CUT_COPPER_SLAB) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)).setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, state.getValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED)), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.WEATHERED_CUT_COPPER_SLAB) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)).setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, state.getValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED)), 3);
                return true;
            } else if (block == net.minecraft.world.level.block.Blocks.EXPOSED_CUT_COPPER_SLAB) {
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.CUT_COPPER_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)).setValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED, state.getValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED)), 3);
                return true;
            }
        }

        return false;
    }

    private void spawnParticles(ServerLevel level, double x, double y, double z, boolean reverse) {
        if (reverse) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y, z, 10, 0.3, 0.3, 0.3, 0.05);
            level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 5, 0.2, 0.2, 0.2, 0.1);
        } else {
            level.sendParticles(ParticleTypes.PORTAL, x, y, z, 10, 0.3, 0.3, 0.3, 0.05);
            level.sendParticles(ParticleTypes.END_ROD, x, y, z, 5, 0.2, 0.2, 0.2, 0.1);
        }
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true; // S'applique à chaque tick pour la phase de charge
    }
}
