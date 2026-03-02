package dev.ken.frieren_spells.entity.goals;

import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.entity.ai.AbstractMageAI;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public class MageGoal<T extends AbstractMageEntity> extends Goal {

    private final T mob;
    private final AbstractMageAI<T> ai;

    public MageGoal(T mob, AbstractMageAI<T> ai) {
        this.mob = mob;
        this.ai = ai;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        // ターゲットが存在するか判定
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive()) {
            return true;
        }

        // AI側で「防御が必要な脅威（飛来する魔法弾など）」を検知している場合
        // まだ実装していない場合は false を返すようにしておく
        return ai.isUnderImmediateThreat();
    }

    @Override
    public boolean canContinueToUse() {
        // IDLE状態でない（＝何らかの魔法アクションを遂行中）なら、
        // たとえターゲットが死んでもそのパターンの終わりまで継続させる
        return ai.getCurrentState() != AbstractMageAI.MageState.IDLE ||
                (mob.getTarget() != null && mob.getTarget().isAlive());
    }

    @Override
    public void start() {
        // 戦闘開始時にターゲットをAIに教える
        ai.setTarget(mob.getTarget());
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        ai.setTarget(null);
    }

    @Override
    public void tick() {
        // 1. 最新のターゲット状態を同期
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive()) {
            ai.setTarget(target);
        } else {
            ai.setTarget(null);
        }

        // 2. AIのメインロジック（ステート更新・パターン実行）を回す
        ai.tick();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}