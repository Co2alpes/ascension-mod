package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.cathay.mod.entity.AstralBodyEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Renderer pour le corps astral
 * Affiche le modèle du joueur en position allongée (dormant)
 */
public class AstralBodyRenderer extends MobRenderer<AstralBodyEntity, PlayerModel<AstralBodyEntity>> {

    public AstralBodyRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public void render(AstralBodyEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // Le corps est en position allongée
        poseStack.pushPose();

        // Légèrement semi-transparent pour montrer que c'est un corps astral
        // (mais visible car c'est le corps physique réel)

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(AstralBodyEntity entity) {
        // Utiliser la skin du joueur propriétaire
        if (entity.getOwnerUUID() != null) {
            Player owner = entity.level().getPlayerByUUID(entity.getOwnerUUID());
            if (owner instanceof AbstractClientPlayer clientPlayer) {
                return clientPlayer.getSkin().texture();
            }
        }
        // Skin par défaut (Steve)
        return ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");
    }
}
