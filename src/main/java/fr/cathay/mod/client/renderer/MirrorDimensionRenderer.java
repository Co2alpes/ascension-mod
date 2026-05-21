package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.cathay.mod.entity.MirrorDimensionEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Renderer pour la Dimension Miroir
 * Affiche une sphère dorée semi-transparente
 */
public class MirrorDimensionRenderer extends EntityRenderer<MirrorDimensionEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/glass.png");

    public MirrorDimensionRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorDimensionEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(MirrorDimensionEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        float radius = entity.getRadius();
        float alpha = entity.getAlpha();

        if (alpha <= 0.01f) {
            return;
        }

        poseStack.pushPose();

        // Couleur dorée/mystique
        float red = 0.96f;
        float green = 0.64f;
        float blue = 0.38f;

        // Animation de pulsation
        float time = entity.tickCount + partialTicks;
        float pulse = (Mth.sin(time * 0.05f) + 1.0f) * 0.15f + 0.7f;
        float finalAlpha = alpha * pulse * 0.5f;

        // Utiliser RenderType.lightning() qui ne nécessite que position et couleur
        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());

        // Dessiner une sphère avec des lignes
        renderSphere(poseStack, consumer, radius, red, green, blue, finalAlpha, time);

        poseStack.popPose();
    }

    private void renderSphere(PoseStack poseStack, VertexConsumer consumer, float radius, float red, float green, float blue, float alpha, float time) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();

        int latSegments = 16; // Segments de latitude
        int lonSegments = 32; // Segments de longitude

        // Animation de rotation lente
        float rotationOffset = time * 0.01f;

        // Dessiner les lignes de latitude (cercles horizontaux)
        for (int lat = 0; lat <= latSegments; lat++) {
            float theta = (float) (lat * Math.PI / latSegments);
            float y = radius * Mth.cos(theta);
            float currentRadius = radius * Mth.sin(theta);

            for (int lon = 0; lon < lonSegments; lon++) {
                float phi1 = (float) ((lon * 2 * Math.PI / lonSegments) + rotationOffset);
                float phi2 = (float) (((lon + 1) * 2 * Math.PI / lonSegments) + rotationOffset);

                float x1 = currentRadius * Mth.cos(phi1);
                float z1 = currentRadius * Mth.sin(phi1);
                float x2 = currentRadius * Mth.cos(phi2);
                float z2 = currentRadius * Mth.sin(phi2);

                // Variation de l'alpha pour effet de verre brisé
                float localAlpha = alpha * (0.8f + 0.2f * Mth.sin(lat * 1.5f + lon * 1.3f + time * 0.03f));

                consumer.addVertex(matrix, x1, y, z1).setColor(red, green, blue, localAlpha);
                consumer.addVertex(matrix, x2, y, z2).setColor(red, green, blue, localAlpha);
            }
        }

        // Dessiner les lignes de longitude (méridiens)
        for (int lon = 0; lon < lonSegments / 2; lon++) {
            float phi = (float) ((lon * 2 * Math.PI / lonSegments) + rotationOffset);

            for (int lat = 0; lat < latSegments; lat++) {
                float theta1 = (float) (lat * Math.PI / latSegments);
                float theta2 = (float) ((lat + 1) * Math.PI / latSegments);

                float x1 = radius * Mth.sin(theta1) * Mth.cos(phi);
                float y1 = radius * Mth.cos(theta1);
                float z1 = radius * Mth.sin(theta1) * Mth.sin(phi);

                float x2 = radius * Mth.sin(theta2) * Mth.cos(phi);
                float y2 = radius * Mth.cos(theta2);
                float z2 = radius * Mth.sin(theta2) * Mth.sin(phi);

                // Variation de l'alpha
                float localAlpha = alpha * (0.8f + 0.2f * Mth.sin(lat * 1.5f + lon * 1.3f + time * 0.03f));

                consumer.addVertex(matrix, x1, y1, z1).setColor(red, green, blue, localAlpha);
                consumer.addVertex(matrix, x2, y2, z2).setColor(red, green, blue, localAlpha);
            }
        }
    }
}
