package fr.cathay.mod.network;

import fr.cathay.mod.CathayMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncCtrlStatePacket(boolean isCtrlPressed) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncCtrlStatePacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "sync_ctrl_state"));

    public static final StreamCodec<FriendlyByteBuf, SyncCtrlStatePacket> STREAM_CODEC = StreamCodec.composite(
        net.minecraft.network.codec.ByteBufCodecs.BOOL,
        SyncCtrlStatePacket::isCtrlPressed,
        SyncCtrlStatePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncCtrlStatePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isServerbound() && context.player() instanceof ServerPlayer player) {
                // Stocker l'état de Ctrl dans les données persistantes du joueur
                player.getPersistentData().putBoolean("IsCtrlPressed", packet.isCtrlPressed());
            }
        });
    }
}
