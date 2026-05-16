package fr.cathay.mod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.network.SyncManaPacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collection;

public class RaceCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> builder = Commands.literal("race")
            .requires(source -> source.hasPermission(2));

        builder.then(Commands.literal("set")
            .then(Commands.argument("targets", EntityArgument.players())
                .then(Commands.literal("humain")
                    .executes(context -> setRace(context.getSource(), EntityArgument.getPlayers(context, "targets"), ManaData.Race.HUMAN))
                )
                .then(Commands.literal("dragon")
                    .executes(context -> setRace(context.getSource(), EntityArgument.getPlayers(context, "targets"), ManaData.Race.DRAGON))
                )
            )
        );

        dispatcher.register(builder);
    }

    private static int setRace(CommandSourceStack source, Collection<ServerPlayer> targets, ManaData.Race race) {
        for (ServerPlayer player : targets) {
            ManaData data = player.getData(CathayMod.MANA);
            ManaData newData = data.withRace(race);
            player.setData(CathayMod.MANA, newData);
            PacketDistributor.sendToPlayer(player, new SyncManaPacket(newData));
        }

        if (targets.size() == 1) {
            source.sendSuccess(() -> Component.literal("Race définie sur " + race.getDisplayName() + " pour " + targets.iterator().next().getScoreboardName()), true);
        } else {
            source.sendSuccess(() -> Component.literal("Race définie sur " + race.getDisplayName() + " pour " + targets.size() + " joueurs"), true);
        }
        return targets.size();
    }
}
