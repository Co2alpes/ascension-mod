package fr.cathay.mod.client;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.item.CloakOfLevitationItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * Gère les animations du joueur pendant le vol avec la Cape de Lévitation
 * Fige les bras et jambes en position neutre pendant le vol
 */
@EventBusSubscriber(modid = CathayMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class CloakFlightAnimationHandler {

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof AbstractClientPlayer player) {
            ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);

            // Vérifier si le joueur porte la cape et vole
            if (!chestStack.isEmpty() && chestStack.getItem() instanceof CloakOfLevitationItem cloak) {
                if (cloak.isActive(chestStack) && player.getAbilities().flying) {
                    // Figer les animations des membres
                    if (event.getRenderer().getModel() instanceof PlayerModel<?> model) {
                        // Bras en position neutre (le long du corps)
                        model.leftArm.xRot = 0.0F;
                        model.leftArm.yRot = 0.0F;
                        model.leftArm.zRot = 0.0F;

                        model.rightArm.xRot = 0.0F;
                        model.rightArm.yRot = 0.0F;
                        model.rightArm.zRot = 0.0F;

                        // Jambes droites (position debout)
                        model.leftLeg.xRot = 0.0F;
                        model.leftLeg.yRot = 0.0F;
                        model.leftLeg.zRot = 0.0F;

                        model.rightLeg.xRot = 0.0F;
                        model.rightLeg.yRot = 0.0F;
                        model.rightLeg.zRot = 0.0F;
                    }
                }
            }
        }
    }
}
