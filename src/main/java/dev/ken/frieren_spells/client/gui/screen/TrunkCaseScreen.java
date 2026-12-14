package dev.ken.frieren_spells.client.gui.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.client.gui.menu.TrunkCaseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class TrunkCaseScreen extends AbstractContainerScreen<TrunkCaseMenu> {
    // ★用意したテクスチャのパスを指定
    // assets/frieren_spells/textures/gui/trunk_gui.png に配置してください
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Main.MODID, "textures/gui/container/trunk_case.png");

    public TrunkCaseScreen(TrunkCaseMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);

        // ラージチェストの標準サイズ
        this.imageWidth = 176;
        this.imageHeight = 222;

        this.titleLabelX = 8;
        this.titleLabelY = 6;

        // 「Inventory」の文字位置をスロットに合わせて下にずらす
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 128;
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 背景の暗転を描画
        this.renderBackground(graphics);

        super.render(graphics, mouseX, mouseY, partialTick);

        // アイテムのツールチップ（説明文）を描画
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        // 256x256のテクスチャから 176x222 を切り出し
        graphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight, 256, 256);
    }
}