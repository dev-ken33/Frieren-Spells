package dev.ken.frieren_spells.client.gui;

import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.wheel.SelectActiveSpellC2S;
import dev.ken.frieren_spells.util.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * 魔法ホイール画面（ゲームモードセレクター風）
 * - SpellWheel キー押下で開く
 * - マウスを当てるとスロットハイライト
 * - キーを離すとそのスロットを確定し閉じる
 */
public class SpellWheelScreen extends Screen {

    private final ISpellData spellData;
    private final IconResolver iconResolver;

    private int hoveredSlot = -1;
    private static final int SLOT_COUNT = 4;
    private static final int RADIUS = 40;
    private static final int SLOT_SIZE = 40;
    private static final int ICON_SIZE = 32;

    public interface IconResolver {
        ResourceLocation apply(ResourceLocation spellId);
    }

    public SpellWheelScreen(ISpellData data, IconResolver resolver) {
        super(Component.translatable("screen.frieren_spells.wheel"));
        this.spellData = data;
        this.iconResolver = resolver;
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float pt) {
        renderBackground(g);



        int cx = width / 2;
        int cy = height / 2;

        hoveredSlot = -1;

        // 0: 左上, 1: 左下, 2: 右下, 3: 右上（反時計回り）
        int[][] offsets = {
                {-1, -1}, // slot 0 → 左上
                {-1,  1}, // slot 1 → 左下
                { 1,  1}, // slot 2 → 右下
                { 1, -1}  // slot 3 → 右上
        };

        for (int i = 0; i < SLOT_COUNT; i++) {
            int ox = offsets[i][0];
            int oy = offsets[i][1];

            int sx = cx + ox * RADIUS;
            int sy = cy + oy * RADIUS;

            boolean hover = isIn(mouseX, mouseY,
                    sx - SLOT_SIZE / 2, sy - SLOT_SIZE / 2
            );
            if (hover) hoveredSlot = i;

            // スロット背景
            g.fill(sx - SLOT_SIZE / 2, sy - SLOT_SIZE / 2,
                    sx + SLOT_SIZE / 2, sy + SLOT_SIZE / 2,
                    hover ? 0x88FFFFFF : 0x55000000);

            // 魔法アイコン
            ResourceLocation spellId = spellData.getSelectedSpell(i);
            if (spellId != null) {
                ResourceLocation icon = iconResolver.apply(spellId);
                g.blit(icon,
                        sx - ICON_SIZE / 2, sy - ICON_SIZE / 2,
                        0, 0, ICON_SIZE, ICON_SIZE,
                        32, 32);
            }

            // スロット番号（1〜4）
            g.drawCenteredString(this.font, Component.literal(String.valueOf(i + 1)),
                    sx, sy + SLOT_SIZE / 2 + 5,
                    hover ? 0xFFFFFF : 0xAAAAAA);
        }

        if (hoveredSlot >= 0) {
            ResourceLocation id = spellData.getSelectedSpell(hoveredSlot);
            if (id != null) {
                String key = "spell." + id.getNamespace() + "." + id.getPath() + ".name";
                g.drawCenteredString(this.font, Component.translatable(key),
                        cx, cy - 80, ColorUtil.COMMON);
            }
        }

        super.render(g, mouseX, mouseY, pt);
    }

    /** マウスが矩形内にあるか */
    private static boolean isIn(int mx, int my, int x, int y) {
        return mx >= x && my >= y && mx < x + SpellWheelScreen.SLOT_SIZE && my < y + SpellWheelScreen.SLOT_SIZE;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return super.keyReleased(keyCode, scanCode, modifiers);

        if (ModKeys.SPELL_WHEEL.matches(keyCode, scanCode)) {
            if (hoveredSlot >= 0) {
                // サーバーに選択スロットを通知
                ModNet.CHANNEL.sendToServer(new SelectActiveSpellC2S(hoveredSlot));

                // クライアント側でも即座に反映
                mc.player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                    cap.setCurrentSlot(hoveredSlot);
                    ResourceLocation selectedId = cap.getSelectedSpell(hoveredSlot);

                    // ★ ここで ClientSpellState を更新！
                    ClientSpellState.setSelectedSpell(selectedId);
                    ClientSpellState.updateOverlayMode(selectedId); // モードを自動判別して切り替え
                });
            }
            mc.setScreen(null);
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
