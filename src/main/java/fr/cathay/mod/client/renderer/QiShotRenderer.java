package fr.cathay.mod.client.renderer;

import fr.cathay.mod.entity.QiShotEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class QiShotRenderer extends EntityRenderer<QiShotEntity> {
    public QiShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(QiShotEntity entity) {
        return null;
    }

    @Override
    public void render(QiShotEntity entity, float entityYaw, float partialTicks, com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffer, int packedLight) {
        // L'entité est uniquement composée de particules, donc on ne rend rien ici.
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }
}
