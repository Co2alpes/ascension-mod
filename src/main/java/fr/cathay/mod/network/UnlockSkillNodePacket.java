package fr.cathay.mod.network;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillTreeData;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.client.SkillNode;
import fr.cathay.mod.registry.SkillTreeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.codec.ByteBufCodecs;
import java.util.List;
import java.util.ArrayList;

public record UnlockSkillNodePacket(String nodeId) implements CustomPacketPayload {
    public static final Type<UnlockSkillNodePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "unlock_skill_node"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UnlockSkillNodePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            UnlockSkillNodePacket::nodeId,
            UnlockSkillNodePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            SkillTreeData treeData = player.getData(CathayMod.SKILL_TREE);
            
            if (!treeData.isUnlocked(nodeId)) {
                // Trouver le nœud pour obtenir le coût
                ManaData manaData = player.getData(CathayMod.MANA);
                List<SkillNode> allNodes = new ArrayList<>();
                allNodes.addAll(SkillTreeRegistry.getRaceTree(manaData.race()));
                allNodes.addAll(SkillTreeRegistry.getClassTree(manaData.playerClass()));
                
                SkillNode targetNode = allNodes.stream().filter(n -> n.id().equals(nodeId)).findFirst().orElse(null);
                
                if (targetNode == null) return;
                
                float manaReq = targetNode.manaRequirement();
                int expCost = targetNode.expCost();

                if (manaData.mana() < manaReq) {
                    player.displayClientMessage(Component.literal("Pas assez de mana pour débloquer cette compétence !"), true);
                    return;
                }

                if (player.experienceLevel < expCost) {
                    player.displayClientMessage(Component.literal("Pas assez d'expérience pour débloquer cette compétence ! (Requis: " + expCost + " niveaux)"), true);
                    return;
                }

                // Consommer l'expérience (niveaux)
                player.giveExperienceLevels(-expCost);
                
                SkillTreeData newTreeData = treeData.unlock(nodeId);
                player.setData(CathayMod.SKILL_TREE, newTreeData);
                
                PacketDistributor.sendToPlayer(player, new SyncSkillTreePacket(newTreeData));
                
                player.displayClientMessage(Component.literal("Compétence débloquée : ").append(targetNode.name()), false);
            }
        });
    }
}
