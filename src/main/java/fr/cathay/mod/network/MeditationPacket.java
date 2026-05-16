package fr.cathay.mod.network;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.chat.Component;

public record MeditationPacket() implements CustomPacketPayload {
    public static final Type<MeditationPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "meditation"));

    public static final StreamCodec<FriendlyByteBuf, MeditationPacket> STREAM_CODEC = StreamCodec.unit(new MeditationPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            SkillData skillData = player.getData(CathayMod.SKILLS);
            boolean nowMeditating = !skillData.isMeditating();
            SkillData newSkillData = skillData.setMeditating(nowMeditating);
            player.setData(CathayMod.SKILLS, newSkillData);

            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(newSkillData));
                if (nowMeditating) {
                    player.displayClientMessage(Component.literal("Vous commencez à méditer..."), true);
                } else {
                    player.displayClientMessage(Component.literal("Vous arrêtez de méditer."), true);
                }
            }
        });
    }
}
