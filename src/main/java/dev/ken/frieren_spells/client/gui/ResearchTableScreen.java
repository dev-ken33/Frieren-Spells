package dev.ken.frieren_spells.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ken.frieren_spells.api.attack_pattern.SpellAttackPattern;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.manager.SpellManager;
import dev.ken.frieren_spells.api.spell.AbstractAttackSpell;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.SpellType;
import dev.ken.frieren_spells.client.gui.menu.ResearchingTableMenu;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.data.SpellDataLoader;
import dev.ken.frieren_spells.data.SpellUpgradeData;
import dev.ken.frieren_spells.data.UpgradeMaterial;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.UpgradeSpellC2S;
import dev.ken.frieren_spells.util.CapUtil;
import dev.ken.frieren_spells.util.ColorUtil;
import dev.ken.frieren_spells.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class ResearchTableScreen extends AbstractContainerScreen<ResearchingTableMenu> {

    private static final ResourceLocation TEX_RESEARCH = Main.id("textures/gui/container/researching_table.png");
    private static final ResourceLocation ICON_UNKNOWN = Main.id("textures/spell_icons/unknown.png");

    private static final int MAIN_U = 0, MAIN_V = 0, MAIN_TEX_W = 372, MAIN_TEX_H = 178;
    private static final int TEX_W = 512, TEX_H = 256;
    private static final int BTN_REL_X = 292, BTN_REL_Y = 118, BTN_W = 72, BTN_H = 20;
    private static final int BTN_NORMAL_U = 0, BTN_NORMAL_V = 206, BTN_HOVER_V = 226;
    private static final int BTN_OFF_U = 72, BTN_OFF_V = 206;

    private int currentPage = 0;
    private static final int NEXT_BTN_X = 250, PREV_BTN_X = 128, ARROW_Y = 60, ARROW_W = 14, ARROW_H = 22, ARROW_V = 179;
    private static final int NEXT_NORMAL_U = 12, NEXT_HOVER_U = 26, NEXT_OFF_U = 40;
    private static final int PREV_NORMAL_U = 54, PREV_HOVER_U = 68 ,PREV_OFF_U = 82;

    private static final int SCROLL_U = 0, SCROLL_V = 179, SCROLL_OFF_U = 6, SCROLL_OFF_V = 179, SCROLL_W = 6, SCROLL_H = 27;

    private final List<AbstractSpell> displaySpells = new ArrayList<>();
    private AbstractSpell selectedSpell = null;
    private int startIndex = 0;
    private boolean isDragging = false;

    private static final int LIST_X = 5, LIST_Y = 24, LIST_W = 88, LIST_H = 140;
    private static final int ENTRY_H = 35, VISIBLE_COUNT = 4, ICON_SIZE = 24;

    private static final int PANEL_CENTER_X = 193;
    private static final int RIGHT_PANEL_CENTER_X = 328;
    private static final int WRAP_WIDTH = 110;

    private ItemStack hoveredUpgradeItem = null;
    private Component hoveredSpellDesc = null;

    public ResearchTableScreen(ResearchingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = MAIN_TEX_W;
        this.imageHeight = MAIN_TEX_H;
        this.inventoryLabelX = 124;
        this.inventoryLabelY = 74;
    }

    @Override
    protected void init() {
        super.init();
        this.displaySpells.clear();
        SpellRegistry.REGISTRY.get().getValues().forEach(spell -> {
            if (spell.getSpellType() != SpellType.FOLK) this.displaySpells.add(spell);
        });
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.hoveredUpgradeItem = null;
        this.hoveredSpellDesc = null;

        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        if (this.hoveredUpgradeItem != null) {
            g.renderTooltip(this.font, this.hoveredUpgradeItem, mouseX, mouseY);
        } else if (this.hoveredSpellDesc != null) {
            g.renderTooltip(this.font, this.font.split(this.hoveredSpellDesc, 150), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        if (selectedSpell == null || !isSpellLearned(selectedSpell)) {
            g.blit(TEX_RESEARCH, x, y, MAIN_U, MAIN_V, 283, MAIN_TEX_H, TEX_W, TEX_H);
        } else {
            g.blit(TEX_RESEARCH, x, y, MAIN_U, MAIN_V, MAIN_TEX_W, MAIN_TEX_H, TEX_W, TEX_H);

            IStatusData status = CapUtil.getOrNull(Minecraft.getInstance().player, StatusProvider.CAP);
            int prof = (status != null) ? status.getSpellLevel(selectedSpell.getId()) : 0;
            boolean isUpgradable = canUpgradeCurrentSpell(selectedSpell, prof, status);

            int u = BTN_NORMAL_U;
            int v = BTN_NORMAL_V;

            if (!isUpgradable) {
                u = BTN_OFF_U;
            } else if (this.isHovering(BTN_REL_X, BTN_REL_Y, BTN_W, BTN_H, mouseX, mouseY)) {
                v = BTN_HOVER_V;
            }

            g.blit(TEX_RESEARCH, x + BTN_REL_X, y + BTN_REL_Y, u, v, BTN_W, BTN_H, TEX_W, TEX_H);

            int totalPages = getTotalPages();
            if (totalPages > 1) {
                boolean nextHover = mouseX >= x + NEXT_BTN_X && mouseX < x + NEXT_BTN_X + ARROW_W && mouseY >= y + ARROW_Y && mouseY < y + ARROW_Y + ARROW_H;
                int nextU = (currentPage < totalPages - 1) ? (nextHover ? NEXT_HOVER_U : NEXT_NORMAL_U) : NEXT_OFF_U;
                g.blit(TEX_RESEARCH, x + NEXT_BTN_X, y + ARROW_Y, nextU, ARROW_V, ARROW_W, ARROW_H, TEX_W, TEX_H);

                boolean prevHover = mouseX >= x + PREV_BTN_X && mouseX < x + PREV_BTN_X + ARROW_W && mouseY >= y + ARROW_Y && mouseY < y + ARROW_Y + ARROW_H;
                int prevU = (currentPage > 0) ? (prevHover ? PREV_HOVER_U : PREV_NORMAL_U) : PREV_OFF_U;
                g.blit(TEX_RESEARCH, x + PREV_BTN_X, y + ARROW_Y, prevU, ARROW_V, ARROW_W, ARROW_H, TEX_W, TEX_H);
            }
        }

        renderSpellList(g, x + LIST_X, y + LIST_Y, mouseX, mouseY);
        renderScrollBar(g, x + LIST_X + LIST_W + 2, y + LIST_Y);
    }

    private void renderSpellList(GuiGraphics g, int startX, int startY, int mouseX, int mouseY) {
        for (int i = 0; i < VISIBLE_COUNT; i++) {
            int index = i + startIndex;
            if (index >= displaySpells.size()) break;
            AbstractSpell spell = displaySpells.get(index);
            int entryY = startY + (i * ENTRY_H);
            boolean isHovered = mouseX >= startX && mouseX < startX + LIST_W && mouseY >= entryY && mouseY < entryY + ENTRY_H;
            boolean isLearned = isSpellLearned(spell);

            if (spell == selectedSpell) g.fill(startX, entryY, startX + LIST_W, entryY + ENTRY_H, 0x44FFFFFF);
            else if (isHovered) {
                g.fill(startX, entryY, startX + LIST_W, entryY + ENTRY_H, 0x22FFFFFF);
                this.hoveredSpellDesc = isLearned ? Component.translatable(spell.getSpellDescKey()) : Component.translatable("gui.frieren_spells.unknown_desc");
            }

            ResourceLocation icon = isLearned ? spell.getSpellIconResource() : ICON_UNKNOWN;
            g.blit(icon, startX + 3, entryY + (ENTRY_H - ICON_SIZE) / 2, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);

            drawScaledWordWrap(g, isLearned ? Component.translatable(spell.getSpellNameKey()) : Component.translatable("gui.frieren_spells.unknown"),
                    startX + 30, entryY + 5, LIST_W - 33, isLearned ? ColorUtil.INFO : ColorUtil.GRAY, 0.85f);

            drawScaledWordWrap(g, isLearned ? Component.translatable(spell.getSpellDescKey()) : Component.translatable("gui.frieren_spells.unknown_desc"),
                    startX + 30, entryY + 18, LIST_W - 33, isLearned ? ColorUtil.INFO : ColorUtil.GRAY, 0.65f);
        }
    }

    private void renderScrollBar(GuiGraphics g, int barX, int barY) {
        int total = displaySpells.size();
        boolean canScroll = total > VISIBLE_COUNT;
        int thumbY = canScroll ? barY + (int) ((LIST_H - SCROLL_H) * ((float) startIndex / (total - VISIBLE_COUNT))) : barY;
        g.blit(TEX_RESEARCH, barX - 1, thumbY, canScroll ? SCROLL_U : SCROLL_OFF_U, canScroll ? SCROLL_V : SCROLL_OFF_V, SCROLL_W, SCROLL_H, TEX_W, TEX_H);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 12, 0x404040, false);
        g.drawString(this.font, this.playerInventoryTitle, 116, 86, 0x404040, false);

        if (selectedSpell == null) {
            drawCenteredWordWrap(g, Component.translatable("gui.frieren_spells.researching_table.select"), PANEL_CENTER_X, 45, WRAP_WIDTH, ColorUtil.GRAY, 0.9f);
        } else if (isSpellLearned(selectedSpell)) {
            IStatusData status = CapUtil.getOrNull(Minecraft.getInstance().player, StatusProvider.CAP);
            int spellLevel = (status != null) ? status.getSpellLevel(selectedSpell.getId()) : 0;
            List<SpellAttackPattern> patterns = getPatterns();
            int totalPages = 1 + patterns.size();
            currentPage = Mth.clamp(currentPage, 0, totalPages - 1);

            if (currentPage == 0) {
                drawCenteredWordWrap(g, Component.translatable(selectedSpell.getSpellNameKey()),
                        PANEL_CENTER_X, 15, WRAP_WIDTH, ColorUtil.INFO, 1.0f);
                drawCenteredWordWrap(g, Component.translatable("gui.frieren_spells.spell_type").append(selectedSpell.getSpellType().displayName()),
                        PANEL_CENTER_X, 30, WRAP_WIDTH, ColorUtil.INFO, 0.7f);
                drawCenteredWordWrap(g, Component.translatable("gui.frieren_spells.spell_level").append(TextUtil.toRoman(spellLevel)),
                        PANEL_CENTER_X, 40, WRAP_WIDTH, ColorUtil.INFO, 0.9f);

                boolean canCastWithoutStaff = selectedSpell.canCastWithoutStaff(spellLevel);

                if (canCastWithoutStaff) {
                    drawCenteredWordWrap(g, Component.translatable("gui.frieren_spells.staff_not_required"), PANEL_CENTER_X, 55, WRAP_WIDTH, ColorUtil.GREEN, 0.8f);
                } else if (selectedSpell instanceof AbstractAttackSpell attackSpell && attackSpell.getRequiredRankForNoStaff() <= selectedSpell.getMaxProficiency()) {
                    int unlockLevel = attackSpell.getRequiredRankForNoStaff();
                    Component unlockText = Component.translatable("gui.frieren_spells.staff_required", TextUtil.toRoman(unlockLevel));
                    drawCenteredWordWrap(g, unlockText, PANEL_CENTER_X, 55, WRAP_WIDTH, ColorUtil.RED, 0.8f);
                } else {
                    Component reqText = Component.translatable("gui.frieren_spells.staff_required", "-");
                    drawCenteredWordWrap(g, reqText, PANEL_CENTER_X, 55, WRAP_WIDTH, ColorUtil.RED, 0.8f);
                }
            } else {
                renderPatternPage(g, patterns.get(currentPage - 1), spellLevel);
            }

            drawScaledText(g, Component.literal((currentPage + 1) + "/" + totalPages), 185, 82, ColorUtil.GRAY, 0.6f);

            renderUpgradePanel(g, selectedSpell, spellLevel, status, mouseX, mouseY);
        }else {
            g.drawString(this.font, Component.translatable("gui.frieren_spells.unknown"), 128, 24, 0xFFFFFF, true);
            g.drawWordWrap(this.font, Component.translatable("gui.frieren_spells.researching_table.unlearned"), 128, 38, 120, 0xBBBBBB);
        }
    }

    private void renderUpgradePanel(GuiGraphics g, AbstractSpell spell, int prof, IStatusData status, int mouseX, int mouseY) {
        int y = 16;

        if (prof < spell.getMaxProficiency()) {
            Component nextLevelInfo = Component.literal(TextUtil.toRoman(prof))
                    .append(Component.literal(" → ").withStyle(s -> s.withColor(ColorUtil.GRAY)))
                    .append(Component.literal(TextUtil.toRoman(prof + 1)).withStyle(s -> s.withColor(ColorUtil.GREEN)));
            drawCenteredWordWrap(g, nextLevelInfo, RIGHT_PANEL_CENTER_X, y, 70, ColorUtil.INFO, 1.1f);
        } else {
            drawCenteredWordWrap(g, Component.literal(TextUtil.toRoman(10)), RIGHT_PANEL_CENTER_X, y, 70, ColorUtil.INFO, 0.9f);
            drawCenteredWordWrap(g, Component.literal("MAX LEVEL"), RIGHT_PANEL_CENTER_X, y + 25, 80, ColorUtil.GOLD, 0.9f);
            return;
        }

        SpellUpgradeData data = SpellDataLoader.INSTANCE.getSpellData(spell.getId());
        if (data == null || data.upgrades == null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            drawCenteredWordWrap(g, Component.literal("Missing Data: " + spell.getId()).withStyle(s -> s.withColor(ColorUtil.RED)), RIGHT_PANEL_CENTER_X, 65, 150, ColorUtil.RED, 1.0f);
            g.pose().popPose();
            return;
        }

        int nextLevel = prof + 1;
        dev.ken.frieren_spells.data.UpgradeLevel upgradeInfo = data.upgrades.get(String.valueOf(nextLevel));

        if (upgradeInfo == null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            drawCenteredWordWrap(g, Component.literal("No Level Data Lv:" + nextLevel).withStyle(s -> s.withColor(ColorUtil.RED)), RIGHT_PANEL_CENTER_X, 65, 150, ColorUtil.RED, 1.0f);
            g.pose().popPose();
            return;
        }

        y += 20;
        int reqMageLv = upgradeInfo.required_mage_level;
        int currentMageLv = (status != null) ? status.getLevel() : 0;

        int lvColor = (currentMageLv >= reqMageLv) ? ColorUtil.GREEN : ColorUtil.RED;

        drawCenteredWordWrap(g, Component.translatable("gui.frieren_spells.req_mage_level"), RIGHT_PANEL_CENTER_X, y, 80, ColorUtil.COMMON, 0.65f);
        y += 10;
        drawCenteredWordWrap(g, Component.literal("Lv: " + reqMageLv).withStyle(s -> s.withColor(lvColor)), RIGHT_PANEL_CENTER_X, y, 80, ColorUtil.INFO, 0.8f);
        y += 10;
        drawCenteredWordWrap(g, Component.translatable("gui.frieren_spells.req_require_material"), RIGHT_PANEL_CENTER_X, y, 80, ColorUtil.COMMON, 0.65f);

        int gradeY = 65;
        List<UpgradeMaterial> materials = upgradeInfo.materials;

        if (materials == null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            drawCenteredWordWrap(g, Component.literal("Materials is NULL!").withStyle(s -> s.withColor(ColorUtil.RED)), RIGHT_PANEL_CENTER_X, gradeY, 150, ColorUtil.RED, 1.0f);
            g.pose().popPose();
            return;
        }

        int displayCount = Math.min(materials.size(), 4);

        if (displayCount > 0) {
            int itemSpacing = 18;
            int startX = RIGHT_PANEL_CENTER_X - ((displayCount - 1) * itemSpacing / 2) - 8;

            for (int i = 0; i < displayCount; i++) {
                UpgradeMaterial mat = materials.get(i);
                ResourceLocation itemRes = ResourceLocation.tryParse(mat.item());
                Item item = ForgeRegistries.ITEMS.getValue(itemRes != null ? itemRes : new ResourceLocation("minecraft:barrier"));
                ItemStack stack = new ItemStack(item != null ? item : Items.BARRIER, mat.count());

                int renderX = startX + (i * itemSpacing);
                int renderY = gradeY;

                g.pose().pushPose();
                g.pose().translate(0, 0, 150);
                g.renderFakeItem(stack, renderX, renderY);
                renderItemCount(g, stack, renderX, renderY);
                g.pose().popPose();

                int absX = this.leftPos + renderX;
                int absY = this.topPos + renderY;
                if (mouseX >= absX && mouseX < absX + 16 && mouseY >= absY && mouseY < absY + 16) {
                    this.hoveredUpgradeItem = stack;
                }
            }
        }
    }

    private void renderItemCount(GuiGraphics g, ItemStack stack, int x, int y) {
        String countStr = String.valueOf(stack.getCount());
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        float s = 0.7f;
        g.pose().scale(s, s, s);
        int tx = (int) ((x + 16 - this.font.width(countStr) * s) / s);
        int ty = (int) ((y + 11) / s);
        g.drawString(this.font, countStr, tx, ty, ColorUtil.INFO, true);
        g.pose().popPose();
    }

    private void renderPatternPage(GuiGraphics g, SpellAttackPattern pattern, int currentSpellLevel) {
        int y = 15;
        drawCenteredWordWrap(g, pattern.getDisplayName(), PANEL_CENTER_X, y, WRAP_WIDTH, ColorUtil.GOLD, 1.0f);

        boolean unlocked = currentSpellLevel >= pattern.getRequiredSpellLevel();
        Component lockText = unlocked
                ? Component.translatable("gui.frieren_spells.unlocked")
                : Component.translatable("gui.frieren_spells.unlock_at", TextUtil.toRoman(pattern.getRequiredSpellLevel()));
        g.drawCenteredString(this.font, lockText, PANEL_CENTER_X, y + 12, unlocked ? ColorUtil.GREEN : ColorUtil.RED);

        if (selectedSpell instanceof AbstractAttackSpell attackSpell) {
            float s = 0.8f;
            int sy = (int)((y + 20) / s);
            g.pose().pushPose();
            g.pose().scale(s, s, s);

            Player player = Minecraft.getInstance().player;
            IStatusData status = CapUtil.getOrNull(player, StatusProvider.CAP);

            if (status != null) {
                ResourceLocation patternId = pattern.getId();
                int pLevel = status.getProficiency(patternId);

                // --- 熟練度レベルの表示 (解放済みの場合のみ) ---
                if (unlocked) {
                    sy += 10;
                    if (pLevel >= 10) {
                        drawCenteredStat(g, PANEL_CENTER_X, sy, "gui.frieren_spells.proficiency", "Lv.MAX", ColorUtil.GOLD, s);
                    } else {
                        int currentExp = status.getCurrentLevelProficiencyExp(patternId);
                        int requiredExp = status.getProficiencyExpRequirement(pLevel);
                        String levelStr = "Lv." + pLevel + " (" + currentExp + " / " + requiredExp + " XP)";
                        drawCenteredStat(g, PANEL_CENTER_X, sy, "gui.frieren_spells.proficiency", levelStr, ColorUtil.GOLD, s);
                    }
                    sy += 12;
                } else {
                    sy += 20;
                }

                int statColor = unlocked ? ColorUtil.COMMON : ColorUtil.GRAY;

                // 1. 消費魔力
                int finalMana = SpellManager.calculatePreviewManaCost(attackSpell, status, pattern);
                drawCenteredStat(g, PANEL_CENTER_X, sy, "gui.frieren_spells.mana_cost", String.valueOf(finalMana), statColor, s);
                sy += 12;

                // 2. 詠唱時間 ＆ パターンの増減(%)
                float finalCast = SpellManager.calculatePreviewCastTime(attackSpell, status, pattern) / 20f; // tick -> seconds
                String castText = String.format("%.2fs", finalCast);

                float castMult = pattern.getCastTimeMul(); // ★修正: getCastTimeMultiplier() -> getCastTimeMul() に統一
                if (castMult != 1.0f) {
                    float castPercent = (castMult - 1.0f) * 100.0f;
                    castText += String.format(" (%s%.1f%%)", castPercent > 0 ? "+" : "", castPercent);
                }

                drawCenteredStat(g, PANEL_CENTER_X, sy, "gui.frieren_spells.cast_time", castText, statColor, s);
                sy += 12;

                // 3. クールダウン
                float finalCD = SpellManager.calculatePreviewCooldown(attackSpell, status, pattern) / 20f; // tick -> seconds
                drawCenteredStat(g, PANEL_CENTER_X, sy, "gui.frieren_spells.cooldown", String.format("%.2fs", finalCD), statColor, s);

                // 4. ダメージボーナス (熟練度によるボーナスのみ)
                if (unlocked) {
                    // ★修正: パターン依存のダメージ倍率処理を完全に削除し、熟練度ボーナスのみ表示
                    float levelPowerBonus = (attackSpell.getPowerMultiplier(pLevel) - 1.0f) * 100.0f;

                    // 熟練度Lv2以上の場合のみ表示 (Lv1はボーナス0%なので非表示)
                    if (pLevel > 1) {
                        sy += 12;
                        String bonusValue = "+" + (int)levelPowerBonus + "%";
                        drawCenteredStat(g, PANEL_CENTER_X, sy, "gui.frieren_spells.power_bonus", bonusValue, ColorUtil.GREEN, s);
                    }
                }
            }

            g.pose().popPose();
        }
    }

    private void drawCenteredWordWrap(GuiGraphics g, Component text, int centerX, int y, int maxWidth, int color, float scale) {
        g.pose().pushPose();
        g.pose().scale(scale, scale, scale);
        List<FormattedCharSequence> lines = this.font.split(text, (int)(maxWidth / scale));
        for (int i = 0; i < lines.size(); i++) {
            g.drawCenteredString(this.font, lines.get(i), (int)(centerX / scale), (int)(y / scale) + (i * 9), color);
        }
        g.pose().popPose();
    }

    private void drawCenteredStat(GuiGraphics g, int centerX, int y, String translationKey, String value, int color, float scale) {
        Component text = Component.translatable(translationKey).append(Component.literal(value).withStyle(s -> s.withColor(ColorUtil.INFO)));
        g.drawCenteredString(this.font, text, (int)(centerX / scale), y, color);
    }

    private void drawScaledText(GuiGraphics g, Component text, int x, int y, int color, float scale) {
        g.pose().pushPose();
        g.pose().scale(scale, scale, scale);
        g.drawString(this.font, text, (int)(x / scale), (int)(y / scale), color, false);
        g.pose().popPose();
    }

    private void drawScaledWordWrap(GuiGraphics g, Component text, int x, int y, int maxWidth, int color, float scale) {
        g.pose().pushPose();
        g.pose().scale(scale, scale, scale);
        List<FormattedCharSequence> lines = this.font.split(text, (int) (maxWidth / scale));
        for (int i = 0; i < Math.min(lines.size(), 2); i++) {
            g.drawString(this.font, lines.get(i), (int) (x / scale), (int) (y / scale) + (i * 9), color, false);
        }
        g.pose().popPose();
    }

    private boolean canUpgradeCurrentSpell(AbstractSpell spell, int prof, IStatusData status) {
        if (spell == null || prof >= spell.getMaxProficiency()) return false;

        SpellUpgradeData data = SpellDataLoader.INSTANCE.getSpellData(spell.getId());
        if (data == null || data.upgrades == null) return false;

        dev.ken.frieren_spells.data.UpgradeLevel upgradeInfo = data.upgrades.get(String.valueOf(prof + 1));
        if (upgradeInfo == null) return false;

        if (status == null || status.getLevel() < upgradeInfo.required_mage_level) {
            return false;
        }

        if (upgradeInfo.materials != null) {
            for (UpgradeMaterial mat : upgradeInfo.materials) {
                ResourceLocation itemRes = ResourceLocation.tryParse(mat.item());
                if (itemRes == null) continue;
                Item neededItem = ForgeRegistries.ITEMS.getValue(itemRes);
                if (neededItem == null || neededItem == Items.AIR) continue;

                int neededCount = mat.count();
                int foundCount = 0;

                for (int i = 36; i < 40; i++) {
                    ItemStack stack = this.menu.slots.get(i).getItem();
                    if (stack.is(neededItem)) {
                        foundCount += stack.getCount();
                    }
                }

                if (foundCount < neededCount) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta > 0 && startIndex > 0) startIndex--;
        else if (delta < 0 && startIndex < displaySpells.size() - VISIBLE_COUNT) startIndex++;
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = this.leftPos, y = this.topPos;
        if (button == 0) {
            if (displaySpells.size() > VISIBLE_COUNT) {
                int scrollX = x + LIST_X + LIST_W + 1;
                int scrollY = y + LIST_Y;
                if (mouseX >= scrollX && mouseX < scrollX + SCROLL_W && mouseY >= scrollY && mouseY < scrollY + LIST_H) {
                    this.isDragging = true;
                    return true;
                }
            }

            if (mouseX >= x + LIST_X && mouseX < x + LIST_X + LIST_W && mouseY >= y + LIST_Y && mouseY < y + LIST_Y + LIST_H) {
                int clickedIndex = startIndex + (int) ((mouseY - (y + LIST_Y)) / ENTRY_H);
                if (clickedIndex < displaySpells.size()) {
                    this.selectedSpell = displaySpells.get(clickedIndex);
                    this.currentPage = 0;
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));

                    boolean active = isSpellLearned(this.selectedSpell);
                    this.menu.setSpellActive(active);
                    if (Minecraft.getInstance().gameMode != null) {
                        Minecraft.getInstance().gameMode.handleInventoryButtonClick(this.menu.containerId, active ? 1 : 0);
                    }

                    return true;
                }
            }
            if (selectedSpell != null && isSpellLearned(selectedSpell)) {
                int rx = (int) mouseX - x, ry = (int) mouseY - y, total = getTotalPages();
                if (total > 1 && ry >= ARROW_Y && ry <= ARROW_Y + ARROW_H) {
                    if (rx >= NEXT_BTN_X && rx <= NEXT_BTN_X + ARROW_W && currentPage < total - 1) {
                        currentPage++;
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                        return true;
                    }
                    if (rx >= PREV_BTN_X && rx <= PREV_BTN_X + ARROW_W && currentPage > 0) {
                        currentPage--;
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                        return true;
                    }
                }
                if (rx >= BTN_REL_X && rx <= BTN_REL_X + BTN_W && ry >= BTN_REL_Y && ry <= BTN_REL_Y + BTN_H) {

                    IStatusData status = CapUtil.getOrNull(Minecraft.getInstance().player, StatusProvider.CAP);
                    int prof = (status != null) ? status.getSpellLevel(selectedSpell.getId()) : 0;

                    if (canUpgradeCurrentSpell(selectedSpell, prof, status)) {
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F));

                        ModNet.CHANNEL.sendToServer(
                                new UpgradeSpellC2S(selectedSpell.getId())
                        );
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.isDragging && this.displaySpells.size() > VISIBLE_COUNT) {
            int maxStartIndex = this.displaySpells.size() - VISIBLE_COUNT;
            int trackHeight = LIST_H - SCROLL_H;

            double yOffset = (mouseY - (this.topPos + LIST_Y) - (SCROLL_H / 2.0));
            float scrollPercentage = (float) Mth.clamp(yOffset / trackHeight, 0.0, 1.0);

            this.startIndex = (int) (scrollPercentage * maxStartIndex + 0.5f);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isDragging) {
            this.isDragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private int getTotalPages() { return selectedSpell == null ? 0 : 1 + getPatterns().size(); }
    private List<SpellAttackPattern> getPatterns() { return (selectedSpell instanceof AbstractAttackSpell attack) ? attack.getAvailablePatterns() : List.of(); }
    private boolean isSpellLearned(AbstractSpell spell) {
        IStatusData status = CapUtil.getOrNull(Minecraft.getInstance().player, StatusProvider.CAP);
        return status != null && status.getSpellLevel(spell.getId()) > 0;
    }

    @Override
    public boolean isPauseScreen() {
        return super.isPauseScreen();
    }
}