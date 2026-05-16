package fr.cathay.mod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import java.util.List;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import fr.cathay.mod.attachment.ManaData;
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
                            // Peau de Plomb requiert la Deuxième étape
                            requiredTier = "Deuxième étape";
                            requiredManaMax = 500;
                        } else if (effectId.equals(CathayMod.METAL_SPIKE_EFFECT.getId())) {
                            // Éclat Perforant requiert la Deuxième étape
                            requiredTier = "Deuxième étape";
                            requiredManaMax = 500;
                        } else if (effectId.equals(CathayMod.RUST_EFFECT.getId())) {
                            // Rouille requiert la Deuxième étape
                            requiredTier = "Deuxième étape";
                            requiredManaMax = 500;
                        } else if (effectId.equals(CathayMod.GOLD_TRANSMUTATION_EFFECT.getId())) {
                            // Ultime Transmutation requiert la Première étape
                            requiredTier = "Première étape";
                            requiredManaMax = 1000;
                        } else if (effectId.equals(CathayMod.TRANSMUTATION_EFFECT.getId())) {
                            // Transmutation requiert la Troisième étape
                            requiredTier = "Troisième étape";
                            requiredManaMax = 100;
                        } else if (effectId.equals(CathayMod.FIREBALL_EFFECT.getId())) {
                            requiredTier = "Première étape";
                            requiredManaMax = 1000;
                        } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                            requiredTier = "Deuxième étape";
                            requiredManaMax = 500;
                        } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                            // Souffle du Dragon requiert la Deuxième étape
                            requiredTier = "Deuxième étape";
                            requiredManaMax = 500;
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

                        if (effectId.equals(CathayMod.LEAD_SKIN_EFFECT.getId())) {
                            cost = 30.0f;
                        } else if (effectId.equals(CathayMod.METAL_SPIKE_EFFECT.getId())) {
                            cost = 25.0f;
                        } else if (effectId.equals(CathayMod.RUST_EFFECT.getId())) {
                            cost = 40.0f;
                        } else if (effectId.equals(CathayMod.GOLD_TRANSMUTATION_EFFECT.getId())) {
                            cost = 100.0f;
                        } else if (effectId.equals(CathayMod.TRANSMUTATION_EFFECT.getId())) {
                            cost = 10.0f;
                        } else if (effectId.equals(CathayMod.FIREBALL_EFFECT.getId())) {
                            cost = 30.0f;
                        } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                            cost = 40.0f;
                        } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                            cost = 60.0f;
                        }

                        // Consommer le mana
                        ManaData newManaData = manaData.subtract(cost);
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
                        } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                            cooldown = 600; // 30 secondes
                        } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                            cooldown = 300; // 15 secondes
                        }
                        SkillData newSkillData = skillData.setCooldown(effectId, cooldown);
                        player.setData(CathayMod.SKILLS, newSkillData);

                        if (player instanceof ServerPlayer serverPlayer) {
                            PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(newManaData));
                            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                        }

                        // Appliquer l'effet
                        if (effectId.equals(CathayMod.LEAD_SKIN_EFFECT.getId())) {
                            player.addEffect(new MobEffectInstance(CathayMod.LEAD_SKIN_EFFECT, 600, 0)); // 30 secondes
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
                            player.displayClientMessage(Component.literal("Éclat Perforant !"), true);
                            if (!player.level().isClientSide) {
                                Vec3 look = player.getLookAngle();
                                for (int i = 0; i < 5; i++) {
                                    fr.cathay.mod.entity.MetalSpikeEntity spike = new fr.cathay.mod.entity.MetalSpikeEntity(player.level(), player);
                                    // Ajouter un peu de dispersion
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
                                    }
                                }
                            }
                        } else if (effectId.equals(CathayMod.FIREBALL_EFFECT.getId())) {
                            player.displayClientMessage(Component.literal("Boule de Feu !"), true);
                            if (!player.level().isClientSide) {
                                fr.cathay.mod.entity.FireballEntity fireball = new fr.cathay.mod.entity.FireballEntity(player.level(), player);
                                Vec3 look = player.getLookAngle();
                                fireball.setDeltaMovement(look.scale(1.2));
                                player.level().addFreshEntity(fireball);
                                
                                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                    SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.0f, 1.0f);
                            }
                        } else if (effectId.equals(CathayMod.CLOAK_OF_FLAMES_EFFECT.getId())) {
                            player.displayClientMessage(Component.literal("Manteau de Flammes !"), true);
                            if (!player.level().isClientSide) {
                                player.addEffect(new MobEffectInstance(CathayMod.CLOAK_OF_FLAMES_EFFECT, 400, 0)); // 20 secondes
                                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
                                
                                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                    SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
                                
                                if (player.level() instanceof ServerLevel serverLevel) {
                                    serverLevel.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
                                }
                            }
                        } else if (effectId.equals(CathayMod.DRAGON_BREATH_EFFECT.getId())) {
                            player.displayClientMessage(Component.literal("Souffle du Dragon !"), true);
                            if (!player.level().isClientSide) {
                                SkillData updatedSkillData = player.getData(CathayMod.SKILLS).startDragonBreath(200); // 10 secondes
                                player.setData(CathayMod.SKILLS, updatedSkillData);
                                if (player instanceof ServerPlayer serverPlayer) {
                                    PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(updatedSkillData));
                                }
                                
                                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                    SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
                                
                                if (player.level() instanceof ServerLevel serverLevel) {
                                    serverLevel.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
                                }
                            }
                        } else {
                            player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), 200, 0, false, false, true));
                        }
                    } else {
                        player.displayClientMessage(Component.literal("Pas assez de mana !"), true);
                    }
                }
            }
        });
    }
}
