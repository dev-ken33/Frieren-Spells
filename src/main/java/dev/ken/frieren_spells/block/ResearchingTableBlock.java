package dev.ken.frieren_spells.block;


import dev.ken.frieren_spells.block.entity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

// ★Block ではなく、BlockEntityを持つための BaseEntityBlock を継承するように変更
public class ResearchingTableBlock extends BaseEntityBlock {

    public ResearchingTableBlock(Properties prop) {
        super(prop);
    }

    // --- BlockEntity の作成 ---

    // ★このブロックに対応する BlockEntity を作成するメソッドを実装
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.RESEARCHING_TABLE.get().create(pos, state);
    }

    // ★BaseEntityBlockを継承した場合、これを MODEL にしないとブロックが見えなくなります
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // --- 右クリック時の処理 ---

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        // ★サーバー側でのみ実行
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MenuProvider menuProvider) {
            // ★TODOで残していた部分。BlockEntity が持つ MenuProvider (GUIの定義) を開く
            // (Forgeでは NetworkHooks を使うのが一般的)
            NetworkHooks.openScreen((ServerPlayer) player, menuProvider, pos);
        } else {
            // エラーハンドリング：BlockEntityが見つからない、またはMenuProviderでない場合
            throw new IllegalStateException("Our Container provider is missing!");
        }

        return InteractionResult.CONSUME;
    }
}