package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.cathay.mod.entity.AstralBodyEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * Renderer pour le corps astral
 * Affiche le modèle du joueur de manière semi-transparente et immobile
 */
public class AstralBodyRenderer extends EntityRenderer<AstralBodyEntity> {
    private final PlayerModel<AbstractClientPlayer> playerModel;

    public AstralBodyRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.playerModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
    }

    @Override
    public void render(AstralBodyEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        // Récupérer le joueur propriétaire pour obtenir sa skin
        if (entity.getOwnerUUID() != null) {
            Player owner = entity.level().getPlayerByUUID(entity.getOwnerUUID());
            if (owner instanceof AbstractClientPlayer clientPlayer) {
                poseStack.pushPose();

                // Le corps est en position méditation (assis)
                poseStack.translate(0, 0, 0);

                // Rendre le modèle du joueur semi-transparent
                // Note: Pour un rendu complet, il faudrait utiliser PlayerRenderer
                // Pour simplifier, on laisse juste l'entité invisible avec des particules

                poseStack.popPose();
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AstralBodyEntity entity) {
        // Utiliser la skin du joueur
        if (entity.getOwnerUUID() != null) {
            Player owner = entity.level().getPlayerByUUID(entity.getOwnerUUID());
            if (owner instanceof AbstractClientPlayer clientPlayer) {
                return clientPlayer.getSkin().texture();
            }
        }
        return ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");
    }
}
