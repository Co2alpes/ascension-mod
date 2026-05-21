package fr.cathay.mod.client.renderer;

import fr.cathay.mod.entity.FireballEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class FireballRenderer extends EntityRenderer<FireballEntity> {
    public FireballRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(FireballEntity entity) {
        return null;
    }

    @Override
    public void render(FireballEntity entity, float entityYaw, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
        // Rendu basé sur les particules uniquement pour l'instant
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }
}
