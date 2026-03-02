package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.common.command.MageLevelCommand;
import dev.ken.frieren_spells.common.command.ManaCommand;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModCommands {

    @SubscribeEvent
    public static void onCommandsRegister(RegisterCommandsEvent event) {
        // ここで自作コマンドを登録する！
        ManaCommand.register(event.getDispatcher());
        MageLevelCommand.register(event.getDispatcher());
    }
}