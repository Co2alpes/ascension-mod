package fr.cathay.mod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import java.util.Optional;

public record BindSkillPacket(int slot, Optional<ResourceLocation> effectId) implements CustomPacketPayload {
    public static final Type<BindSkillPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "bind_skill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BindSkillPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            BindSkillPacket::slot,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional),
            BindSkillPacket::effectId,
            BindSkillPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                SkillData oldData = serverPlayer.getData(CathayMod.SKILLS);
                SkillData newData = oldData.bind(slot, effectId.orElse(null));
                serverPlayer.setData(CathayMod.SKILLS, newData);

                // Synchroniser avec le client
                PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newData));
            }
        });
    }
}
