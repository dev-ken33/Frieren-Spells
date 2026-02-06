package dev.ken.frieren_spells.api.caps.mana_manipulation;

import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSyncS2C;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

public class ManaManipulationData {
    private AbstractManaManipulation currentManipulation = null;
    private boolean isActive = false;
    private float manaCostBuffer = 0f; // ManaDataのregenBufferと同じ仕組み

    public void setManipulation(AbstractManaManipulation manipulation) {
        this.currentManipulation = manipulation;
    }

    public AbstractManaManipulation getManipulation() {
        return currentManipulation;
    }

    public void setActive(boolean active, Player player) {
        if (this.isActive != active) {
            this.isActive = active;
            if (currentManipulation != null) {
                if (active) currentManipulation.onActivated(player);
                else currentManipulation.onDeactivated(player);
            }
        }
    }

    public boolean isActive() {
        return isActive;
    }

    // ManaData の regenOnce に相当する、マナ消費ロジック
    public void tick(Player player) {
        if (!isActive || currentManipulation == null) return;

        // 1. 各操作の固有処理（魔力感知の範囲計算など）を実行
        currentManipulation.onTick(player, 1);

        // 2. マナ消費量の取得
        float cost = currentManipulation.getManaCost(1);

        // ★ ここがポイント：コストが0なら、消費ロジック自体を通さない
        if (cost <= 0.0f) return;

        // 3. マナ消費が必要な操作（隠蔽など）のみ、ここで直接 float 消費
        player.getCapability(ManaProvider.CAP).ifPresent(mana -> {
            mana.consumeMana(cost);

            // マナが枯渇した時の処理
            if (mana.getMana() <= 0.0f) {
                setActive(false, player);
                // クライアントへ同期（OFFになったことを伝える）
                syncToClient(player);
            }
        });
    }

    public void save(CompoundTag tag) {
        if (currentManipulation != null) {
            ResourceLocation id = ManipulationRegistry.REGISTRY.get().getKey(currentManipulation);
            if (id != null) tag.putString("current_manipulation", id.toString());
        }
        tag.putBoolean("is_active", isActive);
    }

    public void load(CompoundTag tag) {
        if (tag.contains("current_manipulation")) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("current_manipulation"));
            if (id != null) {
                this.currentManipulation = ManipulationRegistry.get(id);
            }
        }
        this.isActive = tag.getBoolean("is_active");
    }
    private void syncToClient(Player player) {
        if (player instanceof ServerPlayer sp) {
            // Registryから現在選択中の操作のIDを取得
            ResourceLocation id = ManipulationRegistry.REGISTRY.get().getKey(this.currentManipulation);

            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new ManaManipulationSyncS2C(
                            this.isActive,
                            id != null ? id : new ResourceLocation("frieren_spells", "empty")
                    )
            );
        }
    }
}