package fr.cathay.mod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillTreeData;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncSkillTreePacket(SkillTreeData data) implements CustomPacketPayload {
    public static final Type<SyncSkillTreePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "sync_skill_tree"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncSkillTreePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.fromCodecWithRegistries(SkillTreeData.CODEC),
            SyncSkillTreePacket::data,
            SyncSkillTreePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            context.player().setData(CathayMod.SKILL_TREE, data);
        });
    }
}
