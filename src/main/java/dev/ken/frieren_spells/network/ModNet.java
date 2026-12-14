package dev.ken.frieren_spells.network;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.msg.attack_pattern.*;
import dev.ken.frieren_spells.network.msg.data.SyncSpellUpgradeDataS2C;
import dev.ken.frieren_spells.network.msg.job.*;
import dev.ken.frieren_spells.network.msg.mana_manipulation.*;
import dev.ken.frieren_spells.network.msg.race.*;
import dev.ken.frieren_spells.network.msg.spell.*;
import dev.ken.frieren_spells.network.msg.status.*;
import dev.ken.frieren_spells.network.msg.wheel.*;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNet {
    private static final String PROTO = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Main.id("main"),
            () -> PROTO, PROTO::equals, PROTO::equals
    );

    private static int id = 0;

    public static void register() {
        init();
    }

    public static void init() {
        // ==========================================
        // 1. 基本システム (Race / Job)
        // ==========================================
        CHANNEL.messageBuilder(OpenRaceSelectorS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenRaceSelectorS2C::encode).decoder(OpenRaceSelectorS2C::decode).consumerMainThread(OpenRaceSelectorS2C::handle).add();

        CHANNEL.messageBuilder(ChooseRaceC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChooseRaceC2S::encode).decoder(ChooseRaceC2S::decode).consumerMainThread(ChooseRaceC2S::handle).add();

        CHANNEL.messageBuilder(OpenJobSelectorS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenJobSelectorS2C::encode).decoder(OpenJobSelectorS2C::decode).consumerMainThread(OpenJobSelectorS2C::handle).add();

        CHANNEL.messageBuilder(ChooseJobC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChooseJobC2S::encode).decoder(ChooseJobC2S::decode).consumerMainThread(ChooseJobC2S::handle).add();

        // ==========================================
        // 2. ステータス (Status / Mana)
        // ==========================================
        // 重要: ログイン時にキックされないよう確実に登録
        CHANNEL.messageBuilder(SyncStatusS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStatusS2C::encode).decoder(SyncStatusS2C::decode).consumerMainThread(SyncStatusS2C::handle).add();

        CHANNEL.messageBuilder(UpdateStatusC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UpdateStatusC2S::encode).decoder(UpdateStatusC2S::decode).consumerMainThread(UpdateStatusC2S::handle).add();

        // ==========================================
        // 3. 魔法システム (Casting / Support)
        // ==========================================
        CHANNEL.messageBuilder(StartCastC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StartCastC2S::encode).decoder(StartCastC2S::decode).consumerMainThread(StartCastC2S::handle).add();

        CHANNEL.messageBuilder(CancelCastC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CancelCastC2S::encode).decoder(CancelCastC2S::decode).consumerMainThread(CancelCastC2S::handle).add();

        CHANNEL.messageBuilder(ReleaseCastC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ReleaseCastC2S::encode).decoder(ReleaseCastC2S::decode).consumerMainThread(ReleaseCastC2S::handle).add();

        // ★主力パケット: Vキー/Nキー用
        CHANNEL.messageBuilder(SupportSpellStateC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SupportSpellStateC2S::encode).decoder(SupportSpellStateC2S::decode).consumerMainThread(SupportSpellStateC2S::handle).add();
        CHANNEL.messageBuilder(CastFolkSpellC2S.class,id++,NetworkDirection.PLAY_TO_SERVER)
                        .encoder(CastFolkSpellC2S::encode).decoder(CastFolkSpellC2S::decode).consumerMainThread(CastFolkSpellC2S::handle).add();

        CHANNEL.messageBuilder(SyncActiveSpellsS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncActiveSpellsS2C::encode).decoder(SyncActiveSpellsS2C::decode).consumerMainThread(SyncActiveSpellsS2C::handle).add();

        CHANNEL.messageBuilder(SyncSpellStateS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncSpellStateS2C::encode).decoder(SyncSpellStateS2C::decode).consumerMainThread(SyncSpellStateS2C::handle).add();

        // ==========================================
        // 4. 魔法管理 (Spell Data / Wheel)
        // ==========================================
        CHANNEL.messageBuilder(RequestSpellDataC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RequestSpellDataC2S::encode).decoder(RequestSpellDataC2S::decode).consumerMainThread(RequestSpellDataC2S::handle).add();

        CHANNEL.messageBuilder(SyncSpellDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncSpellDataS2C::encode).decoder(SyncSpellDataS2C::decode).consumerMainThread(SyncSpellDataS2C::handle).add();

        CHANNEL.messageBuilder(AssignSpellC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AssignSpellC2S::encode).decoder(AssignSpellC2S::decode).consumerMainThread(AssignSpellC2S::handle).add();

        CHANNEL.messageBuilder(SelectActiveSpellC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SelectActiveSpellC2S::encode).decoder(SelectActiveSpellC2S::decode).consumerMainThread(SelectActiveSpellC2S::handle).add();

        CHANNEL.messageBuilder(SyncActiveSlotS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncActiveSlotS2C::encode).decoder(SyncActiveSlotS2C::decode).consumerMainThread(SyncActiveSlotS2C::handle).add();

        // ==========================================
        // 5. 攻撃パターン (Attack Patterns)
        // ==========================================
        CHANNEL.messageBuilder(ChangeAttackPatternC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChangeAttackPatternC2S::encode).decoder(ChangeAttackPatternC2S::decode).consumerMainThread(ChangeAttackPatternC2S::handle).add();

        CHANNEL.messageBuilder(SyncAttackPatternIndexS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncAttackPatternIndexS2C::encode).decoder(SyncAttackPatternIndexS2C::decode).consumerMainThread(SyncAttackPatternIndexS2C::handle).add();

        // ==========================================
        // 6. 魔力操作 (Mana Manipulation)
        // ==========================================
        CHANNEL.messageBuilder(ManaManipulationToggleC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ManaManipulationToggleC2S::encode).decoder(ManaManipulationToggleC2S::decode).consumerMainThread(ManaManipulationToggleC2S::handle).add();

        CHANNEL.messageBuilder(ManaManipulationSwitchC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ManaManipulationSwitchC2S::encode).decoder(ManaManipulationSwitchC2S::decode).consumerMainThread(ManaManipulationSwitchC2S::handle).add();

        CHANNEL.messageBuilder(ManaManipulationSyncS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ManaManipulationSyncS2C::encode).decoder(ManaManipulationSyncS2C::decode).consumerMainThread(ManaManipulationSyncS2C::handle).add();

        CHANNEL.messageBuilder(UnlockManipulationC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UnlockManipulationC2S::encode).decoder(UnlockManipulationC2S::decode).consumerMainThread(UnlockManipulationC2S::handle).add();


        // ==========================================
        // 7. 特殊効果
        // ==========================================
        CHANNEL.registerMessage(id++, SyncBurstStateS2C.class,
                SyncBurstStateS2C::encode, SyncBurstStateS2C::decode, SyncBurstStateS2C::handle);

        // ==========================================
        // 8. データ同期 (Data Sync)
        // ==========================================
        CHANNEL.messageBuilder(SyncSpellUpgradeDataS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncSpellUpgradeDataS2C::encode).decoder(SyncSpellUpgradeDataS2C::decode).consumerMainThread(SyncSpellUpgradeDataS2C::handle).add();

        // ==========================================
        // 9. GUI操作 (GUI Action)
        // ==========================================
        CHANNEL.messageBuilder(UpgradeSpellC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UpgradeSpellC2S::encode).decoder(UpgradeSpellC2S::decode).consumerMainThread(UpgradeSpellC2S::handle).add();
    }

    //ここマジで大事
    public static void syncToClient(net.minecraft.server.level.ServerPlayer player) {
        player.getCapability(SpellProvider.CAP).ifPresent(cap -> {

            // ★追加: パケットで送るための「魔法ID -> パターン番号(Integer)」のマップを新しく作る
            java.util.Map<net.minecraft.resources.ResourceLocation, Integer> patternIndexMap = new java.util.HashMap<>();

            // cap.getAllAttackPatterns() などで取得したマップのキー（魔法ID）を回して、番号だけを抽出する
            for (net.minecraft.resources.ResourceLocation spellId : cap.getAllAttackPatterns().keySet()) {
                // PlayerOverlayの同期処理でも使われていた getAttackPatternIndex メソッドを使って番号を取得
                patternIndexMap.put(spellId, cap.getAttackPatternIndex(spellId));
            }

            // 1. 基本データ（習得魔法、スロット、熟練度、★変換した攻撃パターンなど）を同期
            CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                    new SyncSpellDataS2C(
                            cap.getLearnedSpells(),
                            cap.getSelectedSpells(),
                            cap.getCurrentSlot(),
                            cap.getSpellLevelMap(),
                            patternIndexMap, // ★ここを変換したマップに変える！
                            cap.getCurrentFolkSpell(),
                            cap.getCurrentSupportSpell()
                    )
            );

            // これを送ることで、魔力切れによる「解除」がクライアントに伝わります
            CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player),
                    new SyncActiveSpellsS2C(new java.util.ArrayList<>(cap.getActiveSpells()))
            );
        });
    }


}