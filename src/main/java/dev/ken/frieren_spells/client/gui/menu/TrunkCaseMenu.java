package dev.ken.frieren_spells.client.gui.menu;

import dev.ken.frieren_spells.item.TrunkCaseItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

public class TrunkCaseMenu extends AbstractContainerMenu {
    private final ItemStack trunkStack;
    private final ItemStackHandler inventory;
    public static final int SLOT_COUNT = 54;

    // --- クライアント側のコンストラクタ ---
    public TrunkCaseMenu(int id, Inventory playerInv, FriendlyByteBuf extraData) {
        this(id, playerInv, getStackFromHand(playerInv.player));
    }

    // プレイヤーがどちらの手にトランクを持っているか判定するメソッド
    private static ItemStack getStackFromHand(Player player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof TrunkCaseItem) return main;
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof TrunkCaseItem) return off;
        return ItemStack.EMPTY;
    }

    // --- メイン（サーバー側）のコンストラクタ ---
    public TrunkCaseMenu(int id, Inventory playerInv, ItemStack trunkStack) {
        super(ModMenuTypes.TRUNK_CASE_MENU.get(), id);
        this.trunkStack = trunkStack;

        // インベントリの初期化
        this.inventory = new ItemStackHandler(SLOT_COUNT) {
            @Override
            protected void onContentsChanged(int slot) {
                // アイテムが動くたびにNBTを更新して保存
                saveInventoryToItem();
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                // トランクの中にトランクを入れられないようにする（無限収納防止）
                return !(stack.getItem() instanceof TrunkCaseItem);
            }
        };

        // NBTからアイテムデータを読み込む
        if (this.trunkStack.hasTag() && this.trunkStack.getTag().contains("Inventory")) {
            this.inventory.deserializeNBT(this.trunkStack.getTag().getCompound("Inventory"));
        }

        // トランクのスロットを追加 (6段)
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new SlotItemHandler(inventory, col + row * 9, 8 + col * 18, 18 + row * 18));
            }
        }

        // プレイヤーインベントリとホットバーを追加
        addPlayerInventory(playerInv);
        addPlayerHotbar(playerInv);
    }

    // --- 補助メソッド ---

    // アイテムへインベントリの内容を保存するメソッド
    private void saveInventoryToItem() {
        if (!this.trunkStack.isEmpty() && this.trunkStack.getItem() instanceof TrunkCaseItem) {
            CompoundTag nbt = this.trunkStack.getOrCreateTag();
            nbt.put("Inventory", this.inventory.serializeNBT());
            // これを呼ぶことで「アイテムのデータが更新された」とシステムに認識させる
            this.trunkStack.setTag(nbt);
        }
    }

    private void addPlayerInventory(Inventory playerInv) {
        // ラージチェスト(54枠)の標準的な開始位置 Y=140
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory playerInv) {
        // ホットバーの開始位置 Y=198
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 198));
        }
    }

    // --- オーバーライドメソッド ---

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();

            if (index < SLOT_COUNT) {
                // トランクからプレイヤーインベントリへ
                if (!this.moveItemStackTo(itemstack1, SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // プレイヤーからトランクへ
                if (!this.moveItemStackTo(itemstack1, 0, SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (itemstack1.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return itemstack;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // 画面を閉じる時にも最終保存をかける（クライアント側では実行しない）
        if (!player.level().isClientSide) {
            saveInventoryToItem();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        // プレイヤーがまだトランクを持っているかチェックする
        // NBTが更新されると参照(==)がズレる可能性があるため、アイテムの種類で判定
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return main.getItem() instanceof TrunkCaseItem || off.getItem() instanceof TrunkCaseItem;
    }
}