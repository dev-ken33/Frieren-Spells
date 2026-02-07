package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.client.gui.InfoMainScreen;
import dev.ken.frieren_spells.client.gui.SpellIcon;
import dev.ken.frieren_spells.client.gui.SpellWheelScreen;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.attack_pattern.SyncAttackPatternIndexS2C;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSyncS2C;
import dev.ken.frieren_spells.network.msg.race.OpenRaceSelectorS2C;
import dev.ken.frieren_spells.network.msg.spell.SyncSpellDataS2C;
import dev.ken.frieren_spells.network.msg.status.SyncStatusS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CommonEvent {

    @SubscribeEvent
    public static void onAttachCaps(AttachCapabilitiesEvent<Entity> e) {
        if (e.getObject() instanceof LivingEntity) {
            e.addCapability(StatusProvider.KEY, new StatusProvider());
        }
        if (e.getObject() instanceof Player) {
            e.addCapability(SpellProvider.KEY, new SpellProvider());
            e.addCapability(ManaManipulationProvider.KEY, new ManaManipulationProvider());
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        if (e.getEntity().level().isClientSide) return;

        e.getOriginal().reviveCaps();

        // 1. ステータス一括コピー
        e.getOriginal().getCapability(StatusProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(StatusProvider.CAP).ifPresent(newCap -> {
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                    if (e.isWasDeath()){
                        newCap.setMana(0);
                    }
                })
        );

        // 2. 魔法データのコピー
        e.getOriginal().getCapability(SpellProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(SpellProvider.CAP).ifPresent(newCap -> {
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                }));

        // 3. 魔力操作のコピー
        e.getOriginal().getCapability(ManaManipulationProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(ManaManipulationProvider.CAP).ifPresent(newCap -> {
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                    if (e.isWasDeath()) {
                        newCap.setActive(false, e.getEntity());
                    }
                })
        );

        if (e.getEntity() instanceof ServerPlayer sp) {
            syncAll(sp, sp);
        }
        e.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;

        syncAll(sp, sp);

        sp.getCapability(StatusProvider.CAP).ifPresent(cap -> {
            if (!cap.hasChosen()) {
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), OpenRaceSelectorS2C.INSTANCE);
            }
        });
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) syncAll(sp, sp);
    }

    @SubscribeEvent
    public static void onChangedDim(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) syncAll(sp, sp);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.side.isClient() || e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer sp)) return;

        sp.getCapability(StatusProvider.CAP).ifPresent(status -> {
            status.regenOnce();

            sp.getCapability(ManaManipulationProvider.CAP).ifPresent(manip -> {
                manip.tick(sp);

                if (manip.isActive() && manip.getManipulation() != null) {
                    float costPerTick = manip.getManipulation().getManaCost(1);
                    if (costPerTick > 0) {
                        if (status.getMana() < costPerTick) {
                            manip.setActive(false, sp);
                            syncAll(sp, sp);
                            sp.displayClientMessage(Component.translatable("message.frieren_spells.mana_depleted").withStyle(net.minecraft.ChatFormatting.RED), true);
                        } else {
                            status.consumeMana(costPerTick);
                        }
                    }
                }
            });

            if (sp.level().getGameTime() % 20L == 0L) {
                syncStatusOnly(sp, sp);
            }
        });
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        while (ModKeys.OPEN_INFO.consumeClick()) {
            if (mc.screen instanceof InfoMainScreen) {
                mc.setScreen(null);
            } else if (mc.screen == null) {
                InfoMainScreen.open();
            }
        }
        boolean down = ModKeys.SPELL_WHEEL.isDown();
        if (down && !(mc.screen instanceof SpellWheelScreen)) {
            mc.player.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                mc.setScreen(new SpellWheelScreen(cap, SpellIcon::of));
            });
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        var world = event.getLevel();
        var player = event.getEntity();
        var stack = event.getItemStack();

        if (!world.isClientSide() && stack.is(net.minecraft.world.item.Items.STICK)) {
            player.getCapability(ManaManipulationProvider.CAP).ifPresent(data -> {
                var registry = ManipulationRegistry.REGISTRY.get();
                if (registry == null) return;

                if (data.getManipulation() == null) {
                    var list = new ArrayList<>(registry.getValues());
                    if (!list.isEmpty()) {
                        data.setManipulation(list.get(0));
                        player.sendSystemMessage(Component.literal("§d魔力操作の才能に目覚めました！"));
                        if (player instanceof ServerPlayer sp) syncAll(sp, sp);
                    }
                }
            });
        }
    }

    // --- 同期ヘルパー ---

    private static void syncAll(ServerPlayer receiver, LivingEntity target) {
        syncStatusOnly(receiver, target);

        if (receiver == target) {
            target.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                        new SyncSpellDataS2C(cap.getLearnedSpells(), cap.getSelectedSpells(), cap.getCurrentSlot()));

                ResourceLocation selected = cap.getSelectedSpell(cap.getCurrentSlot());
                if (selected != null) {
                    ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                            new SyncAttackPatternIndexS2C(selected, cap.getAttackPatternIndex(selected)));
                }
            });

            // 魔力操作同期（nullチェックを強化）
            target.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
                // コンストラクタ側で null 判定を処理するため、そのまま渡してOK
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                        new ManaManipulationSyncS2C(cap.isActive(), cap.getManipulation()));
            });
        }
    }

    private static void syncStatusOnly(ServerPlayer receiver, LivingEntity target) {
        target.getCapability(StatusProvider.CAP).ifPresent(cap -> {
            var tag = new CompoundTag();
            cap.save(tag);
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                    new SyncStatusS2C(target.getId(), tag));
        });
    }
}