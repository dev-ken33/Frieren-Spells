package dev.ken.frieren_spells.event;

import dev.ken.frieren_spells.api.caps.mana_manipulation.ManaManipulationProvider;
import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.caps.status.StatusData;
import dev.ken.frieren_spells.api.caps.status.StatusProvider;
import dev.ken.frieren_spells.api.entity.AbstractMageEntity;
import dev.ken.frieren_spells.api.mana_manipulation.AbstractManaManipulation;
import dev.ken.frieren_spells.api.mana_manipulation.ManipulationRegistry;
import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.client.gui.InfoMainScreen;
import dev.ken.frieren_spells.client.gui.SpellIcon;
import dev.ken.frieren_spells.client.gui.SpellWheelScreen;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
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
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.Map;


@Mod.EventBusSubscriber(modid = Main.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CommonEvent {

    // onAttachCaps, onClone(魔法データまで) は維持 ---

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        if (e.isWasDeath()) {
            e.getOriginal().reviveCaps();
        }

        JobType job = ClientStatus.job();

        // 1. ステータス (魔力など) のコピー
        e.getOriginal().getCapability(StatusProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(StatusProvider.CAP).ifPresent(newCap -> {
                    if (job==JobType.NONE) return;
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                    if (e.isWasDeath()) {
                        newCap.setMana(oldCap.getMana()/2);
                    }
                })
        );
        // 2. 魔法データ (習得したスペルなど) のコピー
        e.getOriginal().getCapability(SpellProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(SpellProvider.CAP).ifPresent(newCap -> {
                    if (job!=JobType.MAGE&&job!=JobType.PRIEST) return;
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                })
        );
        // 3. 魔力操作のコピー
        e.getOriginal().getCapability(ManaManipulationProvider.CAP).ifPresent(oldCap ->
                e.getEntity().getCapability(ManaManipulationProvider.CAP).ifPresent(newCap -> {
                    if (job!=JobType.MAGE&&job!=JobType.PRIEST) return;
                    var tag = new CompoundTag();
                    oldCap.save(tag);
                    newCap.load(tag);
                    if (e.isWasDeath()) {
                        newCap.stopAll(e.getEntity()); // 死亡時は発動のみ解除
                    }
                })
        );

        // 同期はここではなく、PlayerRespawnEvent で行う（前述の通り）
        e.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onAttachCaps(AttachCapabilitiesEvent<Entity> event) {
        Entity entity = event.getObject();

        JobType job = ClientStatus.job();

        // プレイヤー、または魔法使いエンティティにCapabilityを付与
        if (entity instanceof Player || entity instanceof AbstractMageEntity) {
            event.addCapability(Main.id("status"), new StatusProvider());
            event.addCapability(Main.id("spell"), new SpellProvider());
            event.addCapability(Main.id("mana_manipulation"), new ManaManipulationProvider());
        }
    }

    // onLogin, onRespawn, onChangedDim は維持 ---

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.side.isClient() || e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer sp)) return;

        sp.getCapability(StatusProvider.CAP).ifPresent(status -> {
            // 現在の職業を取得
            JobType job = status.getJobClass();

            // 1. 【共通】20回に1回同期（NONEでもRaceやJobの同期が必要なため）
            if (sp.level().getGameTime() % 20L == 0L) {
                syncStatusOnly(sp, sp);
            }

            // 職業が NONE の場合はこれ以降の「回復」や「操作」を行わない
            if (job == JobType.NONE) return;

            // 2. 【魔法使い・僧侶向けロジック】
            if (job == JobType.MAGE || job == JobType.PRIEST) {
                status.regenOnce(); // 魔力回復

                sp.getCapability(ManaManipulationProvider.CAP).ifPresent(manip -> {
                    var currentManip = manip.getManipulation();
                    if (currentManip == null) return;

                    boolean wasActive = !manip.getActiveManipulations().isEmpty();
                    manip.tick(sp);

                    if (wasActive && status.getMana() <= 0 && manip.getActiveManipulations().isEmpty()) {
                        Component name = Component.translatable(currentManip.getName());
                        sp.displayClientMessage(Component.translatable("msg.frieren_spells.mana_manipulation_cancel", name)
                                .withStyle(net.minecraft.ChatFormatting.RED), true);
                    }
                });
            }
            // 3. 【戦士・勇者向けロジック】
            else if (job == JobType.WARRIOR || job == JobType.HERO) {
                // ここにスタミナ回復などの処理を追加
                // status.regenStamina();
            }
        });
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        JobType job = ClientStatus.job();
        if (job!=JobType.MAGE&&job!=JobType.PRIEST) return;
        // Iキー (Info画面)
        while (ModKeys.OPEN_INFO.consumeClick()) {
            if (mc.screen == null) InfoMainScreen.open();
            else if (mc.screen instanceof InfoMainScreen) mc.setScreen(null);
        }

        // Gキー (魔法ホイール) の判定
        boolean wheelDown = ModKeys.SPELL_WHEEL.isDown();
        if (wheelDown && mc.screen == null) {
            mc.player.getCapability(SpellProvider.CAP).ifPresent(cap ->
                    mc.setScreen(new SpellWheelScreen(cap, SpellIcon::of))
            );
        }
    }



    // 1. 初めてログインした時
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        syncAll(sp, sp);

        // 2. その後、Capabilityの中身をチェック
        sp.getCapability(StatusProvider.CAP).ifPresent(cap -> {
            // デバッグログを入れておくと、開かない時に原因がすぐ分かります
            System.out.println("DEBUG: Login check for " + sp.getName().getString() + " - hasChosen: " + cap.hasChosen());

            if (!cap.hasChosen()) {
                // 3. 最後に画面を開くパケットを送る
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), OpenRaceSelectorS2C.INSTANCE);
            }
        });
    }

    // 2. 死んでリスポーンした直後
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncAll(sp, sp);
        }
    }

    // 3. ネザーやエンドから戻ってきた時
    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncAll(sp, sp);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer sp && event.getTarget() instanceof AbstractMageEntity mage) {
            // モブのステータスを、それを見始めたプレイヤーにだけ送る
            syncEntityStatusToPlayer(sp, mage);
        }
    }
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof AbstractMageEntity mage) {
            // ここで種族やレベルの初期設定を行う
            // 例: ユーベルなら人間、レベル50など
            // mage.initStatus(RaceType.HUMAN, 50);

            // スポーン直後に周囲にいるプレイヤー全員に同期
            for (Player player : event.getLevel().players()) {
                if (player instanceof ServerPlayer sp && sp.distanceToSqr(mage) < 64 * 64) {
                    syncEntityStatusToPlayer(sp, mage);
                }
            }
        }
    }

    // onClientTick は維持 ---

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) return;

        Player player = event.getEntity();
        var stack = event.getItemStack();

        // 1. まず Status (真実のデータ) を取得して職業をチェック
        player.getCapability(StatusProvider.CAP).ifPresent(status -> {
            JobType job = status.getJobClass();

            // 魔法使い(MAGE)以外は何もしない（戦士や無職がアイテムを使ってもスルー）
            if (job != JobType.MAGE) return;

            // 2. 魔法使いだった場合のみ、魔力操作データを取得
            player.getCapability(ManaManipulationProvider.CAP).ifPresent(data -> {
                AbstractManaManipulation target = null;

                // 習得アイテムの判定
                if (stack.is(Items.STICK)) target = ManipulationRegistry.get(Main.id("detection"));
                else if (stack.is(Items.APPLE)) target = ManipulationRegistry.get(Main.id("restriction"));
                else if (stack.is(Items.BONE)) target = ManipulationRegistry.get(Main.id("concealment"));
                else if (stack.is(Items.IRON_INGOT)) target = ManipulationRegistry.get(Main.id("mana_shield"));
                else if (stack.is(Items.FEATHER)) target = ManipulationRegistry.get(Main.id("mana_reinforcement"));

                if (target != null) {
                    // shouldSync を AtomicBoolean にするか、内部でフラグ管理する
                    boolean changed = false;

                    // 1. 未習得の場合
                    if (!data.isUnlocked(target)) {
                        data.unlock(target);
                        player.sendSystemMessage(Component.literal("§b新たな技術を習得しました: ")
                                .append(Component.translatable(target.getName())));
                        changed = true;
                    }

                    // 2. 選択状態の更新
                    if (data.getManipulation() != target) {
                        data.setManipulation(target);
                        player.displayClientMessage(Component.translatable(target.getName())
                                .append(Component.literal(" を選択しました。Hキーで発動。")), true);
                        changed = true;
                    }

                    // 最後に一括で同期！(dataインスタンスに対して直接呼ぶ)
                    if (changed) {
                        data.syncToClient(player);
                    }
                }
            });
        });
    }
    // --- 同期ヘルパー ---

    private static void syncAll(ServerPlayer receiver, LivingEntity target) {
        // 1. 基本ステータス (マナ残量など) の同期
        syncStatusOnly(receiver, target);

        // 自分自身のデータのみ詳細に同期する
        if (receiver == target) {
            // --- 2. 魔法データ (SpellProvider) の同期 ---
            target.getCapability(SpellProvider.CAP).ifPresent(cap -> {
                // 習得済みリスト
                List<ResourceLocation> learned = cap.getLearnedSpells();

                // 選択中の魔法 (SpellDataの実装に合わせてサイズ4に設定)
                ResourceLocation[] selected = new ResourceLocation[4];
                for (int i = 0; i < 4; i++) {
                    selected[i] = cap.getSelectedSpell(i);
                }

                // 現在のスロット
                int currentSlot = cap.getCurrentSlot();

                // 熟練度マップ (先ほど追加したもの)
                Map<ResourceLocation, Integer> mastery = cap.getProficiencyMap();

                // パケット送信
                ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                        new SyncSpellDataS2C(learned, selected, currentSlot, mastery));
            });
            target.getCapability(ManaManipulationProvider.CAP).ifPresent(cap -> cap.syncToClient(receiver));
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
    private static void syncEntityStatusToPlayer(ServerPlayer receiver, LivingEntity target) {
        target.getCapability(StatusProvider.CAP).ifPresent(cap -> {
            var tag = new CompoundTag();
            cap.save(tag);
            // 既存の SyncStatusS2C パケットを使用 (EntityIdとNBTを含むもの)
            ModNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver),
                    new SyncStatusS2C(target.getId(), tag));
        });
    }
}