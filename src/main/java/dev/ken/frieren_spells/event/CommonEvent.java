package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationData;
import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.spell.ISpellData;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.IStatusData;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.api.manager.SpellCastController;
import dev.ken.frieren_spells.api.manager.SpellManager;
import dev.ken.frieren_spells.client.gui.InfoMainScreen;
import dev.ken.frieren_spells.client.gui.SpellIcon;
import dev.ken.frieren_spells.client.gui.SpellWheelScreen;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.race.OpenRaceSelectorS2C;
import dev.ken.frieren_spells.network.msg.status.SyncStatusS2C;
import dev.ken.frieren_spells.util.StatusAttributeApplier;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CommonEvent {

    @SubscribeEvent
    public static void onAttachCaps(AttachCapabilitiesEvent<Entity> event) {
        Entity entity = event.getObject();
        if (entity instanceof Player || entity instanceof AbstractMageEntity) {
            event.addCapability(Main.id("status"), new StatusProvider());
            event.addCapability(Main.id("spell"), new SpellProvider());
            event.addCapability(Main.id("mana_manipulation"), new ManaManipulationProvider());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.side.isClient() || e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer sp)) return;

        // 1. 生存チェック
        if (!sp.isAlive()) {
            sp.getCapability(SpellProvider.CAP).ifPresent(cap -> cap.stopAllActiveSpells(sp));
            sp.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> cap.stopAll(sp));
            return;
        }

        // 2. 魔法システムの基本進行（クールダウンと詠唱）
        SpellManager.tickCooldowns(sp);
        SpellCastController.tick(sp);

        sp.getCapability(StatusProvider.CAP).ifPresent(status -> {
            JobType job = status.getJobClass();
            if (job == JobType.NONE) return;

            // 3. マナの維持コスト（アクティブ魔法等）を計算
            float activeCostPerSec = getActiveCostPerSec(sp);

            // ★修正：マナの自然回復（引数なしで呼ぶのが正解になりました）
            status.tickNetManaRegen();

            // 維持コストがある場合はここで消費（1tick = 1/20秒）
            if (activeCostPerSec > 0) {
                status.consumeMana(activeCostPerSec / 20.0f);
            }

            // 4. マナ切れ (0以下) 時の強制解除
            if (status.getMana() <= 0) {
                status.setMana(0);
                sp.getCapability(SpellProvider.CAP).ifPresent(cap -> cap.handleExhaustion(sp));
                sp.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> cap.handleManaExhaustion(sp));
            }

            // 5. ★同期ロジック：回復・減少にかかわらず変化がある時は 5tick 毎に同期
            // EffectiveStatusから最大マナと基本回復量を取得するように変更！
            float netRegenPerSec = status.getEffectiveStatus().getManaRegen() - activeCostPerSec;
            boolean isManaChanging = Math.abs(netRegenPerSec) > 0.01f || status.getMana() < status.getEffectiveStatus().getMaxMana();

            if (isManaChanging) {
                if (sp.level().getGameTime() % 5L == 0L) {
                    syncStatusOnly(sp, sp);
                }
            } else if (sp.level().getGameTime() % 20L == 0L) {
                syncStatusOnly(sp, sp);
            }

            // 6. 各機能の論理実行
            sp.getCapability(SpellProvider.CAP).ifPresent(cap -> cap.tick(sp));
            sp.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> cap.tick(sp));
        });
    }

    // ★修正：ベース回復量はStatus内で処理されるため、ここでは「維持コスト」だけを計算するメソッドに変更
    private static float getActiveCostPerSec(ServerPlayer sp) {
        float activeCostPerSec = 0f;

        activeCostPerSec += sp.getCapability(ManaManipulationProvider.CAP)
                .map(ManaManipulationData::getTotalActiveCostPerSecond)
                .orElse(0f);

        activeCostPerSec += sp.getCapability(SpellProvider.CAP)
                .map(ISpellData::getTotalActiveCostPerSecond)
                .orElse(0f);

        return activeCostPerSec;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // ★クライアント側でのマナ予測更新を実行
        ClientStatus.tick();

        JobType job = ClientStatus.job();
        if (job != JobType.MAGE && job != JobType.PRIEST) return;

        while (ModKeys.OPEN_INFO.consumeClick()) {
            if (mc.screen == null) InfoMainScreen.open();
            else if (mc.screen instanceof InfoMainScreen) mc.setScreen(null);
        }

        boolean wheelDown = ModKeys.SPELL_WHEEL.isDown();
        if (wheelDown && mc.screen == null) {
            mc.player.getCapability(SpellProvider.CAP).ifPresent(cap ->
                    mc.setScreen(new SpellWheelScreen(cap, SpellIcon::of))
            );
        }
    }

    // --- 同期・クローン処理等 ---

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        if (e.isWasDeath()) e.getOriginal().reviveCaps();
        copyCap(e.getOriginal(), e.getEntity(), StatusProvider.CAP);
        copyCap(e.getOriginal(), e.getEntity(), SpellProvider.CAP);
        copyCap(e.getOriginal(), e.getEntity(), ManaManipulationProvider.CAP);
        e.getOriginal().invalidateCaps();
    }

    private static <T> void copyCap(Player oldP, Player newP, net.minecraftforge.common.capabilities.Capability<T> cap) {
        oldP.getCapability(cap).ifPresent(oldData -> newP.getCapability(cap).ifPresent(newData -> {
            CompoundTag tag = new CompoundTag();
            if (oldData instanceof IStatusData s) s.save(tag);
            if (oldData instanceof ISpellData s) s.save(tag);
            if (oldData instanceof ManaManipulationData m) m.save(tag);

            if (newData instanceof IStatusData s) s.load(tag);
            if (newData instanceof ISpellData s) s.load(tag);
            if (newData instanceof ManaManipulationData m) m.load(tag);
        }));
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) return;
        Player player = event.getEntity();
        player.getCapability(StatusProvider.CAP).ifPresent(status -> {
            if (status.getJobClass() != JobType.MAGE) return;
            player.getCapability(ManaManipulationProvider.CAP).ifPresent(data -> {
                AbstractManaManipulation target = null;
                var stack = event.getItemStack();
                if (stack.is(Items.STICK)) target = ManipulationRegistry.get(Main.id("detection"));
                else if (stack.is(Items.APPLE)) target = ManipulationRegistry.get(Main.id("restriction"));
                else if (stack.is(Items.BONE)) target = ManipulationRegistry.get(Main.id("concealment"));
                else if (stack.is(Items.IRON_INGOT)) target = ManipulationRegistry.get(Main.id("mana_shield"));
                else if (stack.is(Items.FEATHER)) target = ManipulationRegistry.get(Main.id("mana_reinforcement"));

                if (target != null) {
                    if (!data.isUnlocked(target)) data.unlock(target);
                    data.setManipulation(target);
                    data.syncToClient(player);
                }
            });
        });
    }

    public static void syncAll(ServerPlayer receiver, LivingEntity target) {
        syncStatusOnly(receiver, target);
        if (receiver == target) {
            ModNet.syncToClient(receiver);
            target.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> cap.syncToClient(receiver));
        }
    }

    public static void syncStatusOnly(ServerPlayer receiver, LivingEntity target) {
        target.getCapability(StatusProvider.CAP).ifPresent(cap -> {
            CompoundTag tag = new CompoundTag();
            cap.save(tag);
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver), new SyncStatusS2C(target.getId(), tag));
        });
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            syncAll(sp, sp);
            sp.getCapability(StatusProvider.CAP).ifPresent(cap -> {
                if (!cap.hasChosen()) ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), OpenRaceSelectorS2C.INSTANCE);
                StatusAttributeApplier.applyAttributes(sp, cap);
            });
        }
    }

    @SubscribeEvent public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) { if (event.getEntity() instanceof ServerPlayer sp) syncAll(sp, sp); }
    @SubscribeEvent public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) { if (event.getEntity() instanceof ServerPlayer sp) syncAll(sp, sp); }
}