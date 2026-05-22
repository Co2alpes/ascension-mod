package fr.cathay.mod;
 
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import fr.cathay.mod.attachment.SkillTreeData;
import fr.cathay.mod.network.SyncManaPacket;
import fr.cathay.mod.network.SyncSkillsPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.util.List;

import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

@EventBusSubscriber(modid = CathayMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class ManaEventHandler {

    @SubscribeEvent
    public static void onLivingDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Vérifier si le joueur a l'effet de Retour dans le Passé
            if (player.hasEffect(CathayMod.PERSONAL_TIME_REWIND_EFFECT)) {
                net.minecraft.nbt.CompoundTag data = player.getPersistentData();

                // Vérifier si des données de sauvegarde existent
                if (data.contains("TimeRewindX") && data.contains("TimeRewindY") &&
                    data.contains("TimeRewindZ") && data.contains("TimeRewindHealth")) {

                    // Annuler la mort
                    event.setCanceled(true);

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

                    // Retirer l'effet et nettoyer les données
                    player.removeEffect(CathayMod.PERSONAL_TIME_REWIND_EFFECT);
                    data.remove("TimeRewindX");
                    data.remove("TimeRewindY");
                    data.remove("TimeRewindZ");
                    data.remove("TimeRewindHealth");

                    // Appliquer un cooldown
                    SkillData skillData = player.getData(CathayMod.SKILLS);
                    ResourceLocation effectId = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(CathayMod.PERSONAL_TIME_REWIND_EFFECT.get());
                    if (effectId != null) {
                        SkillData newSkillData = skillData.setCooldown(effectId, 1200); // 1 minute
                        player.setData(CathayMod.SKILLS, newSkillData);
                        PacketDistributor.sendToPlayer(player, new fr.cathay.mod.network.SyncSkillsPacket(newSkillData));
                    }

                    player.displayClientMessage(Component.literal("§aRetour dans le passé ! Vous avez échappé à la mort."), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.hasEffect(CathayMod.CLOAK_OF_FLAMES_EFFECT)) {
                DamageSource source = event.getSource();
                if (source.getDirectEntity() instanceof LivingEntity attacker) {
                    attacker.igniteForSeconds(5);
                    // Also some particles for the impact
                    if (player.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.FLAME,
                                attacker.getX(), attacker.getY() + attacker.getBbHeight() / 2, attacker.getZ(),
                                10, 0.2, 0.2, 0.2, 0.1);
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onItemToss(net.neoforged.neoforge.event.entity.item.ItemTossEvent event) {
        net.minecraft.world.entity.player.Player player = event.getPlayer();
        SkillData skillData = player.getData(CathayMod.SKILLS);
        if (skillData.swordReinforcementTicks() > 0) {
            net.minecraft.world.entity.item.ItemEntity itemEntity = event.getEntity();
            if (itemEntity.getItem().getItem() instanceof net.minecraft.world.item.SwordItem) {
                net.minecraft.world.item.ItemStack stack = itemEntity.getItem();
                net.minecraft.nbt.CompoundTag tag = stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
                tag.putBoolean("Reinforced", true);
                stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
            }
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity itemEntity) {
            if (!itemEntity.level().isClientSide() && itemEntity.level() instanceof ServerLevel serverLevel) {
                if (itemEntity.getItem().getItem() instanceof net.minecraft.world.item.SwordItem) {
                    // Vérifier si l'épée appartient à un joueur sous effet de renforcement
                    // C'est difficile sans attachement sur l'ItemEntity.
                    // Pour simplifier selon la demande "si on lache l'épée, les particules suivent celle-ci",
                    // On peut vérifier si l'item a un tag spécial ajouté lors du drop par un joueur renforcé.
                    if (itemEntity.getItem().getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag().contains("Reinforced")) {
                        if (itemEntity.level().getGameTime() % 5 == 0) {
                            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                                    itemEntity.getX(), itemEntity.getY() + 0.2, itemEntity.getZ(),
                                    3, 0.1, 0.1, 0.1, 0.02);
                        }
                    }
                }
            }
        }
        if (event.getEntity() instanceof LivingEntity entity) {
            if (!entity.level().isClientSide() && entity.level() instanceof ServerLevel serverLevel) {
                MobEffectInstance effect = entity.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                // On vérifie si l'entité a l'effet de la lance (amplificateur 6)
                if (effect != null && effect.getAmplifier() == 6) {
                    if (entity.level().getGameTime() % 5 == 0) { // Toutes les 5 ticks pour éviter de surcharger
                        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                entity.getX(), entity.getY() + entity.getBbHeight() / 2.0, entity.getZ(),
                                3, 0.3, 0.3, 0.3, 0.1);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            long gameTime = player.level().getGameTime();
            SkillData skillData = player.getData(CathayMod.SKILLS);
            ManaData manaData = player.getData(CathayMod.MANA);

            if (skillData.isCombatFocusActive()) {
                // Appliquer l'effet de Concentration de combat qui regroupe tout (via attributs)
                player.addEffect(new MobEffectInstance(CathayMod.COMBAT_FOCUS_EFFECT, 5, 0, false, false, true));

                // Consommer du mana (ex: 2 par seconde)
                if (gameTime % 20 == 0) {
                    float cost = 2.0f;
                    if (manaData.mana() >= cost) {
                        manaData = manaData.subtract(cost);
                        player.setData(CathayMod.MANA, manaData);
                        PacketDistributor.sendToPlayer(player, new SyncManaPacket(manaData));
                    } else {
                        // Pas assez de mana, on désactive
                        SkillData newSkillData = skillData.setCombatFocusActive(false);
                        player.setData(CathayMod.SKILLS, newSkillData);
                        PacketDistributor.sendToPlayer(player, new SyncSkillsPacket(newSkillData));
                        player.displayClientMessage(Component.literal("§cPlus assez de mana pour la Concentration de combat !"), true);
                        skillData = newSkillData;
                    }
                }
            }

            if (skillData.isFlyingSwordActive()) {
                // Appliquer l'effet visuel
                player.addEffect(new MobEffectInstance(CathayMod.FLYING_SWORD_EFFECT, 5, 0, false, false, true));

                // Gérer l'entité de l'épée volante
                if (player.level() instanceof ServerLevel serverLevel) {
                    boolean found = false;
                    for (net.minecraft.world.entity.Entity entity : serverLevel.getAllEntities()) {
                        if (entity instanceof fr.cathay.mod.entity.FlyingSwordEntity fse && fse.getOwner() == player) {
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        fr.cathay.mod.entity.FlyingSwordEntity sword = new fr.cathay.mod.entity.FlyingSwordEntity(serverLevel, player);
                        serverLevel.addFreshEntity(sword);
                    }
                }

                // Consommer du mana (ex: 1 par seconde)
                if (gameTime % 20 == 0) {
                    float cost = 1.0f;
                    if (manaData.mana() >= cost) {
                        manaData = manaData.subtract(cost);
                        player.setData(CathayMod.MANA, manaData);
                        PacketDistributor.sendToPlayer(player, new SyncManaPacket(manaData));
                    } else {
                        // Pas assez de mana, on désactive
                        SkillData newSkillData = skillData.setFlyingSwordActive(false);
                        player.setData(CathayMod.SKILLS, newSkillData);
                        PacketDistributor.sendToPlayer(player, new SyncSkillsPacket(newSkillData));
                        player.displayClientMessage(Component.literal("§cPlus assez de mana pour l'Épée Volante !"), true);
                        skillData = newSkillData;
                    }
                }
            }

            // Gérer les effets de l'arbre de compétences
            SkillTreeData treeData = player.getData(CathayMod.SKILL_TREE);
            
            // Renforcement d'épée (Ascendant)
            if (skillData.swordReinforcementTicks() > 0) {
                // Effet visuel des particules bleues autour de l'épée tenue
                if (player.level() instanceof ServerLevel serverLevel) {
                    net.minecraft.world.item.ItemStack stack = player.getMainHandItem();
                    if (stack.getItem() instanceof net.minecraft.world.item.SwordItem) {
                        // Particules autour de l'épée en main
                        // On calcule une position décalée par rapport au regard du joueur pour simuler la position de l'épée
                        Vec3 look = player.getLookAngle();
                        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
                        if (side.lengthSqr() < 0.01) side = new Vec3(1, 0, 0); // Cas où on regarde vers le haut/bas
                        
                        // Décalage vers la droite (main droite par défaut) et un peu vers l'avant
                        Vec3 handPos = player.getEyePosition().add(look.scale(0.5)).add(side.scale(0.35));

                        for (int i = 0; i < 2; i++) {
                            double px = handPos.x + (player.level().random.nextDouble() - 0.5) * 0.2;
                            double py = handPos.y - 0.3 + (player.level().random.nextDouble() - 0.5) * 0.2;
                            double pz = handPos.z + (player.level().random.nextDouble() - 0.5) * 0.2;
                            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 1, 0.02, 0.02, 0.02, 0.01);
                        }
                    }
                }
                
                // Augmentation des dégâts d'épée
                if (player.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem) {
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 5, 1, false, false, false));
                }
            }
            
            // Renforcement des poings (Ascendant)
            if (skillData.fistReinforcementTicks() > 0) {
                // Effet visuel des particules bleues autour des deux mains
                if (player.level() instanceof ServerLevel serverLevel) {
                    if (player.getMainHandItem().isEmpty()) {
                        Vec3 look = player.getLookAngle();
                        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
                        if (side.lengthSqr() < 0.01) side = new Vec3(1, 0, 0);

                        // Main droite
                        Vec3 rightHandPos = player.getEyePosition().add(look.scale(0.5)).add(side.scale(0.35));
                        // Main gauche
                        Vec3 leftHandPos = player.getEyePosition().add(look.scale(0.5)).add(side.scale(-0.35));

                        for (Vec3 handPos : new Vec3[]{rightHandPos, leftHandPos}) {
                            for (int i = 0; i < 2; i++) {
                                double px = handPos.x + (player.level().random.nextDouble() - 0.5) * 0.2;
                                double py = handPos.y - 0.3 + (player.level().random.nextDouble() - 0.5) * 0.2;
                                double pz = handPos.z + (player.level().random.nextDouble() - 0.5) * 0.2;
                                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 1, 0.02, 0.02, 0.02, 0.01);
                            }
                        }
                    }
                }

                // Augmentation des dégâts des poings
                if (player.getMainHandItem().isEmpty()) {
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 5, 1, false, false, false));
                }
            }

            if (treeData.isUnlocked("human_vitality")) {
                if (gameTime % 100 == 0) { // Toutes le 5 secondes
                    player.heal(1.0f);
                }
            }
            if (treeData.isUnlocked("dragon_scales")) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 5, 0, false, false, true));
            }
            if (treeData.isUnlocked("swordsman_sharpness")) {
                if (player.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem) {
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 5, 0, false, false, true));
                }
            }

            // Marche des Cendres (Passif)
            if (player.hasEffect(CathayMod.ASH_WALKER_EFFECT)) {
                if (player.onGround()) {
                    BlockPos pos = player.blockPosition();
                    int radius = 2; // Rayon de l'effet
                    for (BlockPos p : BlockPos.betweenClosed(pos.offset(-radius, -1, -radius), pos.offset(radius, -1, radius))) {
                        if (p.closerToCenterThan(player.position(), radius + 1)) {
                            BlockState state = player.level().getBlockState(p);
                            if (state.is(Blocks.LAVA) && state.getFluidState().isSource()) {
                                player.level().setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
                            } else if (state.is(Blocks.LAVA)) {
                                player.level().setBlockAndUpdate(p, Blocks.MAGMA_BLOCK.defaultBlockState());
                            }
                        }
                    }
                }
            }

            if (skillData.dragonBreathTicks() > 0) {
                if (player.level() instanceof ServerLevel serverLevel) {
                    double maxDistance = 10.0; // Portée du cône
                    double coneAngle = Math.toRadians(60); // Angle du cône (60 degrés)

                    Vec3 lookVec = player.getLookAngle();
                    double playerYaw = Math.atan2(lookVec.z, lookVec.x);

                    // Rendu des particules en cône devant le joueur
                    for (int i = 0; i < 20; i++) {
                        double dist = player.getRandom().nextDouble() * maxDistance;
                        double spreadAngle = (player.getRandom().nextDouble() - 0.5) * coneAngle;
                        double finalAngle = playerYaw + spreadAngle;

                        double px = player.getX() + Math.cos(finalAngle) * dist;
                        double pz = player.getZ() + Math.sin(finalAngle) * dist;
                        double py = player.getY() + player.getEyeHeight() + (player.getRandom().nextDouble() - 0.5) * 2.0;

                        serverLevel.sendParticles(ParticleTypes.FLAME, px, py, pz, 1, 0.1, 0.1, 0.1, 0.02);
                        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 1, 0.05, 0.05, 0.05, 0.01);

                        if (player.getRandom().nextBoolean()) {
                            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, px, py + 0.3, pz, 1, 0.05, 0.05, 0.05, 0.02);
                        }
                    }

                    if (gameTime % 4 == 0) {
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 0.7f + player.getRandom().nextFloat() * 0.3f);
                    }

                    // Détection des entités dans le cône
                    AABB area = player.getBoundingBox().inflate(maxDistance);
                    List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class, area);

                    for (LivingEntity target : targets) {
                        if (target != player) {
                            // Vérifier si la cible est dans le cône
                            Vec3 toTarget = target.position().subtract(player.position()).normalize();
                            double dotProduct = lookVec.dot(toTarget);
                            double angleToTarget = Math.acos(Math.max(-1.0, Math.min(1.0, dotProduct)));

                            double distance = player.distanceTo(target);
                            if (distance <= maxDistance && angleToTarget <= coneAngle / 2) {
                                target.hurt(player.damageSources().mobAttack(player), 3.0f);
                                target.igniteForSeconds(5);
                            }
                        }
                    }
                }
            }

            // Traitement de la canalisation
            if (skillData.channelingSkill().isPresent()) {
                ResourceLocation skillId = skillData.channelingSkill().get();
                SkillData newSkillData = skillData.tickChanneling();
                player.setData(CathayMod.SKILLS, newSkillData);
                skillData = newSkillData;

                if (skillId.equals(CathayMod.METAL_SPIKE_EFFECT.getId())) {
                    // Coût : 1 mana tous les 2 ticks (10 mana/sec)
                    if (skillData.channelingTicks() % 2 == 0) {
                        if (manaData.mana() >= 1.0f) {
                            manaData = manaData.subtract(1.0f);
                            player.setData(CathayMod.MANA, manaData);
                            PacketDistributor.sendToPlayer(player, new SyncManaPacket(manaData));

                            // Tirer un pic de métal
                            if (player.level() instanceof ServerLevel serverLevel) {
                                Vec3 look = player.getLookAngle();
                                fr.cathay.mod.entity.MetalSpikeEntity spike = new fr.cathay.mod.entity.MetalSpikeEntity(player.level(), player);
                                // Un peu de dispersion aléatoire
                                Vec3 velocity = look.add((player.getRandom().nextDouble() - 0.5) * 0.1, 
                                                       (player.getRandom().nextDouble() - 0.5) * 0.1, 
                                                       (player.getRandom().nextDouble() - 0.5) * 0.1).normalize().scale(2.0);
                                spike.setDeltaMovement(velocity);
                                player.level().addFreshEntity(spike);
                            
                                // Son discret
                                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), 
                                    SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.PLAYERS, 0.5f, 1.8f);
                            }
                        } else {
                            // Plus de mana, arrêter la canalisation
                            newSkillData = skillData.setChanneling(null);
                            player.setData(CathayMod.SKILLS, newSkillData);
                            skillData = newSkillData;
                            player.displayClientMessage(Component.literal("Mana insuffisant !"), true);
                        }
                    }
                }
            }

            // Gestion de Frappe d'Éclair active
            if (skillData.isLightningStrikeActive()) {
                if (player.level() instanceof ServerLevel serverLevel) {
                    // Décrémenter le compteur de ticks
                    skillData = skillData.tickLightningStrike();
                    player.setData(CathayMod.SKILLS, skillData);

                    // Vérifier si le temps est écoulé
                    if (skillData.lightningStrikeTicks() <= 0) {
                        SkillData newSkillData = skillData.setLightningStrikeActive(false);
                        // Appliquer le cooldown de 10 secondes
                        newSkillData = newSkillData.setCooldown(CathayMod.LIGHTNING_STRIKE_EFFECT.getId(), 200);
                        player.setData(CathayMod.SKILLS, newSkillData);
                        PacketDistributor.sendToPlayer(player, new SyncSkillsPacket(newSkillData));
                        skillData = newSkillData;
                        player.displayClientMessage(Component.literal("Frappe d'Éclair terminée !"), true);
                    } else {
                        // Vérifier à chaque tick si la cible verrouillée existe encore
                        LivingEntity lockedTarget = null;
                        if (skillData.lightningStrikeTargetUUID().isPresent()) {
                            java.util.UUID targetUUID = skillData.lightningStrikeTargetUUID().get();
                            Entity entity = serverLevel.getEntity(targetUUID);
                            if (entity instanceof LivingEntity living && living.isAlive() && !living.isAlliedTo(player)) {
                                double dist = player.distanceToSqr(living);
                                if (dist <= 20.0 * 20.0) {
                                    lockedTarget = living;
                                }
                            }
                        }

                        if (lockedTarget == null) {
                            // Cible morte ou perdue, désactiver immédiatement
                            SkillData newSkillData = skillData.setLightningStrikeActive(false);
                            player.setData(CathayMod.SKILLS, newSkillData);
                            PacketDistributor.sendToPlayer(player, new SyncSkillsPacket(newSkillData));
                            skillData = newSkillData;
                            player.displayClientMessage(Component.literal("Cible perdue !"), true);
                        } else {
                            // Consommer du mana toutes les 10 ticks (0.5 seconde)
                            if (gameTime % 10 == 0) {
                            float cost = 5.0f;
                            if (manaData.mana() >= cost) {
                                manaData = manaData.subtract(cost);
                                player.setData(CathayMod.MANA, manaData);
                                PacketDistributor.sendToPlayer(player, new SyncManaPacket(manaData));

                                // Lancer un éclair vers la cible verrouillée
                                Vec3 targetPos = lockedTarget.position().add(0, lockedTarget.getBbHeight() / 2, 0);

                                fr.cathay.mod.entity.LightningBoltEntity lightning = new fr.cathay.mod.entity.LightningBoltEntity(player.level(), player);
                                lightning.setTargetPosition(targetPos);
                                lightning.setDeltaMovement(Vec3.ZERO);
                                player.level().addFreshEntity(lightning);

                                // Particules et son
                                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 5, 0.3, 0.5, 0.3, 0.05);

                                if (gameTime % 20 == 0) {
                                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.3f, 1.5f);
                                }
                            } else {
                                // Plus de mana, désactiver
                                SkillData newSkillData = skillData.setLightningStrikeActive(false);
                                player.setData(CathayMod.SKILLS, newSkillData);
                                PacketDistributor.sendToPlayer(player, new SyncSkillsPacket(newSkillData));
                                skillData = newSkillData;
                                player.displayClientMessage(Component.literal("Mana insuffisant !"), true);
                            }
                            }
                        }
                    }
                }
            }

            // Gérer la méditation
            if (skillData.isMeditating()) {
                // Immobiliser le joueur (Lenteur extrême + Jump Boost négatif ou simplement Lenteur suffit souvent)
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 10, false, false, false));
                
                // Particules bleues pendant la méditation
                if (gameTime % 5 == 0 && player.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.WITCH,
                            player.getX(), player.getY() + 0.1, player.getZ(),
                            5, 0.3, 0.5, 0.3, 0.0);
                    
                    serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, 
                            player.getX(), player.getY() + 0.5, player.getZ(),
                            2, 0.4, 0.6, 0.4, 0.02);
                }

                // Régénérer le mana plus vite pendant la méditation (ex: 2 par seconde)
                if (gameTime % 10 == 0) {
                    if (manaData.mana() < manaData.maxMana()) {
                        manaData = manaData.add(1.0f);
                        player.setData(CathayMod.MANA, manaData);
                        PacketDistributor.sendToPlayer(player, new SyncManaPacket(manaData));
                    }
                }

                // Gérer le gain de mana permanent
                SkillData newSkillData = skillData.tickMeditation();
                if (manaData.mana() >= manaData.maxMana()) {
                    // Si le mana est à fond, on vérifie si 10 secondes (200 ticks) sont passées
                    if (newSkillData.meditationTicks() >= 200) {
                        String oldTier = manaData.getTierName();
                        manaData = manaData.withMaxMana(manaData.maxMana() + 1.0f).withMana(manaData.maxMana() + 1.0f);
                        player.setData(CathayMod.MANA, manaData);
                        newSkillData = newSkillData.resetMeditationTicks();
                        
                        String newTier = manaData.getTierName();
                        if (!oldTier.equals(newTier)) {
                            player.displayClientMessage(Component.literal("§6Félicitations ! Vous avez atteint le palier : " + newTier + " !"), false);
                        } else {
                            player.displayClientMessage(Component.literal("Votre mana maximum a augmenté ! (" + (int)manaData.maxMana() + ")"), true);
                        }
                        
                        PacketDistributor.sendToPlayer(player, new SyncManaPacket(manaData));
                    }
                } else {
                    // Si le mana n'est pas à fond, on réinitialise peut-être les ticks ou on attend ?
                    // La demande dit "si le mana est à fond, toute les 10 secondes le joueurs gagne 1 de mana permanent"
                    // On va réinitialiser si le mana redescend pour simplifier, ou simplement ne pas compter.
                    // Pour être fidèle, on ne réinitialise que si on arrête de méditer (géré dans setMeditating)
                    // Mais on ne doit pas incrémenter si mana non max selon ma lecture.
                }
                
                if (newSkillData != skillData) {
                    player.setData(CathayMod.SKILLS, newSkillData);
                    skillData = newSkillData; // Mettre à jour pour la suite de la méthode
                }
            } else {
                // Régénérer le mana normalement (1 par seconde)
                if (gameTime % 20 == 0) {
                    if (manaData.mana() < manaData.maxMana()) {
                        manaData = manaData.add(1.0f);
                        player.setData(CathayMod.MANA, manaData);
                        PacketDistributor.sendToPlayer(player, new SyncManaPacket(manaData));
                    }
                }
            }

            // Traitement du combo de l'Épée du Démon Céleste
            if (skillData.comboTicks() > 0) {
                net.minecraft.world.entity.Entity target = player.level().getEntity(skillData.comboTargetId());
                if (target instanceof LivingEntity livingTarget && livingTarget.isAlive() && player.distanceToSqr(target) <= 25.0) {
                    // Utiliser les dégâts de l'objet en main pour chaque coup
                    float damage = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
                    livingTarget.hurt(player.damageSources().playerAttack(player), damage);
                    
                    // Appliquer les effets on-hit manuellement car hurt() ne déclenche pas hurtEnemy()
                    if (player.getMainHandItem().getItem() instanceof CelestialDemonSwordItem sword) {
                        sword.hurtEnemy(player.getMainHandItem(), livingTarget, player);
                    }
                    
                    // Ajouter l'effet de slash (SWEEP_ATTACK)
                    if (player.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                                livingTarget.getX(), livingTarget.getY() + livingTarget.getBbHeight() / 2.0, livingTarget.getZ(),
                                1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
            }

            // Traitement de la Zone des fleurs de Pruniers
            if (skillData.plumBlossomTicks() > 0) {
                if (player.level() instanceof ServerLevel serverLevel) {
                    // Particules roses dans la zone (16 blocs)
                    for (int i = 0; i < 10; i++) {
                        double px = player.getX() + (player.level().random.nextDouble() - 0.5) * 32.0;
                        double py = player.getY() + player.level().random.nextDouble() * 5.0;
                        double pz = player.getZ() + (player.level().random.nextDouble() - 0.5) * 32.0;
                        serverLevel.sendParticles(ParticleTypes.CHERRY_LEAVES, px, py, pz, 1, 0.1, 0.1, 0.1, 0.05);
                    }

                    // Dégâts périodiques (toutes les secondes = 20 ticks)
                    if (skillData.plumBlossomTicks() % 20 == 0) {
                        AABB area = player.getBoundingBox().inflate(16.0D);
                        List<LivingEntity> entities = player.level().getEntitiesOfClass(LivingEntity.class, area,
                                entity -> entity != player && !entity.isAlliedTo(player));

                        for (LivingEntity entity : entities) {
                            // 5% de la vie max
                            float damage = entity.getMaxHealth() * 0.05f;
                            entity.hurt(player.damageSources().playerAttack(player), damage);
                            
                            // Particules sur les ennemis touchés
                            serverLevel.sendParticles(ParticleTypes.CHERRY_LEAVES,
                                    entity.getX(), entity.getY() + entity.getBbHeight() / 2.0, entity.getZ(),
                                    5, 0.3, 0.3, 0.3, 0.1);
                        }
                    }
                }
            }

            // Traitement du Coup Multiple d'Épée
            if (skillData.multiStrikeTicks() > 0) {
                if (player.level() instanceof ServerLevel serverLevel) {
                    // Toutes les 5 ticks, on effectue un coup (6 coups au total sur 30 ticks)
                    if (skillData.multiStrikeTicks() % 5 == 0) {
                        float damage = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
                        double range = 5.0;
                        double coneAngle = 60.0; // Angle total du cône en degrés
                        
                        Vec3 look = player.getLookAngle();
                        AABB searchArea = player.getBoundingBox().inflate(range);
                        List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class, searchArea,
                                entity -> entity != player && entity.isAlive() && !entity.isAlliedTo(player));

                        for (LivingEntity target : targets) {
                            Vec3 toTarget = target.position().subtract(player.position()).normalize();
                            double angle = Math.acos(look.dot(toTarget)) * (180.0 / Math.PI);
                            
                            if (angle <= coneAngle / 2.0 && player.distanceTo(target) <= range) {
                                target.hurt(player.damageSources().playerAttack(player), damage);
                                
                                // Effet visuel sur la cible
                                serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                                        target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ(),
                                        1, 0.1, 0.1, 0.1, 0.0);
                            }
                        }
                        
                        // Effet visuel du coup en cône
                        for (int i = 0; i < 10; i++) {
                            double angleOff = (player.level().random.nextDouble() - 0.5) * coneAngle * (Math.PI / 180.0);
                            Vec3 particleDir = look.yRot((float) angleOff);
                            double dist = 1.0 + player.level().random.nextDouble() * (range - 1.0);
                            Vec3 pPos = player.getEyePosition().add(particleDir.scale(dist));
                            serverLevel.sendParticles(ParticleTypes.CRIT, pPos.x, pPos.y, pPos.z, 1, 0.1, 0.1, 0.1, 0.1);
                        }
                    }
                }
            }

            // Traitement du Coup Multiple de Poings
            if (skillData.multiFistStrikeTicks() > 0) {
                if (player.level() instanceof ServerLevel serverLevel) {
                    // Toutes les 5 ticks, on effectue un coup (6 coups au total sur 30 ticks)
                    if (skillData.multiFistStrikeTicks() % 5 == 0) {
                        float damage = (float) player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
                        double range = 4.0; // Un peu moins de portée que l'épée
                        double coneAngle = 90.0; // Plus large mais plus court
                        
                        Vec3 look = player.getLookAngle();
                        AABB searchArea = player.getBoundingBox().inflate(range);
                        List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class, searchArea,
                                entity -> entity != player && entity.isAlive() && !entity.isAlliedTo(player));

                        for (LivingEntity target : targets) {
                            Vec3 toTarget = target.position().subtract(player.position()).normalize();
                            double angle = Math.acos(look.dot(toTarget)) * (180.0 / Math.PI);
                            
                            if (angle <= coneAngle / 2.0 && player.distanceTo(target) <= range) {
                                target.hurt(player.damageSources().playerAttack(player), damage);
                                
                                // Effet visuel sur la cible (critiques de poing)
                                serverLevel.sendParticles(ParticleTypes.CRIT,
                                        target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ(),
                                        3, 0.1, 0.1, 0.1, 0.1);
                            }
                        }
                        
                        // Effet visuel du coup (particules de fumée/nuage pour simuler les poings rapides)
                        for (int i = 0; i < 5; i++) {
                            double angleOff = (player.level().random.nextDouble() - 0.5) * coneAngle * (Math.PI / 180.0);
                            Vec3 particleDir = look.yRot((float) angleOff);
                            double dist = 1.0 + player.level().random.nextDouble() * (range - 1.0);
                            Vec3 pPos = player.getEyePosition().add(particleDir.scale(dist));
                            serverLevel.sendParticles(ParticleTypes.CLOUD, pPos.x, pPos.y, pPos.z, 1, 0.05, 0.05, 0.05, 0.05);
                        }
                    }
                }
            }

            // Gérer le Retour dans le Passé Personnel
            if (player.hasEffect(CathayMod.PERSONAL_TIME_REWIND_EFFECT)) {
                // Consommer du mana toutes les secondes
                if (gameTime % 20 == 0) {
                    float cost = 3.0f; // 3 mana par seconde
                    if (manaData.mana() >= cost) {
                        manaData = manaData.subtract(cost);
                        player.setData(CathayMod.MANA, manaData);
                        PacketDistributor.sendToPlayer(player, new SyncManaPacket(manaData));

                        // Particules vertes cyan autour du joueur
                        if (player.level() instanceof ServerLevel serverLevel) {
                            serverLevel.sendParticles(ParticleTypes.GLOW,
                                player.getX(), player.getY() + 1.0, player.getZ(),
                                3, 0.3, 0.5, 0.3, 0.05);
                            serverLevel.sendParticles(ParticleTypes.END_ROD,
                                player.getX(), player.getY() + 0.5, player.getZ(),
                                2, 0.2, 0.3, 0.2, 0.02);
                        }
                    } else {
                        // Plus assez de mana, désactiver l'effet
                        player.removeEffect(CathayMod.PERSONAL_TIME_REWIND_EFFECT);
                        player.displayClientMessage(Component.literal("§cPlus assez de mana pour le Retour dans le Passé !"), true);

                        // Nettoyer les données sauvegardées
                        net.minecraft.nbt.CompoundTag data = player.getPersistentData();
                        data.remove("TimeRewindX");
                        data.remove("TimeRewindY");
                        data.remove("TimeRewindZ");
                        data.remove("TimeRewindHealth");
                    }
                }
            }

            if (!skillData.cooldowns().isEmpty() || skillData.comboTicks() > 0 || skillData.plumBlossomTicks() > 0 || skillData.multiStrikeTicks() > 0 || skillData.multiFistStrikeTicks() > 0 || skillData.dragonBreathTicks() > 0) {
                SkillData newSkillData = skillData.tickCooldowns();
                if (newSkillData != skillData) {
                    player.setData(CathayMod.SKILLS, newSkillData);
                    // On synchronise toutes les secondes ou si un cooldown vient de finir
                    if (gameTime % 20 == 0 || newSkillData.cooldowns().size() != skillData.cooldowns().size()) {
                        PacketDistributor.sendToPlayer(player, new SyncSkillsPacket(newSkillData));
                    }
                }
            }
        }
    }
}
