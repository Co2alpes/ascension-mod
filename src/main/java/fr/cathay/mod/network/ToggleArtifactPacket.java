package fr.cathay.mod.network;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.item.CloakOfLevitationItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Packet pour activer/désactiver un artefact
 */
public record ToggleArtifactPacket(boolean active) implements CustomPacketPayload {
    public static final Type<ToggleArtifactPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, "toggle_artifact"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleArtifactPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            ToggleArtifactPacket::active,
            ToggleArtifactPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();

            // Vérifier le slot de plastron (chest)
            ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);

            if (!chestStack.isEmpty() && chestStack.getItem() instanceof CloakOfLevitationItem cloak) {
                cloak.toggle(player, chestStack, active);
            }
        });
    }
}
