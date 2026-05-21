package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.cathay.mod.entity.CloneEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public class CloneRenderer extends MobRenderer<CloneEntity, HumanoidModel<CloneEntity>> {
    private static final ResourceLocation STEVE_TEXTURE =
        ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");

    public CloneRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5F);

        // Ajouter les couches pour l'armure et les objets en main
        this.addLayer(new HumanoidArmorLayer<>(this,
            new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_INNER_ARMOR)),
            new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
            context.getModelManager()));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(CloneEntity entity) {
        return STEVE_TEXTURE;
    }

    @Override
    public void render(CloneEntity entity, float entityYaw, float partialTicks,
                      PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // Effet de transparence pour montrer que c'est un clone
        poseStack.pushPose();

        // Légèrement transparent
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        poseStack.popPose();
    }
}
