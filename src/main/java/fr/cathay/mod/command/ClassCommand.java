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

public class ClassCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal("class")
            .requires(source -> source.hasPermission(2));

        LiteralArgumentBuilder<CommandSourceStack> setCommand = Commands.literal("set");

        for (ManaData.PlayerClass playerClass : ManaData.PlayerClass.values()) {
            setCommand.then(Commands.literal(playerClass.getSerializedName())
                .then(Commands.argument("targets", EntityArgument.players())
                    .executes(context -> setClass(context.getSource(), EntityArgument.getPlayers(context, "targets"), playerClass))
                )
            );
        }

        dispatcher.register(command.then(setCommand));
    }

    private static int setClass(CommandSourceStack source, Collection<ServerPlayer> targets, ManaData.PlayerClass playerClass) {
        for (ServerPlayer player : targets) {
            ManaData data = player.getData(CathayMod.MANA);
            ManaData newData = data.withClass(playerClass);
            player.setData(CathayMod.MANA, newData);
            PacketDistributor.sendToPlayer(player, new SyncManaPacket(newData));
        }

        if (targets.size() == 1) {
            source.sendSuccess(() -> Component.literal("Classe de " + targets.iterator().next().getScoreboardName() + " définie sur : " + playerClass.getDisplayName()), true);
        } else {
            source.sendSuccess(() -> Component.literal("Classe de " + targets.size() + " joueurs définie sur : " + playerClass.getDisplayName()), true);
        }
        return targets.size();
    }
}
