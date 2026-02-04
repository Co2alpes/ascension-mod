package fr.cathay.mod;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.phys.AABB;
import java.util.List;

@EventBusSubscriber(modid = CathayMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class ManaEventHandler {

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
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

            if (!skillData.cooldowns().isEmpty() || skillData.comboTicks() > 0 || skillData.plumBlossomTicks() > 0) {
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
