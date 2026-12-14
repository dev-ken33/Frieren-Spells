package dev.ken.frieren_spells.api.caps.mana_manipulation;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSyncS2C;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Set;

public class ManaManipulationData {
    private final Set<AbstractManaManipulation> activeManipulations = new HashSet<>();
    private final Set<AbstractManaManipulation> unlockedManipulations = new HashSet<>();
    private AbstractManaManipulation selectedManipulation = null;

    public void unlock(AbstractManaManipulation manip) {
        if (manip != null) unlockedManipulations.add(manip);
    }

    public boolean isUnlocked(AbstractManaManipulation manip) {
        return unlockedManipulations.contains(manip);
    }

    public void setManipulation(AbstractManaManipulation manipulation) {
        this.selectedManipulation = manipulation;
    }

    public AbstractManaManipulation getManipulation() {
        if (selectedManipulation == null && !unlockedManipulations.isEmpty()) {
            selectedManipulation = unlockedManipulations.iterator().next();
        }
        return selectedManipulation;
    }

    public void setEffectActive(AbstractManaManipulation manip, boolean active, LivingEntity entity) {
        if (manip == null || !isUnlocked(manip)) return;

        boolean changed = false;
        if (active) {
            if (activeManipulations.add(manip)) {
                manip.onActivated(entity);
                changed = true;
            }
        } else {
            if (activeManipulations.remove(manip)) {
                manip.onDeactivated(entity);
                changed = true;
            }
        }
        if (changed && entity instanceof Player player) syncToClient(player);
    }

    public void toggleSelected(LivingEntity entity) {
        AbstractManaManipulation current = getManipulation();
        if (current != null) setEffectActive(current, !isManaActive(current), entity);
    }

    public boolean isManaActive(AbstractManaManipulation manipulation) {
        return activeManipulations.contains(manipulation);
    }

    public boolean hasAnyUnlocked() {
        return !unlockedManipulations.isEmpty();
    }

    public void stopAll(LivingEntity entity) {
        if (activeManipulations.isEmpty()) return;
        Set<AbstractManaManipulation> copy = new HashSet<>(activeManipulations);
        for (AbstractManaManipulation manip : copy) {
            manip.onDeactivated(entity);
        }
        activeManipulations.clear();
        if (entity instanceof Player player) syncToClient(player);
    }

    // =========================================================
    // ★ 追加：1秒間あたりの合計マナ消費量を計算するメソッド
    // =========================================================
    public float getTotalActiveCostPerSecond() {
        if (activeManipulations.isEmpty()) return 0.0f;
        float totalCostPerTick = 0.0f;
        for (AbstractManaManipulation manip : activeManipulations) {
            totalCostPerTick += manip.getManaCost(1); // 1Tickあたりのコストを取得
        }
        return totalCostPerTick * 20.0f; // 1秒(20Tick)あたりの消費量に変換して返す
    }

    // =========================================================
    // ★ 変更：マナ消費と強制解除を削除し、ロジック実行のみ残す
    // =========================================================
    public void tick(LivingEntity entity) {
        if (activeManipulations.isEmpty()) return;

        Set<AbstractManaManipulation> copy = new HashSet<>(activeManipulations);
        for (AbstractManaManipulation manip : copy) {
            if (!activeManipulations.contains(manip)) continue;
            // エフェクトなどのロジック実行のみ行う
            manip.onTick(entity, 1);
        }
    }

    // CommonEventから強制解除されたときに呼ばれる用（元handleManaExhaustion）
    public void handleManaExhaustion(LivingEntity entity) {
        stopAll(entity);
        if (entity instanceof Player player) {
            player.displayClientMessage(Component.translatable("msg.frieren_spells.no_mana"), true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    public void save(CompoundTag tag) {
        ListTag activeList = new ListTag();
        for (AbstractManaManipulation manip : activeManipulations) {
            ResourceLocation id = ManipulationRegistry.REGISTRY.get().getKey(manip);
            if (id != null) activeList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("active_manipulations", activeList);

        ListTag unlockedList = new ListTag();
        for (AbstractManaManipulation manip : unlockedManipulations) {
            ResourceLocation id = ManipulationRegistry.REGISTRY.get().getKey(manip);
            if (id != null) unlockedList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("unlocked_manipulations", unlockedList);

        if (getManipulation() != null) {
            ResourceLocation selId = ManipulationRegistry.REGISTRY.get().getKey(getManipulation());
            if (selId != null) tag.putString("selected_manipulation", selId.toString());
        }
    }

    public void load(CompoundTag tag) {
        activeManipulations.clear();
        unlockedManipulations.clear();
        if (tag.contains("active_manipulations", Tag.TAG_LIST)) {
            ListTag list = tag.getList("active_manipulations", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                AbstractManaManipulation manip = ManipulationRegistry.get(ResourceLocation.tryParse(list.getString(i)));
                if (manip != null) activeManipulations.add(manip);
            }
        }
        if (tag.contains("unlocked_manipulations", Tag.TAG_LIST)) {
            ListTag list = tag.getList("unlocked_manipulations", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                AbstractManaManipulation manip = ManipulationRegistry.get(ResourceLocation.tryParse(list.getString(i)));
                if (manip != null) unlockedManipulations.add(manip);
            }
        }
        if (tag.contains("selected_manipulation", Tag.TAG_STRING)) {
            this.selectedManipulation = ManipulationRegistry.get(ResourceLocation.tryParse(tag.getString("selected_manipulation")));
        }
    }

    public void syncToClient(Player player) {
        if (player instanceof ServerPlayer sp) {
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    ManaManipulationSyncS2C.from(this.activeManipulations, this.unlockedManipulations, this.getManipulation()));
        }
    }

    public Set<AbstractManaManipulation> getActiveManipulations() { return activeManipulations; }
    public Set<AbstractManaManipulation> getUnlockedManipulations() { return unlockedManipulations; }
}