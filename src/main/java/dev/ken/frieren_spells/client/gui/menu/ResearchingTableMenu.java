package dev.ken.frieren_spells.client.gui.menu;

import dev.ken.frieren_spells.block.ModBlocks;
import dev.ken.frieren_spells.block.entity.ResearchingTableBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

public class ResearchingTableMenu extends AbstractContainerMenu {
    public final ResearchingTableBlockEntity blockEntity;
    private final ContainerLevelAccess levelAccess;

    // ★ 魔法が選択・習得されているかの判定フラグ（サーバーと同期される）
    private boolean isSpellActive = false;

    // --- コンストラクタ（クライアント側用） ---
    public ResearchingTableMenu(int id, Inventory inv, FriendlyByteBuf extraData) {
        this(id, inv, inv.player.level().getBlockEntity(extraData.readBlockPos()));
    }

    // --- コンストラクタ（サーバー側用 / 共通処理） ---
    public ResearchingTableMenu(int id, Inventory inv, BlockEntity entity) {
        super(ModMenuTypes.RESEARCHING_TABLE_MENU.get(), id);

        checkContainerSize(inv, 4);
        this.blockEntity = (ResearchingTableBlockEntity) entity;
        this.levelAccess = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());

        addPlayerInventory(inv);
        addPlayerHotbar(inv);

