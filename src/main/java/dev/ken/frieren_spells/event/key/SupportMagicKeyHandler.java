package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.api.caps.spell.SpellProvider;
import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.client.animation.FlightAnimationHandler;
import dev.ken.frieren_spells.client.animation.ModPlayerAnimator;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.SupportSpellStateC2S;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SupportMagicKeyHandler {

    private static net.minecraft.world.item.ItemStack savedOffhand = net.minecraft.world.item.ItemStack.EMPTY;
    private static final ResourceLocation DEFENSE_MAGIC = Main.id("defensive_magic");
    private static final ResourceLocation FLIGHT_MAGIC = Main.id("flight_magic");

    private static boolean wasDefenseDown = false;
    private static boolean wasFlightDown = false;

    // ★追加：アニメーションの「止め忘れ（すり抜け）」を防ぐための監視フラグ
    private static boolean prevDefenseActive = false;
    private static boolean prevFlightActive = false;

    private static float lastZza = 0, lastXxa = 0, lastYya = 0f;
    private static int prevSlot = -1;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        if (ClientStatus.job() == JobType.NONE) return;

        // 1. 常時実行ロジック
        boolean isDefenseActive = ClientSpellState.isSupportSpellActive(DEFENSE_MAGIC);
        boolean isFlightActive = ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC);

        // ===================================================================================
        // ★追加：状態の変化（ON -> OFF）を常に監視し、不意にOFFになったとき確実にアニメを止める！
        // （魔力切れでサーバーから強制解除された時や、水に入った時など、全ての強制解除をキャッチします）
        // ===================================================================================
        if (prevFlightActive && !isFlightActive) {
            FlightAnimationHandler.onFlightStop(player);
            ModPlayerAnimator.stopAnimation(player);
        }
        if (prevDefenseActive && !isDefenseActive) {
            ModPlayerAnimator.stopAnimation(player);
            FlightAnimationHandler.setCastingOverride(false);
            // 防御が解除された時、もし飛行中なら飛行モーションに戻す
            if (isFlightActive) {
                FlightAnimationHandler.forceResetAnimation();
            }
        }

        // 今回の状態を保存して、次のTickの監視に使う
        prevFlightActive = isFlightActive;
        prevDefenseActive = isDefenseActive;
        // ===================================================================================

        if (isDefenseActive) checkCondition(player, DEFENSE_MAGIC);

        if (isFlightActive) {
            // 水に触れたら強制解除する処理
            if (player.isInWater()) {
                FlightAnimationHandler.onFlightStop(player);
                ModPlayerAnimator.stopAnimation(player);
                ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(FLIGHT_MAGIC, false, 0f, 0f, 0f));
                ClientSpellState.setSupportSpellActive(FLIGHT_MAGIC, false);
            } else {
                checkCondition(player, FLIGHT_MAGIC);

                if (ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
                    spawnFlightParticles(player, mc);
                    syncFlightInput(player, mc);
                    FlightAnimationHandler.updateFlightAnimations(player, true);
                }
            }
        }

        // 2. 画面が開いている場合は入力を受け付けない
        if (mc.screen != null) return;

        // 3. スロット変更監視
        int nowSlot = player.getInventory().selected;
        if (prevSlot != -1 && nowSlot != prevSlot) {
            forceStopSupportSpells(player);
            prevSlot = nowSlot;
            return;
        }
        prevSlot = nowSlot;

        // 4. 防御魔法キー (長押し)
        boolean defenseDown = ModKeys.SUPPORT_KEY_1.isDown();
        if (defenseDown != wasDefenseDown) {
            handleSpellCast(player, mc, DEFENSE_MAGIC, defenseDown);
        }
        wasDefenseDown = defenseDown;

        // 5. 飛行魔法キー (トグル)
        boolean flightDown = ModKeys.SUPPORT_KEY_2.isDown();
        if (flightDown && !wasFlightDown) {
            boolean nextState = !ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC);
            handleSpellCast(player, mc, FLIGHT_MAGIC, nextState);
        }
        wasFlightDown = flightDown;
    }

    private static void syncFlightInput(LocalPlayer player, Minecraft mc) {
        float zza = (mc.screen == null) ? player.zza : 0f;
        float xxa = (mc.screen == null) ? player.xxa : 0f;
        float yya = getVerticalInput(mc);

        boolean isInputting = (zza != 0 || xxa != 0 || yya != 0);
        boolean hasChanged = (zza != lastZza || xxa != lastXxa || yya != lastYya);

        if (hasChanged || isInputting) {
            lastZza = zza;
            lastXxa = xxa;
            lastYya = yya;

            ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(
                    FLIGHT_MAGIC, true, zza, xxa, yya
            ));
        }
    }

    private static void handleSpellCast(LocalPlayer player, Minecraft mc, ResourceLocation id, boolean nextState) {
        AbstractSpell spell = SpellRegistry.get(id);
        if (spell == null) return;

        int proficiency = ClientSpellState.getSpellLevel(id);

        if (nextState) {
            if (spell.canCast(player, proficiency)) {
                float yya = getVerticalInput(mc);
                ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(id, true, player.zza, player.xxa, yya));
                ClientSpellState.setSupportSpellActive(id, true);

                if (id.equals(FLIGHT_MAGIC)) {
                    FlightAnimationHandler.onFlightStart(player);
                } else if (id.equals(DEFENSE_MAGIC)) {
                    playSupportAnimation(player);
                    FlightAnimationHandler.setCastingOverride(true);
                }
            } else {
                sendNoStaffMessage(player);
            }
        } else {
            float yya = getVerticalInput(mc);
            ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(id, false, player.zza, player.xxa, yya));
            ClientSpellState.setSupportSpellActive(id, false);

            if (id.equals(FLIGHT_MAGIC)) {
                FlightAnimationHandler.onFlightStop(player);
            } else if (id.equals(DEFENSE_MAGIC)) {
                ModPlayerAnimator.stopAnimation(player);
                FlightAnimationHandler.setCastingOverride(false);

                if (ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
                    FlightAnimationHandler.forceResetAnimation();
                }
            }
        }
    }

    private static void playSupportAnimation(LocalPlayer player) {
        if (player == null) return;
        ModPlayerAnimator.playAnimation(player, "casting");
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() == InteractionHand.OFF_HAND) {
            if (ClientSpellState.isSupportSpellActive(DEFENSE_MAGIC) || ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) {
        if (event.getEntity() == Minecraft.getInstance().player) {
            if (ClientSpellState.isSupportSpellActive(DEFENSE_MAGIC) || ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
                savedOffhand = event.getEntity().getOffhandItem();
                event.getEntity().getInventory().offhand.set(0, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(net.minecraftforge.client.event.RenderPlayerEvent.Post event) {
        if (event.getEntity() == Minecraft.getInstance().player && !savedOffhand.isEmpty()) {
            event.getEntity().getInventory().offhand.set(0, savedOffhand);
            savedOffhand = net.minecraft.world.item.ItemStack.EMPTY;
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == InteractionHand.OFF_HAND) {
            if (ClientSpellState.isSupportSpellActive(DEFENSE_MAGIC) || ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
                event.setCanceled(true);
            }
        }
    }

    private static void checkCondition(LocalPlayer player, ResourceLocation id) {
        AbstractSpell spell = SpellRegistry.get(id);
        if (spell != null) {
            int proficiency = ClientSpellState.getSpellLevel(id);
            if (!spell.canCast(player, proficiency) || !isLearned(player, id)) {
                if (id.equals(FLIGHT_MAGIC) && ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
                    FlightAnimationHandler.onFlightStop(player);
                    ModPlayerAnimator.stopAnimation(player);
                } else if (id.equals(DEFENSE_MAGIC) && ClientSpellState.isSupportSpellActive(DEFENSE_MAGIC)) {
                    ModPlayerAnimator.stopAnimation(player);
                    FlightAnimationHandler.setCastingOverride(false);
                    if (ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
                        FlightAnimationHandler.forceResetAnimation();
                    }
                }
                ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(id, false, 0f, 0f, 0f));
                ClientSpellState.setSupportSpellActive(id, false);
            }
        }
    }

    private static void forceStopSupportSpells(LocalPlayer player) {
        FlightAnimationHandler.onFlightStop(player);
        ModPlayerAnimator.stopAnimation(player);
        FlightAnimationHandler.setCastingOverride(false);
        ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(DEFENSE_MAGIC, false, 0f, 0f, 0f));
        ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(FLIGHT_MAGIC, false, 0f, 0f, 0f));
        ClientSpellState.setSupportSpellActive(DEFENSE_MAGIC, false);
        ClientSpellState.setSupportSpellActive(FLIGHT_MAGIC, false);
    }

    private static boolean isLearned(LocalPlayer player, ResourceLocation id) {
        final boolean[] result = {false};
        player.getCapability(SpellProvider.CAP).ifPresent(cap -> result[0] = cap.hasLearned(id));
        return result[0];
    }

    private static void sendNoStaffMessage(LocalPlayer player) {
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("msg.frieren_spells.no_staffs"), true);
    }

    private static float getVerticalInput(Minecraft mc) {
        float yya = 0f;
        if (mc.options.keyJump.isDown()) yya += 1f;
        if (mc.options.keyShift.isDown()) yya -= 1f;
        return yya;
    }

    private static void spawnFlightParticles(LocalPlayer player, Minecraft mc) {
        if (mc.level != null && mc.level.getGameTime() % 2 == 0) {
            mc.level.addParticle(ParticleTypes.END_ROD,
                    player.getX() + (mc.level.random.nextDouble() - 0.5),
                    player.getY() + 0.1,
                    player.getZ() + (mc.level.random.nextDouble() - 0.5),
                    0, -0.05, 0);
        }
    }

    @SubscribeEvent
    public static void onInputUpdate(MovementInputUpdateEvent event) {
        if (ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
            event.getInput().shiftKeyDown = false;
        }
    }
}