package dev.ken.frieren_spells.network;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.msg.attack_pattern.ChangeAttackPatternC2S;
import dev.ken.frieren_spells.network.msg.attack_pattern.SyncAttackPatternIndexS2C;
import dev.ken.frieren_spells.network.msg.job.ChooseJobC2S;
import dev.ken.frieren_spells.network.msg.job.OpenJobSelectorS2C;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSwitchC2S;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSyncS2C;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationToggleC2S;
import dev.ken.frieren_spells.network.msg.race.ChooseRaceC2S;
import dev.ken.frieren_spells.network.msg.race.OpenRaceSelectorS2C;
import dev.ken.frieren_spells.network.msg.spell.*;
import dev.ken.frieren_spells.network.msg.status.SyncStatusS2C;
import dev.ken.frieren_spells.network.msg.status.UpdateStatusC2S;
import dev.ken.frieren_spells.network.msg.wheel.SelectActiveSpellC2S;
import dev.ken.frieren_spells.network.msg.wheel.SyncActiveSlotS2C;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNet {
    private static final String PROTO = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Main.id("main"),
            () -> PROTO, PROTO::equals, PROTO::equals
    );

    public static void register() { init(); }

    private static int id = 0;
    public static void init() {
        CHANNEL.messageBuilder(OpenRaceSelectorS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenRaceSelectorS2C::encode)
                .decoder(OpenRaceSelectorS2C::decode)
                .consumerMainThread(OpenRaceSelectorS2C::handle)
                .add();
        CHANNEL.messageBuilder(ChooseRaceC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChooseRaceC2S::encode)
                .decoder(ChooseRaceC2S::decode)
                .consumerMainThread(ChooseRaceC2S::handle)
                .add();
        CHANNEL.messageBuilder(SelectActiveSpellC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SelectActiveSpellC2S::encode)
                .decoder(SelectActiveSpellC2S::decode)
                .consumerMainThread(SelectActiveSpellC2S::handle)
                .add();
        CHANNEL.messageBuilder(SyncActiveSlotS2C.class, id++ , NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncActiveSlotS2C::encode)
                .decoder(SyncActiveSlotS2C::decode)
                .consumerMainThread(SyncActiveSlotS2C::handle)
                .add();
        CHANNEL.messageBuilder(AssignSpellC2S.class, id++ , NetworkDirection.PLAY_TO_SERVER)
                .encoder(AssignSpellC2S::encode)
                .decoder(AssignSpellC2S::decode)
                .consumerMainThread(AssignSpellC2S::handle)
                .add();
        CHANNEL.messageBuilder(SyncSpellDataS2C.class, id++ , NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncSpellDataS2C::encode)
                .decoder(SyncSpellDataS2C::decode)
                .consumerMainThread(SyncSpellDataS2C::handle)
                .add();
        CHANNEL.messageBuilder(RequestSpellDataC2S.class, id++ , NetworkDirection.PLAY_TO_SERVER)
                .encoder(RequestSpellDataC2S::encode)
                .decoder(RequestSpellDataC2S::decode)
                .consumerMainThread(RequestSpellDataC2S::handle)
                .add();
        CHANNEL.messageBuilder(CastSupportMagicC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CastSupportMagicC2S::encode)
                .decoder(CastSupportMagicC2S::decode)
                .consumerMainThread(CastSupportMagicC2S::handle)
                .add();
        CHANNEL.messageBuilder(SyncSpellStateS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncSpellStateS2C::encode)
                .decoder(SyncSpellStateS2C::decode)
                .consumerMainThread(SyncSpellStateS2C::handle)
                .add();
        CHANNEL.messageBuilder(StartCastC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StartCastC2S::encode)
                .decoder(StartCastC2S::decode)
                .consumerMainThread(StartCastC2S::handle)
                .add();

        CHANNEL.messageBuilder(CancelCastC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CancelCastC2S::encode)
                .decoder(CancelCastC2S::decode)
                .consumerMainThread(CancelCastC2S::handle)
                .add();
        CHANNEL.messageBuilder(ReleaseCastC2S.class,id++,NetworkDirection.PLAY_TO_SERVER)
                .encoder(ReleaseCastC2S::encode)
                .decoder(ReleaseCastC2S::decode)
                .consumerMainThread(ReleaseCastC2S::handle)
                .add();
        CHANNEL.messageBuilder(ChangeAttackPatternC2S.class,id++,NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChangeAttackPatternC2S::encode)
                .decoder(ChangeAttackPatternC2S::decode)
                .consumerMainThread(ChangeAttackPatternC2S::handle)
                .add();
        CHANNEL.messageBuilder(
                        SyncAttackPatternIndexS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncAttackPatternIndexS2C::encode)
                .decoder(SyncAttackPatternIndexS2C::decode)
                .consumerMainThread(SyncAttackPatternIndexS2C::handle)
                .add();
        CHANNEL.messageBuilder(
                        SupportSpellStateC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SupportSpellStateC2S::encode)
                .decoder(SupportSpellStateC2S::decode)
                .consumerMainThread(SupportSpellStateC2S::handle)
                .add();
        CHANNEL.messageBuilder(
                        SyncActiveSpellsS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncActiveSpellsS2C::encode)
                .decoder(SyncActiveSpellsS2C::decode)
                .consumerMainThread(SyncActiveSpellsS2C::handle)
                .add();
        CHANNEL.registerMessage(id++,
                SyncBurstStateS2C.class,
                SyncBurstStateS2C::encode,
                SyncBurstStateS2C::decode,
                SyncBurstStateS2C::handle
        );
        CHANNEL.messageBuilder(
                        ManaManipulationToggleC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ManaManipulationToggleC2S::encode)
                .decoder(ManaManipulationToggleC2S::decode)
                .consumerMainThread(ManaManipulationToggleC2S::handle)
                .add();
        CHANNEL.messageBuilder(ManaManipulationSwitchC2S.class,id++,NetworkDirection.PLAY_TO_SERVER)
                .encoder(ManaManipulationSwitchC2S::encode)
                .decoder(ManaManipulationSwitchC2S::decode)
                .consumerMainThread(ManaManipulationSwitchC2S::handle)
                .add();
        CHANNEL.messageBuilder(
                        ManaManipulationSyncS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ManaManipulationSyncS2C::encode)
                .decoder(ManaManipulationSyncS2C::decode)
                .consumerMainThread(ManaManipulationSyncS2C::handle)
                .add();
        CHANNEL.messageBuilder(SyncStatusS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStatusS2C::encode)
                .decoder(SyncStatusS2C::decode)
                .consumerMainThread(SyncStatusS2C::handle)
                .add();
        CHANNEL.messageBuilder(UpdateStatusC2S.class,id++,NetworkDirection.PLAY_TO_SERVER)
                .encoder(UpdateStatusC2S::encode)
                .decoder(UpdateStatusC2S::decode)
                .consumerMainThread(UpdateStatusC2S::handle)
                .add();
        CHANNEL.messageBuilder(ChooseJobC2S.class,id++,NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChooseJobC2S::encode)
                .decoder(ChooseJobC2S::decode)
                .consumerMainThread(ChooseJobC2S::handle)
                .add();
        CHANNEL.messageBuilder(OpenJobSelectorS2C.class,id++,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenJobSelectorS2C::encode)
                .decoder(OpenJobSelectorS2C::decode)
                .consumerMainThread(OpenJobSelectorS2C::handle)
                .add();



    }
}
