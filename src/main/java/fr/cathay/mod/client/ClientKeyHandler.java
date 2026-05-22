package fr.cathay.mod.client;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.network.SyncCtrlStatePacket;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = CathayMod.MODID, value = Dist.CLIENT)
public class ClientKeyHandler {

    private static boolean wasCtrlPressed = false;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Détecter l'état de Ctrl (Left Ctrl ou Right Ctrl)
        long window = mc.getWindow().getWindow();
        boolean isCtrlPressed = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS ||
                                GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;

        // Envoyer au serveur seulement si l'état a changé
        if (isCtrlPressed != wasCtrlPressed) {
            wasCtrlPressed = isCtrlPressed;
            PacketDistributor.sendToServer(new SyncCtrlStatePacket(isCtrlPressed));
        }
    }
}
