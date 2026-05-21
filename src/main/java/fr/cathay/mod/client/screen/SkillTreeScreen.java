package fr.cathay.mod.client.screen;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.SkillTreeData;
import fr.cathay.mod.client.SkillNode;
import fr.cathay.mod.network.UnlockSkillNodePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class SkillTreeScreen extends Screen {
    private final Player player;
    private final List<SkillNode> nodes;
    private final Component treeTitle;
    private double scrollX = 0;
    private double scrollY = 0;

    public SkillTreeScreen(Player player, List<SkillNode> nodes, Component title) {
        super(title);
        this.player = player;
        this.nodes = nodes;
        this.treeTitle = title;
    }

    @Override
    protected void init() {
        super.init();
        
        fr.cathay.mod.attachment.SkillTreeData treeData = player.getData(CathayMod.SKILL_TREE);
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        for (SkillNode node : nodes) {
            boolean unlocked = treeData.isUnlocked(node.id());
            boolean canUnlock = canUnlock(node, treeData);
            
            Component buttonText = unlocked ? node.name() : Component.literal("? ").append(node.name()).append(" ?");
            
            Component tooltipContent = Component.empty()
                .append(node.description())
                .append("\n\n")
                .append(Component.literal("Prérequis : ").withStyle(net.minecraft.ChatFormatting.YELLOW))
                .append(Component.literal(node.manaRequirement() + " Mana").withStyle(net.minecraft.ChatFormatting.AQUA))
                .append("\n")
                .append(Component.literal("Coût : ").withStyle(net.minecraft.ChatFormatting.YELLOW))
                .append(Component.literal(node.expCost() + " Niveaux d'EXP").withStyle(net.minecraft.ChatFormatting.GREEN));

            this.addRenderableWidget(Button.builder(buttonText, button -> {
                if (!unlocked && canUnlock) {
                    PacketDistributor.sendToServer(new UnlockSkillNodePacket(node.id()));
                    this.onClose();
                }
            })
            .bounds((int)(centerX + node.x() + scrollX - 50), (int)(centerY + node.y() + scrollY - 10), 100, 20)
            .tooltip(net.minecraft.client.gui.components.Tooltip.create(tooltipContent))
            .createNarration(button -> Component.empty())
            .build()
            ).active = !unlocked && canUnlock;
        }
    }

    private boolean canUnlock(SkillNode node, SkillTreeData treeData) {
        if (node.parents().isEmpty()) return true;
        for (String parentId : node.parents()) {
            if (treeData.isUnlocked(parentId)) return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0) { // Clic gauche
            this.scrollX += dragX;
            this.scrollY += dragY;
            this.rebuildWidgets();
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Dessiner une grille en arrière-plan pour faire "arbre"
        drawGrid(guiGraphics);

        guiGraphics.drawCenteredString(this.font, this.treeTitle, this.width / 2, 20, 0xFFFFFF);
        
        fr.cathay.mod.attachment.SkillTreeData treeData = player.getData(CathayMod.SKILL_TREE);
        
        // Dessiner les connexions entre les nœuds
        for (SkillNode node : nodes) {
            for (String parentId : node.parents()) {
                SkillNode parent = findNode(parentId);
                if (parent != null) {
                    boolean parentUnlocked = treeData.isUnlocked(parentId);
                    boolean nodeUnlocked = treeData.isUnlocked(node.id());
                    
                    int color = 0xFF444444; // Gris par défaut (verrouillé)
                    if (nodeUnlocked) {
                        color = 0xFF55FFFF; // Cyan (débloqué)
                    } else if (parentUnlocked) {
                        color = 0xFFFFF700; // Jaune (prêt à être débloqué)
                    }

                    // Dessiner d'abord un contour noir plus large pour le contraste
                    renderConnection(guiGraphics, (int)(centerX + parent.x() + scrollX), (int)(centerY + parent.y() + scrollY), (int)(centerX + node.x() + scrollX), (int)(centerY + node.y() + scrollY), 8, 0xFF000000);
                    // Dessiner la ligne colorée
                    renderConnection(guiGraphics, (int)(centerX + parent.x() + scrollX), (int)(centerY + parent.y() + scrollY), (int)(centerX + node.x() + scrollX), (int)(centerY + node.y() + scrollY), 4, color);
                }
            }
        }

        // Dessiner les "zones" de couleur derrière les boutons
        for (SkillNode node : nodes) {
            boolean unlocked = treeData.isUnlocked(node.id());
            boolean canUnlock = canUnlock(node, treeData);
            
            int color = 0xAA444444; // Gris sombre semi-transparent
            int outlineColor = 0xFF000000;
            
            if (unlocked) {
                color = 0xAA005555; // Cyan plus foncé semi-transparent
                outlineColor = 0xFF55FFFF;
            } else if (canUnlock) {
                color = 0xAA555500; // Jaune plus foncé semi-transparent
                outlineColor = 0xFFFFF700;
            }

            int nx = (int)(centerX + node.x() + scrollX - 52);
            int ny = (int)(centerY + node.y() + scrollY - 12);
            guiGraphics.fill(nx, ny, nx + 104, ny + 24, color);
            guiGraphics.renderOutline(nx, ny, 104, 24, outlineColor);
        }
        
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void drawGrid(GuiGraphics guiGraphics) {
        int spacing = 50;
        int color = 0x22FFFFFF; // Blanc très transparent
        
        double offsetX = scrollX % spacing;
        double offsetY = scrollY % spacing;

        for (double i = offsetX; i < this.width; i += spacing) {
            guiGraphics.fill((int)i, 0, (int)i + 1, this.height, color);
        }
        for (double i = offsetY; i < this.height; i += spacing) {
            guiGraphics.fill(0, (int)i, this.width, (int)i + 1, color);
        }
    }

    private void renderConnection(GuiGraphics guiGraphics, int x1, int y1, int x2, int y2, int thickness, int color) {
        if (x1 == x2) {
            int startY = Math.min(y1, y2);
            int height = Math.abs(y1 - y2);
            guiGraphics.fill(x1 - thickness / 2, startY, x1 + thickness / 2, startY + height, color);
        } else if (y1 == y2) {
            int startX = Math.min(x1, x2);
            int width = Math.abs(x1 - x2);
            guiGraphics.fill(startX, y1 - thickness / 2, startX + width, y1 + thickness / 2, color);
        } else {
            int midY = y1 + (y2 - y1) / 2;
            // Segment vertical 1
            guiGraphics.fill(x1 - thickness / 2, Math.min(y1, midY) - (thickness / 2), x1 + thickness / 2, Math.max(y1, midY) + (thickness / 2), color);
            // Segment horizontal
            guiGraphics.fill(Math.min(x1, x2) - (thickness / 2), midY - thickness / 2, Math.max(x1, x2) + (thickness / 2), midY + thickness / 2, color);
            // Segment vertical 2
            guiGraphics.fill(x2 - thickness / 2, Math.min(midY, y2) - (thickness / 2), x2 + thickness / 2, Math.max(midY, y2) + (thickness / 2), color);
        }
    }
    
    private SkillNode findNode(String id) {
        return nodes.stream().filter(n -> n.id().equals(id)).findFirst().orElse(null);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Supprime le flou par défaut de 1.21 en dessinant un fond plat
        guiGraphics.fill(0, 0, this.width, this.height, 0xBB000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
