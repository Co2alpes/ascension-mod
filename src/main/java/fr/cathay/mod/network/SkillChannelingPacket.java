package fr.cathay.mod.network;

import fr.cathay.mod.CathayMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

public record SkillChannelingPacket(Optional<ResourceLocation> skillId) implements CustomPacketPayload {
    public static final Type<SkillChannelingPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "skill_channeling"));

    public static final StreamCodec<FriendlyByteBuf, SkillChannelingPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC),
            SkillChannelingPacket::skillId,
            SkillChannelingPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            SkillData skillData = player.getData(CathayMod.SKILLS);

            SkillData newSkillData;
            if (skillId.isPresent()) {
                // Démarrer la canalisation
                newSkillData = skillData.setChanneling(skillId.get());
            } else {
                // Arrêter la canalisation
                // Appliquer le cooldown si c'était Lightning Strike
                if (skillData.channelingSkill().isPresent() &&
                    skillData.channelingSkill().get().equals(CathayMod.LIGHTNING_STRIKE_EFFECT.getId())) {
                    newSkillData = skillData.setChanneling(null).setCooldown(CathayMod.LIGHTNING_STRIKE_EFFECT.getId(), 200); // 10 secondes
                } else {
                    newSkillData = skillData.setChanneling(null);
                }
            }

            player.setData(CathayMod.SKILLS, newSkillData);

            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
            }
        });
    }
}
