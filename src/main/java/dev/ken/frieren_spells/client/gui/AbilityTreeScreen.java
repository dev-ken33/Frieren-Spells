package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationData;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.mana_manipulation.UnlockManipulationC2S;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class AbilityTreeScreen extends Screen {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Main.MODID, "textures/gui/info/ability_tree.png");

    // 他のGUIと位置を揃えるための計算用定数
    private static final int PANEL_W = 255;
    private static final int PANEL_H = 255;
    private static final int TAB_Y_OFFSET = 20;

    // この画面自体の実際のサイズ
    private static final int GUI_W = 248;
    private static final int GUI_H = 183;

    // スクロール量とその限界値
    private double scrollX = 0;
    private double scrollY = 0;
    private double minScrollX = 0;
    private double maxScrollX = 0;
    private double minScrollY = 0;
    private double maxScrollY = 0;

    private final List<TreeNode> nodes = new ArrayList<>();
    private final List<PathData> paths = new ArrayList<>();

    // 黒い画面の領域設定
    private final int CLIP_OFFSET_X = 28;
    private final int CLIP_OFFSET_Y = 47;
    private final int CLIP_WIDTH = 193;
    private final int CLIP_HEIGHT = 108;

    public enum PathType {
        HORIZONTAL(52, 183, 30, 5),
        VERTICAL(52, 188, 5, 30),
        T_JUNCTION(57, 188, 15, 24),
        TURN_DOWN_RIGHT(82, 183, 15, 15),
        TURN_UP_RIGHT(97, 183, 15, 15),
        TURN_RIGHT_UP(112, 183, 15, 15),
        TURN_RIGHT_DOWN(127, 183, 15, 15);

        final int u, v, width, height;
        PathType(int u, int v, int width, int height) {
            this.u = u; this.v = v; this.width = width; this.height = height;
        }
    }

    private static class PathData {
        PathType type;
        int x, y;
        String requiredSkillId;

        PathData(PathType type, int x, int y, String requiredSkillId) {
            this.type = type;
            this.x = x;
            this.y = y;
            this.requiredSkillId = requiredSkillId;
        }
    }

    private static class TreeNode {
        String id;
        int x, y;
        String parentId;
        List<String> conflicts;
        ItemStack icon;

        TreeNode(String id, int x, int y, String parentId, List<String> conflicts, ItemStack icon) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.parentId = parentId;
            this.conflicts = conflicts != null ? conflicts : new ArrayList<>();
            this.icon = icon;
        }
    }

    public AbilityTreeScreen() {
        super(Component.literal("Mana Ability Tree"));

        // 例: ツリーの組み立て
        nodes.add(new TreeNode("detection", 0, 0, null, null, new ItemStack(Items.COMPASS)));
        nodes.add(new TreeNode("restriction", 56, 0, "detection", null, new ItemStack(Items.IRON_NUGGET)));
        nodes.add(new TreeNode("concealment", 112, 0, "restriction", null, new ItemStack(Items.GHAST_TEAR)));

        paths.add(new PathData(PathType.HORIZONTAL, 26, 11, "restriction"));
        paths.add(new PathData(PathType.HORIZONTAL, 82, 11, "concealment"));
    }

    @Override
    protected void init() {
        super.init();
        this.scrollX = 0;
        this.scrollY = 0;
        updateScrollBounds(); // 画面を開いた時にスクロール限界を計算
    }

    // ノードの配置からスクロール限界値を自動計算する
    private void updateScrollBounds() {
        if (nodes.isEmpty()) return;

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;

        for (TreeNode node : nodes) {
            if (node.x < minX) minX = node.x;
            if (node.x > maxX) maxX = node.x;
            if (node.y < minY) minY = node.y;
            if (node.y > maxY) maxY = node.y;
        }

        int nodeW = 26;
        int nodeH = 26;
        int padding = 20; // 画面端の余白

        int halfW = CLIP_WIDTH / 2;
        int halfH = CLIP_HEIGHT / 2;

        this.minScrollX = -halfW + padding - maxX;
        this.maxScrollX = halfW - padding - nodeW - minX;

        this.minScrollY = -halfH + padding - maxY;
        this.maxScrollY = halfH - padding - nodeH - minY;

        // ツリー全体が画面より小さい場合は中央に固定
        if (this.minScrollX > this.maxScrollX) {
            double mid = (this.minScrollX + this.maxScrollX) / 2.0;
            this.minScrollX = this.maxScrollX = mid;
        }
        if (this.minScrollY > this.maxScrollY) {
            double mid = (this.minScrollY + this.maxScrollY) / 2.0;
            this.minScrollY = this.maxScrollY = mid;
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        // ★他の画面と完全に一致する基準座標を計算 (255x255基準で左上を固定)
        int bgX = (this.width - PANEL_W) / 2;
        int bgY = (this.height - PANEL_H) / 2 + TAB_Y_OFFSET;

        // 1. 背景の描画 (基準座標は合わせつつ、描画するサイズは 248x183 に限定する)
        graphics.blit(TEXTURE, bgX, bgY, 0, 0, GUI_W, GUI_H, 256, 256);

        Minecraft mc = Minecraft.getInstance();
        ManaManipulationData manaCap = null;

        if (mc.player != null) {
            manaCap = mc.player.getCapability(ManaManipulationProvider.CAP).orElse(null);
        }

        // --- シザー領域（黒い画面）の設定 ---
        int clipX = bgX + CLIP_OFFSET_X;
        int clipY = bgY + CLIP_OFFSET_Y;

        // 指定された黒い領域 (193x108) のみ描画を許可する
        graphics.enableScissor(clipX, clipY, clipX + CLIP_WIDTH, clipY + CLIP_HEIGHT);

        // 中心点を黒い領域 (193x108) のど真ん中に設定
        int offsetX = clipX + (CLIP_WIDTH / 2) + (int) this.scrollX;
        int offsetY = clipY + (CLIP_HEIGHT / 2) + (int) this.scrollY;

        // 2. パスの描画
        for (PathData path : paths) {
            boolean isPathLit = manaCap != null && manaCap.isUnlocked(ManipulationRegistry.get(Main.id(path.requiredSkillId)));
            int drawU = path.type.u + (isPathLit ? 0 : 90);
            graphics.blit(TEXTURE, path.x + offsetX, path.y + offsetY, drawU, path.type.v, path.type.width, path.type.height);
        }

        // 3. ノードの描画
        for (TreeNode node : nodes) {
            boolean isUnlocked = manaCap != null && manaCap.isUnlocked(ManipulationRegistry.get(Main.id(node.id)));
            int drawX = node.x + offsetX;
            int drawY = node.y + offsetY;

            int drawU = isUnlocked ? 0 : 26;
            graphics.blit(TEXTURE, drawX, drawY, drawU, 183, 26, 26);

            if (node.icon != null) {
                graphics.renderFakeItem(node.icon, drawX + 5, drawY + 5);
            }
        }

        // シザー解除
        graphics.disableScissor();

        // 4. ツールチップの描画（黒い画面の領域内のみ反応させる）
        for (TreeNode node : nodes) {
            int drawX = node.x + offsetX;
            int drawY = node.y + offsetY;

            if (isMouseOver(mouseX, mouseY, clipX, clipY, CLIP_WIDTH, CLIP_HEIGHT) &&
                    mouseX >= drawX && mouseX <= drawX + 26 && mouseY >= drawY && mouseY <= drawY + 26) {
                graphics.renderTooltip(this.font, Component.literal(node.id), mouseX, mouseY);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return super.mouseClicked(mouseX, mouseY, button);

            // 1. タブの当たり判定
            int tabBaseX = (this.width - PANEL_W) / 2;
            int tabBaseY = (this.height - PANEL_H) / 2 + TAB_Y_OFFSET;

            InfoTabBar.Tab hit = InfoTabBar.hitWhich(tabBaseX, tabBaseY, (int) mouseX, (int) mouseY);

            if (hit == InfoTabBar.Tab.INFO) {
                mc.setScreen(new InfoMainScreen());
                return true;
            } else if (hit == InfoTabBar.Tab.ASSIGN) {
                mc.setScreen(new SpellAssignmentScreen());
                return true;
            } else if (hit == InfoTabBar.Tab.STATUS) {
                mc.setScreen(new StatusAllocationScreen());
                return true;
            } else if (hit == InfoTabBar.Tab.ABILITY) {
                return true;
            }

            // 2. ノードの当たり判定
            int bgX = (this.width - PANEL_W) / 2;
            int bgY = (this.height - PANEL_H) / 2 + TAB_Y_OFFSET;

            int clipX = bgX + CLIP_OFFSET_X;
            int clipY = bgY + CLIP_OFFSET_Y;

            int offsetX = clipX + (CLIP_WIDTH / 2) + (int) this.scrollX;
            int offsetY = clipY + (CLIP_HEIGHT / 2) + (int) this.scrollY;

            // 指定された 193x108 の黒い画面外をクリックした場合は無視する
            if (!isMouseOver((int)mouseX, (int)mouseY, clipX, clipY, CLIP_WIDTH, CLIP_HEIGHT)) {
                return super.mouseClicked(mouseX, mouseY, button);
            }

            ManaManipulationData cap = mc.player.getCapability(ManaManipulationProvider.CAP).orElse(null);
            if (cap == null) return super.mouseClicked(mouseX, mouseY, button);

            for (TreeNode node : nodes) {
                int drawX = node.x + offsetX;
                int drawY = node.y + offsetY;

                if (mouseX >= drawX && mouseX <= drawX + 26 && mouseY >= drawY && mouseY <= drawY + 26) {
                    if (cap.isUnlocked(ManipulationRegistry.get(Main.id(node.id)))) return true;

                    if (node.parentId != null && !cap.isUnlocked(ManipulationRegistry.get(Main.id(node.parentId)))) {
                        mc.player.displayClientMessage(Component.literal("前提スキルが未解放です"), true);
                        return true;
                    }

                    for (String conflict : node.conflicts) {
                        if (cap.isUnlocked(ManipulationRegistry.get(Main.id(conflict)))) {
                            mc.player.displayClientMessage(Component.literal("相反するスキルを習得済みです"), true);
                            return true;
                        }
                    }

                    ModNet.CHANNEL.sendToServer(new UnlockManipulationC2S(Main.id(node.id)));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0) {
            this.scrollX += dragX;
            this.scrollY += dragY;

            // ツリーの端でスクロールを止める
            this.scrollX = net.minecraft.util.Mth.clamp(this.scrollX, this.minScrollX, this.maxScrollX);
            this.scrollY = net.minecraft.util.Mth.clamp(this.scrollY, this.minScrollY, this.maxScrollY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    private boolean isMouseOver(int mouseX, int mouseY, int rectX, int rectY, int width, int height) {
        return mouseX >= rectX && mouseX < rectX + width && mouseY >= rectY && mouseY < rectY + height;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}