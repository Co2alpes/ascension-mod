package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.cathay.mod.entity.StormEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class StormRenderer extends EntityRenderer<StormEntity> {

    public StormRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(StormEntity entity) {
        return ResourceLocation.withDefaultNamespace("textures/block/air.png");
    }

    @Override
    public void render(StormEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // Pas de rendu visible - tous les effets visuels sont gérés par les particules
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }
}
