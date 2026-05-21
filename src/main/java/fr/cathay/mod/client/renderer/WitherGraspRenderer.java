package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.cathay.mod.entity.WitherGraspEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class WitherGraspRenderer extends EntityRenderer<WitherGraspEntity> {
    public WitherGraspRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(WitherGraspEntity entity) {
        return ResourceLocation.withDefaultNamespace("textures/entity/wither/wither.png");
    }

    @Override
    public void render(WitherGraspEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        // Les mains sont gérées par les particules dans l'entité
    }
}
