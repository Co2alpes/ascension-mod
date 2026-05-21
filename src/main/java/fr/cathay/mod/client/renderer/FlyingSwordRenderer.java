package fr.cathay.mod.client.renderer;

import fr.cathay.mod.entity.FlyingSwordEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;

public class FlyingSwordRenderer extends EntityRenderer<FlyingSwordEntity> {
    private final ItemStack swordStack = new ItemStack(Items.DIAMOND_SWORD);

    public FlyingSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FlyingSwordEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (!entity.shouldBeVisible()) {
            super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
            return;
        }

        poseStack.pushPose();
        
        // Utiliser la rotation de l'entité
        // L'épée dans Minecraft (DIAMOND_SWORD) pointe vers le haut à gauche (45°) par défaut dans FIXED.
        // Pour qu'elle pointe vers l'avant (Z+), on doit la tourner de 45° sur Z puis -90° sur X.
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getViewYRot(partialTicks)));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getViewXRot(partialTicks)));
        
        // Ajuster l'échelle et l'orientation pour que la pointe de l'épée soit dirigée vers la cible
        poseStack.scale(0.8f, 0.8f, 0.8f);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));

        Minecraft.getInstance().getItemRenderer().renderStatic(
                swordStack,
                ItemDisplayContext.FIXED,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );
        
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(FlyingSwordEntity entity) {
        return ResourceLocation.withDefaultNamespace("textures/item/diamond_sword.png");
    }
}
