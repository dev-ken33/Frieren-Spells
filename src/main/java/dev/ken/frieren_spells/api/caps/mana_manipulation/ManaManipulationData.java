package dev.ken.frieren_spells.api.caps.mana_manipulation;

import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSyncS2C;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Set;

public class ManaManipulationData {
    // HashSetを使用（順序が重要でない場合）
    private final Set<AbstractManaManipulation> activeManipulations = new HashSet<>();
    private final Set<AbstractManaManipulation> unlockedManipulations = new HashSet<>();
    private AbstractManaManipulation selectedManipulation = null;

    // =====================================================
    // 習得(Unlock)ロジック
    // =====================================================
    public void unlock(AbstractManaManipulation manip) {
        if (manip != null) unlockedManipulations.add(manip);
    }

    public boolean isUnlocked(AbstractManaManipulation manip) {
        return unlockedManipulations.contains(manip);
    }

    public boolean hasAnyUnlocked() {
        return !unlockedManipulations.isEmpty();
    }

    // =====================================================
    // 選択(Cursor)ロジック
    // =====================================================
    public void setManipulation(AbstractManaManipulation manipulation) {
        this.selectedManipulation = manipulation;
    }

    public AbstractManaManipulation getManipulation() {
        // 選択中のものがnullだが、習得済みのものがある場合は自動選択する便利機能
        if (selectedManipulation == null && !unlockedManipulations.isEmpty()) {
            selectedManipulation = unlockedManipulations.iterator().next();
        }
        return selectedManipulation;
    }

    // =====================================================
    // 状態操作ロジック
    // =====================================================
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

        if (changed && entity instanceof Player player) {
            syncToClient(player);
        }
    }

    public void toggleSelected(LivingEntity entity) {
        AbstractManaManipulation current = getManipulation();
        if (current != null) {
            setEffectActive(current, !isManaActive(current), entity);
        }
    }

    public boolean isManaActive(AbstractManaManipulation manipulation) {
        return activeManipulations.contains(manipulation);
    }

    // =====================================================
    // システムロジック (Tick & Stop)
    // =====================================================
    public void stopAll(LivingEntity entity) {
        if (activeManipulations.isEmpty()) return;

        // ★重要: ConcurrentModificationExceptionを防ぐため、コピーを作ってイテレートする
        // onDeactivated の中でリスト操作が行われる可能性を考慮
        Set<AbstractManaManipulation> copy = new HashSet<>(activeManipulations);

        for (AbstractManaManipulation manip : copy) {
            manip.onDeactivated(entity);
        }
        activeManipulations.clear();

        if (entity instanceof Player player) {
            syncToClient(player);
        }
    }

    public void tick(LivingEntity entity) {
        if (activeManipulations.isEmpty()) return;

        // ★重要: tick処理中にマナ切れで stopAll が呼ばれる可能性があるため、
        // コピーに対してイテレートを行うのが安全です。
        Set<AbstractManaManipulation> copy = new HashSet<>(activeManipulations);

        entity.getCapability(StatusProvider.CAP).ifPresent(status -> {
            float totalCost = 0.0f;

            for (AbstractManaManipulation manip : copy) {
                // アクティブな操作が解除されていたらスキップ
                if (!activeManipulations.contains(manip)) continue;

                // Tick処理 (引数の '1' はレベルや増幅率など。必要に応じて調整)
                manip.onTick(entity, 1);
                totalCost += manip.getManaCost(1);
            }

            if (totalCost > 0) {
                status.consumeMana(totalCost);
                // マナ枯渇時の強制解除
                if (status.getMana() <= 0.0f) {
                    stopAll(entity);
                }
            }
        });
    }

    // =====================================================
    // シリアライズ (NBT保存)
    // =====================================================
    public void save(CompoundTag tag) {
        // アクティブリスト
        ListTag activeList = new ListTag();
        for (AbstractManaManipulation manip : activeManipulations) {
            // RegistryからIDを取得 (RegistryObjectを使っている場合は .getId() 等で取得)
            ResourceLocation id = ManipulationRegistry.REGISTRY.get().getKey(manip);
            if (id != null) {
                activeList.add(StringTag.valueOf(id.toString()));
            }
        }
        tag.put("active_manipulations", activeList);

        // アンロックリスト
        ListTag unlockedList = new ListTag();
        for (AbstractManaManipulation manip : unlockedManipulations) {
            ResourceLocation id = ManipulationRegistry.REGISTRY.get().getKey(manip);
            if (id != null) {
                unlockedList.add(StringTag.valueOf(id.toString()));
            }
        }
        tag.put("unlocked_manipulations", unlockedList);

        // 選択中の操作
        if (getManipulation() != null) {
            ResourceLocation selId = ManipulationRegistry.REGISTRY.get().getKey(getManipulation());
            if (selId != null) {
                tag.putString("selected_manipulation", selId.toString());
            }
        }
    }

    public void load(CompoundTag tag) {
        // ロード時は一度クリアする
        activeManipulations.clear();
        unlockedManipulations.clear();
        selectedManipulation = null;

        // アクティブ読み込み
        if (tag.contains("active_manipulations", Tag.TAG_LIST)) {
            ListTag list = tag.getList("active_manipulations", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
                if (id != null) {
                    // ManipulationRegistry.get(id) はIDからインスタンスを引くヘルパーメソッドを想定
                    AbstractManaManipulation manip = ManipulationRegistry.get(id);
                    if (manip != null) activeManipulations.add(manip);
                }
            }
        }

        // アンロック読み込み
        if (tag.contains("unlocked_manipulations", Tag.TAG_LIST)) {
            ListTag list = tag.getList("unlocked_manipulations", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
                if (id != null) {
                    AbstractManaManipulation manip = ManipulationRegistry.get(id);
                    if (manip != null) unlockedManipulations.add(manip);
                }
            }
        }

        // 選択状態読み込み
        if (tag.contains("selected_manipulation", Tag.TAG_STRING)) {
            ResourceLocation selId = ResourceLocation.tryParse(tag.getString("selected_manipulation"));
            if (selId != null) {
                this.selectedManipulation = ManipulationRegistry.get(selId);
            }
        }
    }

    // =====================================================
    // 同期 (Network)
    // =====================================================
    public void syncToClient(Player player) {
        // HUD表示用など、自身のデータを自身に送る
        if (player instanceof ServerPlayer sp) {
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    ManaManipulationSyncS2C.from(
                            this.activeManipulations,
                            this.unlockedManipulations,
                            this.getManipulation()
                    )
            );
        }
    }

    // Getter
    public Set<AbstractManaManipulation> getActiveManipulations() { return activeManipulations; }
    public Set<AbstractManaManipulation> getUnlockedManipulations() { return unlockedManipulations; }
}