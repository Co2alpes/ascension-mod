package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.cathay.mod.entity.LightningChainEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class LightningChainRenderer extends EntityRenderer<LightningChainEntity> {
    private static final ResourceLocation BEAM_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");

    public LightningChainRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(LightningChainEntity entity) {
        return BEAM_LOCATION;
    }

    @Override
    public void render(LightningChainEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 targetPos = entity.getTargetPosition();

        if (targetPos == null) return;

        Vec3 entityPos = entity.position();
        Vec3 relativeTargetPos = targetPos.subtract(entityPos);

        Vec3 direction = relativeTargetPos;
        double distance = direction.length();

        if (distance < 0.1) return;

        poseStack.pushPose();

        // Dessiner un éclair en zigzag vers la cible
        int segments = (int) Math.max(3, distance * 4);
        Vec3 currentPos = Vec3.ZERO;

        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.lightning());

        for (int i = 0; i < segments; i++) {
            float progress = (float) (i + 1) / segments;
            Vec3 nextTargetPos = direction.scale(progress);

            // Ajouter un décalage aléatoire pour créer l'effet zigzag (plus petit que le lightning bolt normal)
            double offsetX = (entity.getRandom().nextDouble() - 0.5) * 0.3;
            double offsetY = (entity.getRandom().nextDouble() - 0.5) * 0.3;
            double offsetZ = (entity.getRandom().nextDouble() - 0.5) * 0.3;

            Vec3 nextPos = nextTargetPos.add(offsetX, offsetY, offsetZ);

            // Dessiner un segment de rayon
            drawBeamSegment(poseStack, vertexConsumer, currentPos, nextPos, entity.getChainCount());

            currentPos = nextPos;
        }

        poseStack.popPose();
    }

    private void drawBeamSegment(PoseStack poseStack, VertexConsumer consumer, Vec3 from, Vec3 to, int chainCount) {
        Matrix4f matrix = poseStack.last().pose();

        // L'éclair devient plus fin à chaque saut de chaîne
        float width = 0.08f * Math.max(0.4f, 1.0f - (chainCount * 0.15f));

        // Couleur jaune électrique, s'atténue légèrement avec les sauts
        float brightness = Math.max(0.6f, 1.0f - (chainCount * 0.1f));
        float r = brightness;
        float g = brightness;
        float b = brightness * 0.8f;
        float a = 1.0f;

        // Dessiner 4 quads pour créer un effet de rayon visible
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
