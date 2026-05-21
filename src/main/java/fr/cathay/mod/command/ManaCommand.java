package fr.cathay.mod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import fr.cathay.mod.network.SyncManaPacket;
import fr.cathay.mod.network.SyncSkillsPacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collection;

public class ManaCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mana")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("add")
                .then(Commands.argument("targets", EntityArgument.players())
                    .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                        .executes(context -> addMana(context.getSource(), EntityArgument.getPlayers(context, "targets"), FloatArgumentType.getFloat(context, "amount"), false))
                    )
                )
            )
            .then(Commands.literal("addMax")
                .then(Commands.argument("targets", EntityArgument.players())
                    .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                        .executes(context -> addMana(context.getSource(), EntityArgument.getPlayers(context, "targets"), FloatArgumentType.getFloat(context, "amount"), true))
                    )
                )
            )
            .then(Commands.literal("set")
                .then(Commands.argument("targets", EntityArgument.players())
                    .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                        .executes(context -> setMana(context.getSource(), EntityArgument.getPlayers(context, "targets"), FloatArgumentType.getFloat(context, "amount"), false))
                    )
                )
            )
            .then(Commands.literal("setMax")
                .then(Commands.argument("targets", EntityArgument.players())
                    .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                        .executes(context -> setMana(context.getSource(), EntityArgument.getPlayers(context, "targets"), FloatArgumentType.getFloat(context, "amount"), true))
                    )
                )
            )
            .then(Commands.literal("resetCooldowns")
                .then(Commands.argument("targets", EntityArgument.players())
                    .executes(context -> resetCooldowns(context.getSource(), EntityArgument.getPlayers(context, "targets")))
                )
            )
        );
    }

    private static int addMana(CommandSourceStack source, Collection<ServerPlayer> targets, float amount, boolean isMax) {
        for (ServerPlayer player : targets) {
            ManaData data = player.getData(CathayMod.MANA);
            ManaData newData;
            if (isMax) {
                newData = data.withMaxMana(data.maxMana() + amount).withMana(data.mana() + amount);
            } else {
                newData = data.add(amount);
            }
            player.setData(CathayMod.MANA, newData);
            PacketDistributor.sendToPlayer(player, new SyncManaPacket(newData));
        }

        if (targets.size() == 1) {
            source.sendSuccess(() -> Component.literal("Ajouté " + amount + (isMax ? " de mana max à " : " de mana à ") + targets.iterator().next().getScoreboardName()), true);
        } else {
            source.sendSuccess(() -> Component.literal("Ajouté " + amount + (isMax ? " de mana max à " : " de mana à ") + targets.size() + " joueurs"), true);
        }
        return targets.size();
    }

    private static int setMana(CommandSourceStack source, Collection<ServerPlayer> targets, float amount, boolean isMax) {
        for (ServerPlayer player : targets) {
            ManaData data = player.getData(CathayMod.MANA);
            ManaData newData;
            if (isMax) {
                newData = data.withMaxMana(amount);
            } else {
                newData = data.withMana(amount);
            }
            player.setData(CathayMod.MANA, newData);
            PacketDistributor.sendToPlayer(player, new SyncManaPacket(newData));
        }

        if (targets.size() == 1) {
            source.sendSuccess(() -> Component.literal("Défini le mana " + (isMax ? "max à " : "à ") + amount + " pour " + targets.iterator().next().getScoreboardName()), true);
        } else {
            source.sendSuccess(() -> Component.literal("Défini le mana " + (isMax ? "max à " : "à ") + amount + " pour " + targets.size() + " joueurs"), true);
        }
        return targets.size();
    }

    private static int resetCooldowns(CommandSourceStack source, Collection<ServerPlayer> targets) {
        for (ServerPlayer player : targets) {
            SkillData data = player.getData(CathayMod.SKILLS);
            SkillData newData = new SkillData(
                data.learnedSkills(),
                data.bindings(),
                new java.util.HashMap<>(), // Cooldowns vides
                data.ticks(),
                data.isMeditating(),
                data.isCombatFocusActive(),
                data.isFlyingSwordActive(),
                data.channelingSkill(),
                data.isLightningStrikeActive(),
                data.lightningStrikeTargetUUID(),
                data.lightningStrikeTicks(),
                data.mirrorDimensionEntityUUID()
            );
            player.setData(CathayMod.SKILLS, newData);
            PacketDistributor.sendToPlayer(player, new SyncSkillsPacket(newData));
        }

        if (targets.size() == 1) {
            source.sendSuccess(() -> Component.literal("Cooldowns réinitialisés pour " + targets.iterator().next().getScoreboardName()), true);
        } else {
            source.sendSuccess(() -> Component.literal("Cooldowns réinitialisés pour " + targets.size() + " joueurs"), true);
        }
        return targets.size();
    }
}
