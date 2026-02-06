package dev.ken.frieren_spells.entity.goals;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.entity.IMageEntity;
import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * 魔法使いの意思決定（AbstractMageAI）をMinecraftのAIシステムに接続する。
 * 戦闘状態の維持、回避行動、魔法探知による割り込みを管理する。
 */
public class MageGoal<T extends AbstractMageEntity> extends Goal {

    private final T mob;
    private final AbstractMageAI<T> ai;

    public MageGoal(T mob, AbstractMageAI<T> ai) {
        this.mob = mob;
        this.ai = ai;
        // 基本的に「移動」と「注視」をこのGoalが占有する
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /**
     * Goalが開始可能かどうかの判定。
     * ターゲットの存在だけでなく、飛来する魔法への即時反応もカバーする。
     */
    @Override
    public boolean canUse() {
        // 1. ターゲットが存在する（通常戦闘開始）
        if (mob.getTarget() != null) return true;

        // 2. ターゲットがいなくても、魔法探知（魔力感知）で危険を察知した場合
        // ※AI側に外部から呼べる危険検知メソッドを追加した想定
        if (ai.isUnderImmediateThreat()) return true;

        return false;
    }

    /**
     * Goalを継続するかどうかの判定。
     * 魔法使いが「何らかのアクション中」であれば、ターゲットが消えても動作を完結させる。
     */
    @Override
    public boolean canContinueToUse() {
        // IDLE以外の状態（防御、詠唱、回避、硬直）であれば継続
        // これにより「攻撃してターゲットが死んだ直後の位置替え」などが中断されない
        return ai.getCurrentState() != AbstractMageAI.MageState.IDLE || mob.getTarget() != null;
    }

    @Override
    public void start() {
        // 必要なら戦闘開始のSEやパーティクル、魔力放出の演出をここに
    }

    @Override
    public void stop() {
        // 完全にIDLEに戻った時にナビゲーションをリセット
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        // AIのメインロジックを実行
        // ここで AbstractMageAI 内の state が遷移し、移動や攻撃が行われる
        ai.tick();
    }

    /**
     * 魔法使いはコンマ数秒の判断が命（防御魔法の展開など）なので、
     * 毎ティックの更新を必須にする。
     */
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}