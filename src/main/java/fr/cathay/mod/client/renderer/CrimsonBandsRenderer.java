package fr.cathay.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.cathay.mod.entity.CrimsonBandsEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class CrimsonBandsRenderer extends EntityRenderer<CrimsonBandsEntity> {
    private static final ResourceLocation BEAM_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");

    public CrimsonBandsRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(CrimsonBandsEntity entity) {
        return BEAM_LOCATION;
    }

    @Override
    public void render(CrimsonBandsEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Vec3 targetPos = entity.getTargetPosition();

        if (targetPos == null) return;

        // Utiliser la position du propriétaire si disponible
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

        // Dessiner plusieurs bandes cramoisies qui enveloppent la cible (style Warden)
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.lightning());

        // Animation de rotation pour les bandes
        float time = entity.tickCount + partialTicks;
        int numBands = 3; // 3 bandes qui tournent

        for (int band = 0; band < numBands; band++) {
            float angleOffset = (float) (band * Math.PI * 2 / numBands + time * 0.1);

            // Créer une bande hélicoïdale du propriétaire vers la cible
            int segments = (int) Math.max(8, distance * 4);
            Vec3 currentPos = relativeOwnerPos;

            for (int i = 0; i < segments; i++) {
                float progress = (float) (i + 1) / segments;
                Vec3 nextTargetPos = relativeOwnerPos.add(direction.scale(progress));

                // Ajouter un mouvement hélicoïdal autour de l'axe
                double spiralAngle = angleOffset + progress * Math.PI * 4; // 2 tours complets
                double spiralRadius = 0.3 * Math.sin(progress * Math.PI); // Rayon qui varie

                // Calculer le vecteur perpendiculaire à la direction
                Vec3 perp1 = new Vec3(-direction.z, 0, direction.x).normalize();
                Vec3 perp2 = direction.cross(perp1).normalize();

                Vec3 spiralOffset = perp1.scale(Math.cos(spiralAngle) * spiralRadius)
                    .add(perp2.scale(Math.sin(spiralAngle) * spiralRadius));

                Vec3 nextPos = nextTargetPos.add(spiralOffset);

                // Dessiner un segment de bande cramoisie
                drawBeamSegment(poseStack, vertexConsumer, currentPos, nextPos);

                currentPos = nextPos;
            }
        }

        poseStack.popPose();
    }

    private void drawBeamSegment(PoseStack poseStack, VertexConsumer consumer, Vec3 from, Vec3 to) {
        Matrix4f matrix = poseStack.last().pose();

        float width = 0.08f; // Plus épais que l'éclair

        // Couleur cramoisie (rouge foncé)
        float r = 0.86f; // 220/255
        float g = 0.08f; // 20/255
        float b = 0.24f; // 60/255
        float a = 0.9f;

        // Dessiner 4 quads pour créer un rayon épais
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
