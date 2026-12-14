package dev.ken.frieren_spells.block.entity;

import dev.ken.frieren_spells.block.ModBlocks;
import dev.ken.frieren_spells.client.gui.menu.ResearchingTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

// ★BlockEntity を継承し、GUI の MenuProvider を実装
public class ResearchingTableBlockEntity extends BlockEntity implements MenuProvider {

    // --- アイテムスロット（インベントリ）の定義 ---

    private final ItemStackHandler itemHandler = new ItemStackHandler(4) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    // ★外部（Menu など）から安全にアクセスするための LazyOptional
    private LazyOptional<IItemHandler> lazyItemHandler = LazyOptional.empty();

    // --- コンストラクタ ---

    // ★ModBlockEntities.RESEARCHING_TABLE.get() のような RegistryObject から呼ばれるコンストラクタ
    public ResearchingTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESEARCHING_TABLE.get(), pos, state);
    }

    // --- NBT（セーブデータ）の読み書き ---

    // ★世界がロードされた時にセーブデータを読み込む
    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // NBTからアイテムデータを復元
        itemHandler.deserializeNBT(tag.getCompound("inventory"));
    }

    // ★世界がセーブされる時にデータをNBTに書き込む
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        // アイテムデータをNBTにシリアライズ
        tag.put("inventory", itemHandler.serializeNBT());
    }

    // --- MenuProvider の実装（GUI の定義） ---

    // ★UI のタイトルを定義（manusのデザインにある「Magic Research Table」など）
    @Override
    public Component getDisplayName() {
        // TODO: 翻訳ファイル（en_us.json など）に "block.frieren_spells.container" のキーを追加してください。
        return Component.translatable("block.frieren_spells.researching_table");
    }

    // ★サーバー側で、この BlockEntity に対応する Menu (Container) を作成する
    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        // ★TODO: 後でここで Menu (Container) を作成する。
        //   まだ ResearchingTableMenu クラスを作っていないため、エラーになります。
        return new ResearchingTableMenu(id, inventory, this);
    }

    // --- Forge の Capability システムの実装（アイテム出し入れの許可） ---

    // ★ホッパーなどがアイテムを出し入れできるかどうかの判定。
    //    ForgeCapabilities.ITEM_HANDLER（アイテムハンドラー）を指定されたら、LazyOptional を返す。
    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return lazyItemHandler.cast();
        }
        return super.getCapability(cap, side);
    }

    // --- ライフサイクル ---

    // ★BlockEntity が世界に読み込まれた時に Capability を初期化
    @Override
    public void onLoad() {
        super.onLoad();
        lazyItemHandler = LazyOptional.of(() -> itemHandler); // LazyOptionalにアイテムハンドラーをセット
    }

    // ★BlockEntity が破棄（ブロック破壊）された時に Capability を破棄
    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyItemHandler.invalidate(); // LazyOptionalを破棄
    }
}