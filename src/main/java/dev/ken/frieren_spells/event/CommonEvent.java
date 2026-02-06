package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.mage_level.MageLevelProvider;
import dev.ken.frieren_spells.api.caps.mana.ManaProvider;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.api.spell.SpellProvider;
import dev.ken.frieren_spells.client.gui.InfoMainScreen;
import dev.ken.frieren_spells.client.gui.SpellIcon;
import dev.ken.frieren_spells.client.gui.SpellWheelScreen;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.api.caps.race.RaceProvider;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.msg.attack_pattern.SyncAttackPatternIndexS2C;
import dev.ken.frieren_spells.network.msg.mage_level.SyncMageLevelS2C;
import dev.ken.frieren_spells.network.msg.mana.SyncManaS2C;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSyncC2S;
import dev.ken.frieren_spells.network.msg.mana_manipulation.ManaManipulationSyncS2C;
import dev.ken.frieren_spells.network.msg.race.OpenRaceSelectorS2C;
import dev.ken.frieren_spells.network.msg.race.SyncRaceS2C;
import dev.ken.frieren_spells.network.msg.spell.SyncSpellDataS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Objects;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CommonEvent {

    @SubscribeEvent
    public static void onAttachCaps(AttachCapabilitiesEvent<Entity> e) {
        if (e.getObject() instanceof Player) {
            e.addCapability(RaceProvider.KEY, new RaceProvider());
            e.addCapability(ManaProvider.KEY, new ManaProvider());
            e.addCapability(MageLevelProvider.KEY, new MageLevelProvider());
            e.addCapability(SpellProvider.KEY, new SpellProvider());
            e.addCapability(ManaManipulationProvider.KEY, new ManaManipulationProvider());
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {

        if (e.getEntity().level().isClientSide) return;

        e.getOriginal().reviveCaps();
        e.getOriginal().getCapability(RaceProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(RaceProvider.CAP).ifPresent(newCap -> {
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                })
        );
        e.getOriginal().getCapability(ManaProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(ManaProvider.CAP).ifPresent(newCap -> {
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                    if (e.isWasDeath()){
                        newCap.setMana(0);
                    }
                })
        );
        e.getOriginal().getCapability(MageLevelProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(MageLevelProvider.CAP).ifPresent(newCap -> {
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
        }));
        e.getOriginal().getCapability(SpellProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(SpellProvider.CAP).ifPresent(newCap -> {
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                }));
        if (e.getEntity() instanceof ServerPlayer sp) {
            Objects.requireNonNull(sp.getServer()).execute(() -> syncSpellsTo(sp));
        }
        e.getOriginal().getCapability(ManaManipulationProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(ManaManipulationProvider.CAP).ifPresent(newCap -> {
                    var tag = new CompoundTag();
                    oldCap.save(tag); // もし save メソッド名が serializeNBT ならそれに合わせてください
                    newCap.load(tag); // もし load メソッド名が deserializeNBT ならそれに合わせてください

                    // 死亡時は強制的にOFFにするなら（マナが0になる設定に合わせて）
                    if (e.isWasDeath()) {
                        newCap.setActive(false, e.getEntity());
                    }
                })
        );

        e.getOriginal().invalidateCaps();
    }


    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        sp.getCapability(RaceProvider.CAP).ifPresent(cap -> {
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new SyncRaceS2C(cap.getRace().getId(), cap.hasChosen()));
            if (!cap.hasChosen()) {
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        OpenRaceSelectorS2C.INSTANCE);
            }
        });
        sp.getCapability(ManaProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncManaS2C(cap.getMana(), cap.getMaxMana(), cap.getManaRegenPerTick())));
        sp.getCapability(MageLevelProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncMageLevelS2C(cap.getLevel(), cap.getMaxLevel(), cap.getExp())));
        sp.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            int slot = cap.getCurrentSlot();
            ResourceLocation spellId = cap.getSelectedSpell(slot);
            if (spellId == null) return;

            int idx = cap.getAttackPatternIndex(spellId);

            ModNet.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> sp),
                    new SyncAttackPatternIndexS2C(spellId, idx)
            );
        });
        sp.getCapability(ManaManipulationProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new ManaManipulationSyncS2C(cap.isActive(), cap.getManipulation()))
        );
        Objects.requireNonNull(sp.getServer()).execute(() -> syncSpellsTo(sp));
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        sp.getCapability(RaceProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncRaceS2C(cap.getRace().getId(), cap.hasChosen()))
        );
        sp.getCapability(ManaProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncManaS2C(cap.getMana(), cap.getMaxMana(), cap.getManaRegenPerTick())));
        sp.getCapability(MageLevelProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncMageLevelS2C(cap.getLevel(), cap.getMaxLevel(), cap.getExp())));
        Objects.requireNonNull(sp.getServer()).execute(() -> syncSpellsTo(sp));
    }

    @SubscribeEvent
    public static void onChangedDim(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        sp.getCapability(RaceProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncRaceS2C(cap.getRace().getId(), cap.hasChosen()))
        );
        sp.getCapability(ManaProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncManaS2C(cap.getMana(), cap.getMaxMana(), cap.getManaRegenPerTick())));
        sp.getCapability(MageLevelProvider.CAP).ifPresent(cap ->
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new SyncMageLevelS2C(cap.getLevel(), cap.getMaxLevel(), cap.getExp())));
        Objects.requireNonNull(sp.getServer()).execute(() -> syncSpellsTo(sp));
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
                // iconOf は先のヘルパを渡す
                mc.setScreen(new SpellWheelScreen(cap, SpellIcon::of));
            });
        }

    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        var world = event.getLevel();
        var player = event.getEntity();
        var stack = event.getItemStack();

        // サーバー側で、かつ棒を持っている場合のみ処理
        if (!world.isClientSide() && stack.is(net.minecraft.world.item.Items.STICK)) {
            player.getCapability(ManaManipulationProvider.CAP).ifPresent(data -> {
                // 修正: REGISTRY.get() が null かもしれないのでガードを入れる
                var registry = ManipulationRegistry.REGISTRY.get();
                if (registry == null) {
                    Main.LOGGER.warning("Manipulation Registry is NOT ready yet!");
                    return;
                }

                if (data.getManipulation() == null) {
                    // getValues() を呼ぶ前に registry 自体が null でないことを確認済み
                    var list = new ArrayList<>(registry.getValues());
                    if (!list.isEmpty()) {
                        data.setManipulation(list.get(0));
                        player.sendSystemMessage(Component.literal("§d魔力操作の才能に目覚めました！"));

                        if (player instanceof ServerPlayer serverPlayer) {
                            // ここでも Registry から ID を安全に取得
                            ResourceLocation id = registry.getKey(data.getManipulation());
                            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                                    new ManaManipulationSyncS2C(data.isActive(), id != null ? id : Main.id("empty")));
                        }
                    }
                }
            });
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.side.isClient() || e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer sp)) return;

        sp.getCapability(ManaProvider.CAP).ifPresent(cap -> {
            boolean changed = cap.regenOnce(); // 内部で float 加算される

            long t = sp.level().getGameTime();
            if (changed || (t % 20L) == 0L) {
                ModNet.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> sp),
                        // ここで float (float, float, float) として送れるようになります
                        new SyncManaS2C(cap.getMana(), cap.getMaxMana(), cap.getManaRegenPerTick())
                );
            }
        });
        sp.getCapability(MageLevelProvider.CAP).ifPresent(cap -> {
            int beforeLevel = cap.getLevel();
            int beforeExp   = cap.getExp();

            // cap.addExp(1);

            boolean changed = (cap.getLevel() != beforeLevel) || (cap.getExp() != beforeExp);

            long t = sp.level().getGameTime();
            if (changed || (t % 20L) == 0L) { // 変化時 or 1秒ごとに同期
                ModNet.CHANNEL.send(
                        net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp),
                        new SyncMageLevelS2C(cap.getLevel(), cap.getMaxLevel(), cap.getExp())
                );
            }
        });
        sp.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> {
            // まずはCapability側のtick（魔力感知などのロジック）を実行
            cap.tick(sp);

            if (cap.isActive()) {
                // マナのCapabilityを取得して消費チェック
                sp.getCapability(ManaProvider.CAP).ifPresent(mana -> {
                    // 消費量 (例: 1秒で5マナ消費 = 1tickで0.25)
                    // mana.consume(0.25f) のようなメソッドがある場合
                    float costPerTick = 0.25f;

                    if (mana.getMana() < costPerTick) {
                        // マナ不足なら強制OFF
                        cap.setActive(false, sp);

                        // クライアントへ同期
                        ResourceLocation id = ManipulationRegistry.REGISTRY.get().getKey(cap.getManipulation());
                        ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                                new ManaManipulationSyncS2C(false, id != null ? id : Main.id("empty")));

                        sp.displayClientMessage(Component.translatable("message.frieren_spells.mana_depleted").withStyle(net.minecraft.ChatFormatting.RED), true);
                    } else {
                        // マナを減らす (既存のManaProviderに減少メソッドが必要)
                        mana.setMana((int) (mana.getMana() - costPerTick));
                    }
                });
            }
        });
    }


    private static void syncSpellsTo(ServerPlayer sp) {
        sp.getCapability(SpellProvider.CAP).ifPresent(cap -> {
            var learned = cap.getLearnedSpells();
            ResourceLocation[] sel = cap.getSelectedSpells(); // ★ここで丸ごと取れる
            int cur = cap.getCurrentSlot();
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new SyncSpellDataS2C(learned, sel, cur));
        });
    }

}