        // ──────────────────────────────
        // 強化スロット (フラグと連動して配置/非配置・クリック可否を切り替え)
        // ──────────────────────────────
        this.blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(iItemHandler -> {
            this.addSlot(new SlotItemHandler(iItemHandler, 0, 290, 85) {
                @Override public boolean isActive() { return isSpellActive; }
                @Override public boolean mayPlace(@NotNull ItemStack stack) { return isSpellActive && super.mayPlace(stack); }
            });
            this.addSlot(new SlotItemHandler(iItemHandler, 1, 310, 85) {
                @Override public boolean isActive() { return isSpellActive; }
                @Override public boolean mayPlace(@NotNull ItemStack stack) { return isSpellActive && super.mayPlace(stack); }
            });
            this.addSlot(new SlotItemHandler(iItemHandler, 2, 330, 85) {
                @Override public boolean isActive() { return isSpellActive; }
                @Override public boolean mayPlace(@NotNull ItemStack stack) { return isSpellActive && super.mayPlace(stack); }
            });
            this.addSlot(new SlotItemHandler(iItemHandler, 3, 350, 85) {
                @Override public boolean isActive() { return isSpellActive; }
                @Override public boolean mayPlace(@NotNull ItemStack stack) { return isSpellActive && super.mayPlace(stack); }
            });
        });
    }

    // =========================================================================
    // ★ 追加：クライアント(画面)からの「選択状態の変更」をサーバー側で受け取る処理
    // =========================================================================
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0) {
            this.isSpellActive = false;
            return true;
        } else if (id == 1) {
            this.isSpellActive = true;
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    public void setSpellActive(boolean active) {
        this.isSpellActive = active;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.levelAccess, player, ModBlocks.RESEARCHING_TABLE.get());
    }

    @Override
    public void removed(Player playerIn) {
        super.removed(playerIn);
        if (!playerIn.level().isClientSide) {
            for (int i = 36; i < 40; i++) {
                Slot slot = this.slots.get(i);
                if (slot != null && slot.hasItem()) {
                    ItemStack stack = slot.getItem();
                    if (!playerIn.getInventory().add(stack)) {
                        playerIn.drop(stack, false);
                    }
                    slot.set(ItemStack.EMPTY);
                }
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player playerIn, int index) {
        Slot sourceSlot = this.slots.get(index);
        if (sourceSlot == null || !sourceSlot.hasItem()) return ItemStack.EMPTY;

        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copyOfSourceStack = sourceStack.copy();

        int TE_INVENTORY_FIRST_SLOT_INDEX = 36;
        int TE_INVENTORY_SLOT_COUNT = 4;

        // ★ 魔法が選択されていない・未習得の時は移動を禁止
        if (index < TE_INVENTORY_FIRST_SLOT_INDEX && !this.isSpellActive) {
            return ItemStack.EMPTY;
        }

        if (index >= TE_INVENTORY_FIRST_SLOT_INDEX && index < TE_INVENTORY_FIRST_SLOT_INDEX + TE_INVENTORY_SLOT_COUNT) {
            if (!moveItemStackTo(sourceStack, 0, TE_INVENTORY_FIRST_SLOT_INDEX, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < TE_INVENTORY_FIRST_SLOT_INDEX) {
            if (!moveItemStackTo(sourceStack, TE_INVENTORY_FIRST_SLOT_INDEX, TE_INVENTORY_FIRST_SLOT_INDEX + TE_INVENTORY_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (sourceStack.getCount() == 0) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        sourceSlot.onTake(playerIn, sourceStack);
        return copyOfSourceStack;
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int l = 0; l < 9; ++l) {
                this.addSlot(new Slot(playerInventory, l + i * 9 + 9, 115 + l * 18, 97 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 115 + i * 18, 155));
        }
    }

    // サーバー側での強化処理 (変更なし)
    public void tryUpgradeSpell(net.minecraft.server.level.ServerPlayer player, net.minecraft.resources.ResourceLocation spellId) {
        player.getCapability(dev.ken.frieren_spells.api.caps.status.StatusProvider.CAP).ifPresent(status -> {
            int currentSpellLevel = status.getSpellLevel(spellId);
            dev.ken.frieren_spells.api.spell.AbstractSpell spell = dev.ken.frieren_spells.api.spell.SpellRegistry.REGISTRY.get().getValue(spellId);

            if (spell == null || currentSpellLevel >= spell.getMaxProficiency()) return;
            dev.ken.frieren_spells.data.SpellUpgradeData data = dev.ken.frieren_spells.data.SpellDataLoader.INSTANCE.getSpellData(spellId);
            if (data == null || data.upgrades == null) return;
            dev.ken.frieren_spells.data.UpgradeLevel upgradeInfo = data.upgrades.get(String.valueOf(currentSpellLevel + 1));
            if (upgradeInfo == null) return;
            if (status.getLevel() < upgradeInfo.required_mage_level) return;

            if (upgradeInfo.materials != null) {
                for (dev.ken.frieren_spells.data.UpgradeMaterial mat : upgradeInfo.materials) {
                    net.minecraft.resources.ResourceLocation itemRes = net.minecraft.resources.ResourceLocation.tryParse(mat.item());
                    if (itemRes == null) return;
                    net.minecraft.world.item.Item neededItem = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(itemRes);
                    if (neededItem == null || neededItem == net.minecraft.world.item.Items.AIR) return;

                    int neededCount = mat.count();
                    int foundCount = 0;
                    for (int i = 36; i < 40; i++) {
                        if (this.slots.get(i).getItem().is(neededItem)) foundCount += this.slots.get(i).getItem().getCount();
                    }
                    if (foundCount < neededCount) return;
                }

                for (dev.ken.frieren_spells.data.UpgradeMaterial mat : upgradeInfo.materials) {
                    net.minecraft.resources.ResourceLocation itemRes = net.minecraft.resources.ResourceLocation.tryParse(mat.item());
                    net.minecraft.world.item.Item neededItem = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(itemRes);
                    int remainingToConsume = mat.count();

                    for (int i = 36; i < 40; i++) {
                        if (remainingToConsume <= 0) break;
                        Slot slot = this.slots.get(i);
                        ItemStack stack = slot.getItem();
                        if (stack.is(neededItem)) {
                            int countInSlot = stack.getCount();
                            if (countInSlot >= remainingToConsume) {
                                stack.shrink(remainingToConsume);
                                remainingToConsume = 0;
                            } else {
                                remainingToConsume -= countInSlot;
                                stack.setCount(0);
                            }
                            slot.setChanged();
                        }
                    }
                }
            }
            int newProf = currentSpellLevel + 1;
            status.setSpellLevel(spellId, newProf);
            status.syncAll(player);
            player.getCapability(dev.ken.frieren_spells.api.caps.spell.SpellProvider.CAP).ifPresent(cap -> cap.setSpellLevel(spellId, newProf));
            dev.ken.frieren_spells.network.ModNet.syncToClient(player);

            net.minecraft.resources.ResourceLocation advancementId = new net.minecraft.resources.ResourceLocation("frieren_spells", "mage/upgrade_spell");

            net.minecraft.advancements.Advancement advancement = player.server.getAdvancements().getAdvancement(advancementId);
            if (advancement != null) {
                net.minecraft.advancements.AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
                if (!progress.isDone()) {
                    for (String criterion : progress.getRemainingCriteria()) {
                        player.getAdvancements().award(advancement, criterion);
                    }
                }
            }
        });
    }
}