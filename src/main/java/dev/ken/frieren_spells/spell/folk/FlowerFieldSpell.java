package dev.ken.frieren_spells.spell.folk;

import dev.ken.frieren_spells.api.spell.AbstractFolkSpell;
import dev.ken.frieren_spells.common.Main;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FlowerFieldSpell extends AbstractFolkSpell {

    // --- 徐々に広がる処理を管理するリスト ---
    private static final List<SpreadTask> ACTIVE_TASKS = new ArrayList<>();

    // 「知っている花」のリスト
    private static final List<Block> KNOWN_FLOWERS = List.of(
            Blocks.CORNFLOWER,    // 青い花（矢車菊）
            Blocks.POPPY,         // ポピー
            Blocks.DANDELION,     // タンポポ
            Blocks.OXEYE_DAISY,   // フランスギク
            Blocks.ALLIUM,        // アリウム
            Blocks.AZURE_BLUET    // ヒナソウ
    );

    public FlowerFieldSpell() {
        super(Main.id("flower_field"), 30);
    }

    @Override
    public boolean isRequiredStaff() {
        return true;
    }

    @Override
    public void onCast(Level level, Player caster) {
        if (level.isClientSide) return;

        // 発動した瞬間に、広がるタスクを登録して終了
        // (中心座標, 最大半径)
        ACTIVE_TASKS.add(new SpreadTask((ServerLevel) level, caster.blockPosition(), 10));

        // 発動音（魔法が始まった合図）
        level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    // ==========================================
    // サーバーの時間が進むごとに呼ばれるイベント
    // ==========================================
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (ACTIVE_TASKS.isEmpty()) return;

        // 進行中のタスクを更新し、終わったものをリストから削除
        Iterator<SpreadTask> iterator = ACTIVE_TASKS.iterator();
        while (iterator.hasNext()) {
            SpreadTask task = iterator.next();
            if (task.tick()) {
                iterator.remove();
            }
        }
    }

    // ==========================================
    // 徐々に広がるアニメーションを管理するクラス
    // ==========================================
    private static class SpreadTask {
        private final ServerLevel level;
        private final BlockPos center;
        private final int maxRadius;
        private int currentRadius = 0;
        private int tickCounter = 0;

        public SpreadTask(ServerLevel level, BlockPos center, int maxRadius) {
            this.level = level;
            this.center = center;
            this.maxRadius = maxRadius;
        }

        /**
         * 毎Tick呼ばれる処理。
         * @return タスクが完了したら true を返す
         */
        public boolean tick() {
            tickCounter++;

            // 2Tickに1ブロック分（1m）広がるスピード感（約1秒で10m到達）
            if (tickCounter % 2 != 0) return false;

            currentRadius++;

            int rSq = currentRadius * currentRadius;
            int rMinus1Sq = (currentRadius - 1) * (currentRadius - 1);

            // 現在の半径の「ドーナツ状の範囲（円周）」だけをスキャン
            for (int x = -currentRadius; x <= currentRadius; x++) {
                for (int z = -currentRadius; z <= currentRadius; z++) {
                    int distSq = x * x + z * z;

                    if (distSq <= rSq && distSq > rMinus1Sq) {
                        // 地面の高さを探す
                        for (int y = -3; y <= 3; y++) {
                            BlockPos targetPos = center.offset(x, y, z);
                            BlockState floorState = level.getBlockState(targetPos.below());

                            if (canSustainFlower(floorState) && level.isEmptyBlock(targetPos)) {

                                // 外側に行くほど少し密度を下げる
                                float density = (float) (1.0 - (Math.sqrt(distSq) / maxRadius));
                                if (level.random.nextFloat() < density + 0.3f) {
                                    placeRandomKnownFlower(level, targetPos);

                                    // お花が咲いた時にキラキラしたパーティクルを出す
                                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                            targetPos.getX() + 0.5, targetPos.getY() + 0.2, targetPos.getZ() + 0.5,
                                            1, 0.2, 0.2, 0.2, 0.0);
                                }
                                break;
                            }
                        }
                    }
                }
            }

            // 広がる先端で草の音をパラパラ鳴らす
            if (currentRadius % 2 == 0) {
                level.playSound(null, center, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.5f, 1.0f + (level.random.nextFloat() * 0.2f));
            }

            // 最大半径に達したら終了
            return currentRadius >= maxRadius;
        }

        private boolean canSustainFlower(BlockState state) {
            return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.PODZOL) || state.is(Blocks.MOSS_BLOCK);
        }

        private void placeRandomKnownFlower(Level level, BlockPos pos) {
            var rand = level.random;
            if (rand.nextFloat() < 0.05f) { // 5%で背の高い花
                DoublePlantBlock.placeAt(level, Blocks.PEONY.defaultBlockState(), pos, 2);
            } else {
                Block flower = KNOWN_FLOWERS.get(rand.nextInt(KNOWN_FLOWERS.size()));
                level.setBlock(pos, flower.defaultBlockState(), 3);
            }
        }
    }
}