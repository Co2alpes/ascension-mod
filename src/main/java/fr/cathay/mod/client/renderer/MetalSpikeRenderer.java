package fr.cathay.mod.client.renderer;

import fr.cathay.mod.entity.MetalSpikeEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class MetalSpikeRenderer extends EntityRenderer<MetalSpikeEntity> {
    public MetalSpikeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(MetalSpikeEntity entity) {
        return null;
    }

    @Override
    public void render(MetalSpikeEntity entity, float entityYaw, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
        // Principalement des particules pour l'instant
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }
}
