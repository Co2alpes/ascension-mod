package fr.cathay.mod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncSkillsPacket(SkillData data) implements CustomPacketPayload {
    public static final Type<SyncSkillsPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "sync_skills"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncSkillsPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodecWithRegistries(SkillData.CODEC),
            SyncSkillsPacket::data,
            SyncSkillsPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            context.player().setData(CathayMod.SKILLS, data);
        });
    }
}
