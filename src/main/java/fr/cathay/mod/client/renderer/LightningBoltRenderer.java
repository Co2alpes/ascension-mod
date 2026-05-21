package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.cathay.mod.entity.LightningBoltEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class LightningBoltRenderer extends EntityRenderer<LightningBoltEntity> {
    private static final ResourceLocation BEAM_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");

    public LightningBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(LightningBoltEntity entity) {
        return BEAM_LOCATION;
    }

    @Override
    public void render(LightningBoltEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 targetPos = entity.getTargetPosition();

        if (targetPos == null) return;

        // Utiliser la position du propriétaire si disponible, sinon utiliser la position de l'entité
        Vec3 ownerPos = entity.getOwnerPosition();
        if (ownerPos == null) {
            ownerPos = entity.position();
        }

        // Convertir en coordonnées relatives à l'entité
        Vec3 entityPos = entity.position();
        Vec3 relativeOwnerPos = ownerPos.subtract(entityPos);
        Vec3 relativeTargetPos = targetPos.subtract(entityPos);

        Vec3 direction = relativeTargetPos.subtract(relativeOwnerPos);
        double distance = direction.length();

        if (distance < 0.1) return;

        poseStack.pushPose();

        // Dessiner un éclair en zigzag du propriétaire vers la cible
        int segments = (int) Math.max(5, distance * 3);
        Vec3 currentPos = relativeOwnerPos;

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.lightning());

        for (int i = 0; i < segments; i++) {
            float progress = (float) (i + 1) / segments;
            Vec3 nextTargetPos = relativeOwnerPos.add(direction.scale(progress));

            // Ajouter un décalage aléatoire pour créer l'effet zigzag
            double offsetX = (entity.getRandom().nextDouble() - 0.5) * 0.5;
            double offsetY = (entity.getRandom().nextDouble() - 0.5) * 0.5;
            double offsetZ = (entity.getRandom().nextDouble() - 0.5) * 0.5;

            Vec3 nextPos = nextTargetPos.add(offsetX, offsetY, offsetZ);

            // Dessiner un segment de rayon
            drawBeamSegment(poseStack, vertexConsumer, currentPos, nextPos);

            currentPos = nextPos;
        }

        poseStack.popPose();
    }

    private void drawBeamSegment(PoseStack poseStack, VertexConsumer consumer, Vec3 from, Vec3 to) {
        Matrix4f matrix = poseStack.last().pose();

        float width = 0.05f;

        // Couleur jaune-blanc électrique très lumineux
        float r = 1.0f;
        float g = 1.0f;
        float b = 0.8f;
        float a = 1.0f;

        // Dessiner 4 quads épais perpendiculaires pour créer un effet de rayon visible
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2.0;
            float offsetX = (float) (Math.cos(angle) * width);
            float offsetY = (float) (Math.sin(angle) * width);

            consumer.addVertex(matrix, (float)from.x + offsetX, (float)from.y + offsetY, (float)from.z)
                    .setColor(r, g, b, a);
            consumer.addVertex(matrix, (float)to.x + offsetX, (float)to.y + offsetY, (float)to.z)
                    .setColor(r, g, b, a);
            consumer.addVertex(matrix, (float)to.x - offsetX, (float)to.y - offsetY, (float)to.z)
                    .setColor(r, g, b, a);
            consumer.addVertex(matrix, (float)from.x - offsetX, (float)from.y - offsetY, (float)from.z)
                    .setColor(r, g, b, a);
        }
    }
}
