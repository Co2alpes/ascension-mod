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
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import java.util.Map;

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
                List<SkillNode> allNodes = getAllNodes(manaData);
                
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

                // Appliquer les bonus de stats
                applyStats(player, targetNode);
            }
        });
    }

    private List<SkillNode> getAllNodes(ManaData manaData) {
        List<SkillNode> allNodes = new ArrayList<>();
        allNodes.addAll(SkillTreeRegistry.getRaceTree(manaData.race()));
        allNodes.addAll(SkillTreeRegistry.getClassTree(manaData.playerClass()));
        return allNodes;
    }

    public static void applyAllUnlockedStats(ServerPlayer player) {
        ManaData manaData = player.getData(CathayMod.MANA);
        SkillTreeData treeData = player.getData(CathayMod.SKILL_TREE);
        
        List<SkillNode> allPossibleNodes = new ArrayList<>();
        allPossibleNodes.addAll(SkillTreeRegistry.getRaceTree(manaData.race()));
        allPossibleNodes.addAll(SkillTreeRegistry.getClassTree(manaData.playerClass()));

        for (SkillNode node : allPossibleNodes) {
            if (treeData.isUnlocked(node.id())) {
                applyStatsToPlayer(player, node);
            }
        }
    }

    private void applyStats(ServerPlayer player, SkillNode node) {
        applyStatsToPlayer(player, node);
    }

    private static void applyStatsToPlayer(ServerPlayer player, SkillNode node) {
        if (node.stats() == null || node.stats().isEmpty()) return;

        for (Map.Entry<String, Double> entry : node.stats().entrySet()) {
            String attributeId = entry.getKey();
            double value = entry.getValue();

            try {
                ResourceLocation rl = ResourceLocation.parse(attributeId);
                Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(rl).orElse(null);
                if (attribute != null) {
                    AttributeInstance instance = player.getAttribute(attribute);
                    if (instance != null) {
                        ResourceLocation modifierId = ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "skill." + node.id() + "." + rl.getPath());
                        
                        // Supprimer l'ancien s'il existe (pour mise à jour)
                        instance.removeModifier(modifierId);
                        
                        AttributeModifier modifier = new AttributeModifier(
                                modifierId,
                                value,
                                AttributeModifier.Operation.ADD_VALUE
                        );
                        
                        instance.addPermanentModifier(modifier);
                        CathayMod.LOGGER.info("Appliqué bonus {} : {} à {}", attributeId, value, player.getName().getString());
                    }
                }
            } catch (Exception e) {
                CathayMod.LOGGER.error("Erreur lors de l'application de la stat {} pour le nœud {}", attributeId, node.id(), e);
            }
        }
    }
}
