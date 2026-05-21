package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.cathay.mod.entity.BoltsOfBalthakkEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class BoltsOfBalthakkRenderer extends EntityRenderer<BoltsOfBalthakkEntity> {
    private static final ResourceLocation GUARDIAN_BEAM_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/guardian_beam.png");
    private static final RenderType BEAM_RENDER_TYPE = RenderType.entitySmoothCutout(GUARDIAN_BEAM_LOCATION);

    public BoltsOfBalthakkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(BoltsOfBalthakkEntity entity) {
        return GUARDIAN_BEAM_LOCATION;
    }

    @Override
    public void render(BoltsOfBalthakkEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);

        // Rendu du rayon de Guardian violet/rouge dans la direction du mouvement
        Vec3 velocity = entity.getDeltaMovement();
        if (velocity.lengthSqr() > 0.001) {
            float beamLength = 2.0f; // Longueur du rayon
            float beamRadius = 0.15f; // Rayon du faisceau

            poseStack.pushPose();

            // Obtenir l'angle de rotation pour orienter le rayon dans la direction du mouvement
            float yaw = (float) Math.toDegrees(Math.atan2(velocity.x, velocity.z));
            float pitch = (float) Math.toDegrees(Math.atan2(velocity.y, Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z)));

            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
            poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));

            // Couleurs violet/rouge alternées
            float time = entity.tickCount + partialTicks;
            float colorPhase = (Mth.sin(time * 0.2f) + 1.0f) * 0.5f; // Oscille entre 0 et 1
            float red = 0.6f + colorPhase * 0.4f;   // 0.6 à 1.0
            float green = 0.1f;
            float blue = 0.8f - colorPhase * 0.2f;  // 0.8 à 0.6

            VertexConsumer vertexConsumer = buffer.getBuffer(BEAM_RENDER_TYPE);
            renderBeam(poseStack, vertexConsumer, beamLength, beamRadius, red, green, blue, time);

            poseStack.popPose();
        }
    }

    private void renderBeam(PoseStack poseStack, VertexConsumer consumer, float length, float radius, float red, float green, float blue, float time) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();

        // Animation de texture
        float vOffset = -time * 0.5f;

        // Créer un cylindre avec 8 segments pour le rayon
        int segments = 8;
        for (int i = 0; i < segments; i++) {
            float angle1 = (float) (i * Math.PI * 2 / segments);
            float angle2 = (float) ((i + 1) * Math.PI * 2 / segments);

            float x1 = Mth.cos(angle1) * radius;
            float z1 = Mth.sin(angle1) * radius;
            float x2 = Mth.cos(angle2) * radius;
            float z2 = Mth.sin(angle2) * radius;

            float u1 = (float) i / segments;
            float u2 = (float) (i + 1) / segments;

            // Calculer les normales pour l'éclairage
            float nx1 = Mth.cos(angle1);
            float nz1 = Mth.sin(angle1);
            float nx2 = Mth.cos(angle2);
            float nz2 = Mth.sin(angle2);

            // Face du cylindre (de 0 à length dans la direction Z) - quad avec 4 vertices
            consumer.addVertex(matrix, x1, z1, 0)
                    .setColor(red, green, blue, 0.8f)
                    .setUv(u1, vOffset)
                    .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .setLight(240)
                    .setNormal(pose, nx1, nz1, 0);

            consumer.addVertex(matrix, x2, z2, 0)
                    .setColor(red, green, blue, 0.8f)
                    .setUv(u2, vOffset)
                    .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .setLight(240)
                    .setNormal(pose, nx2, nz2, 0);

            consumer.addVertex(matrix, x2, z2, length)
                    .setColor(red, green, blue, 0.8f)
                    .setUv(u2, vOffset + length)
                    .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .setLight(240)
                    .setNormal(pose, nx2, nz2, 0);

            consumer.addVertex(matrix, x1, z1, length)
                    .setColor(red, green, blue, 0.8f)
                    .setUv(u1, vOffset + length)
                    .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .setLight(240)
                    .setNormal(pose, nx1, nz1, 0);
        }
    }
}
