package dev.ken.frieren_spells.event.key;

import dev.ken.frieren_spells.api.caps.status.ClientStatus;
import dev.ken.frieren_spells.api.caps.status.JobType;
import dev.ken.frieren_spells.api.spell.AbstractSpell;
import dev.ken.frieren_spells.api.spell.AbstractSupportSpell;
import dev.ken.frieren_spells.api.spell.SpellRegistry;
import dev.ken.frieren_spells.api.spell.client.ClientSpellState;
import dev.ken.frieren_spells.client.animation.FlightAnimationHandler;
import dev.ken.frieren_spells.client.animation.ModPlayerAnimator;
import dev.ken.frieren_spells.client.key.ModKeys;
import dev.ken.frieren_spells.common.Main;
import dev.ken.frieren_spells.network.ModNet;
import dev.ken.frieren_spells.network.msg.spell.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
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
public class CastSpellKeyHandler {

    private static final ResourceLocation FLIGHT_MAGIC = new ResourceLocation(Main.MODID, "flight_magic");

    private static boolean wasDown = false;
    private static int prevSlot = -1;
    private static float lastZza = 0, lastXxa = 0, lastYya = 0;

    private static ResourceLocation activeToggleSpell = null;
    private static ResourceLocation activeHoldingSpell = null;

    private static net.minecraft.world.item.ItemStack savedOffhand = net.minecraft.world.item.ItemStack.EMPTY;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;

        var mc = Minecraft.getInstance();

        if (mc.player==null) return;

        int nowSlot = mc.player.getInventory().selected;
        if (prevSlot == -1) prevSlot = nowSlot;

        JobType job = ClientStatus.job();
        boolean isMageClass = (job == JobType.MAGE || job == JobType.PRIEST);
        boolean down = ModKeys.CAST_SPELL.isDown();
        ResourceLocation currentId = getCurrentSelectedSpellId();

        if ((nowSlot != prevSlot) || !isMageClass) {
            forceStopSpells(mc.player);
            prevSlot = nowSlot;
            wasDown = down;
            return;
        }

        // 状態監視：サーバーからの強制解除（魔力切れなど）を検知して確実にアニメを止める
        if (activeToggleSpell != null) {
            if (!ClientSpellState.isSupportSpellActive(activeToggleSpell)) {
                stopAnimationVisuals(mc.player, activeToggleSpell);
                activeToggleSpell = null;
            } else {
                handleToggleUpdate(mc);
            }
        }

        if (down && !wasDown) handleKeyPress(mc, currentId);

        if (!down && wasDown && activeHoldingSpell != null) {
            stopActiveSpell(mc.player, activeHoldingSpell, false);
            activeHoldingSpell = null;
        }

        prevSlot = nowSlot;
        wasDown = down;
    }

    private static void handleToggleUpdate(Minecraft mc) {
        if (mc.player != null && activeToggleSpell.equals(FLIGHT_MAGIC) && mc.player.isInWater()) {
            forceStopSpells(mc.player);
            return;
        }

        if (mc.player==null) return;

        float currentZza = mc.player.input.forwardImpulse;
        float currentXxa = mc.player.input.leftImpulse;
        float currentYya = mc.options.keyJump.isDown() ? 1.0f : (mc.options.keyShift.isDown() ? -1.0f : 0f);

        if (currentZza != lastZza || currentXxa != lastXxa || currentYya != lastYya || currentZza != 0 || currentXxa != 0 || currentYya != 0) {
            lastZza = currentZza; lastXxa = currentXxa; lastYya = currentYya;
            ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(activeToggleSpell, true, currentZza, currentXxa, currentYya));
        }

        if (activeToggleSpell.equals(FLIGHT_MAGIC)) {
            FlightAnimationHandler.updateFlightAnimations(mc.player, true);
        }

        if (mc.level != null && mc.level.getGameTime() % 2 == 0) {
            mc.level.addParticle(ParticleTypes.END_ROD, mc.player.getX() + (mc.level.random.nextDouble() - 0.5), mc.player.getY() + 0.1, mc.player.getZ() + (mc.level.random.nextDouble() - 0.5), 0, -0.05, 0);
        }
    }

    private static void handleKeyPress(Minecraft mc, ResourceLocation currentId) {
        if (currentId == null || mc.player == null) return;
        AbstractSpell spell = SpellRegistry.get(currentId);
        if (spell == null) return;

        int proficiency = ClientSpellState.getSpellLevel(currentId);
        var mode = ClientSpellState.currentOverlayMode;

        // ★修正：トグル魔法を「解除」しようとしているのか判定
        boolean isTurningOffToggle = false;
        if (mode == ClientSpellState.MagicOverlayMode.SUPPORT && spell instanceof AbstractSupportSpell support) {
            if (support.isToggle() && ClientSpellState.isSupportSpellActive(currentId)) {
                isTurningOffToggle = true;
            }
        }

        // ★修正：「解除」の時は魔力や杖の条件チェックをスキップする（解除できなくなるのを防ぐ）
        if (!isTurningOffToggle && !spell.canCast(mc.player, proficiency)) {
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable("msg.frieren_spells.no_staffs"), true);
            return;
        }

        if (mode == ClientSpellState.MagicOverlayMode.SUPPORT && spell instanceof AbstractSupportSpell support) {
            if (support.isToggle()) {
                boolean nextState = !ClientSpellState.isSupportSpellActive(currentId);
                if (nextState) {
                    ClientSpellState.setCurrentSupportSpell(currentId);
                    activeToggleSpell = currentId;

                    if (currentId.equals(FLIGHT_MAGIC)) {
                        FlightAnimationHandler.onFlightStart(mc.player);
                        playSpellAnimation(mc.player, "flight");
                    } else {
                        // ★追加：飛行魔法以外のサポート魔法の場合、飛行モーションの上に詠唱モーションを被せる
                        FlightAnimationHandler.setCastingOverride(true);
                        playSpellAnimation(mc.player, "casting");
                    }
                } else {
                    // 解除処理
                    stopAnimationVisuals(mc.player, currentId);
                    activeToggleSpell = null;
                }
                float yya = mc.options.keyJump.isDown() ? 1f : (mc.options.keyShift.isDown() ? -1f : 0f);
                ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(currentId, nextState, mc.player.input.forwardImpulse, mc.player.input.leftImpulse, yya));
                ClientSpellState.setSupportSpellActive(currentId, nextState);
            } else {
                ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(currentId, true, 0f, 0f, 0f));
                activeHoldingSpell = currentId;
                // ★追加：長押し系補助魔法も飛行モーションの上に被せる
                FlightAnimationHandler.setCastingOverride(true);
                playSpellAnimation(mc.player, "casting");
            }
        } else if (mode == ClientSpellState.MagicOverlayMode.ATTACK) {
            ModNet.CHANNEL.sendToServer(new StartCastC2S());
            activeHoldingSpell = currentId;
            // ★追加：攻撃魔法も飛行モーションの上に被せる！
            FlightAnimationHandler.setCastingOverride(true);
            playSpellAnimation(mc.player, "casting");
        } else if (mode == ClientSpellState.MagicOverlayMode.FOLK) {
            ModNet.CHANNEL.sendToServer(new CastFolkSpellC2S(currentId));
            if (mc.level != null) {
                mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, mc.player.getX(), mc.player.getY() + 1.5, mc.player.getZ(), 0, 0, 0);
            }
        }
    }

    private static void playSpellAnimation(AbstractClientPlayer player, String baseAnimName) {
        if (player == null) return;
        ModPlayerAnimator.playAnimation(player, baseAnimName);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() == InteractionHand.OFF_HAND) {
            if (activeToggleSpell != null || activeHoldingSpell != null) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) {
        if (event.getEntity() == Minecraft.getInstance().player) {
            if (activeToggleSpell != null || activeHoldingSpell != null) {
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
            if (activeToggleSpell != null || activeHoldingSpell != null) {
                event.setCanceled(true);
            }
        }
    }

    private static void forceStopSpells(AbstractClientPlayer player) {
        if (activeToggleSpell != null) stopActiveSpell(player, activeToggleSpell, true);
        if (activeHoldingSpell != null) stopActiveSpell(player, activeHoldingSpell, true);
        activeToggleSpell = null; activeHoldingSpell = null;
        lastZza = 0; lastXxa = 0; lastYya = 0;

        // ★念のためここでもフラグを確実にOFFにしておく
        FlightAnimationHandler.setCastingOverride(false);
        ModPlayerAnimator.stopAnimation(player);
    }

    private static void stopActiveSpell(AbstractClientPlayer player, ResourceLocation id, boolean isCancel) {
        if (id == null) return;
        stopAnimationVisuals(player, id);
        if (SpellRegistry.get(id) instanceof AbstractSupportSpell) {
            ModNet.CHANNEL.sendToServer(new SupportSpellStateC2S(id, false, 0f, 0f, 0f));
            ClientSpellState.setSupportSpellActive(id, false);
        } else {
            ModNet.CHANNEL.sendToServer(isCancel ? new CancelCastC2S() : new ReleaseCastC2S());
        }
    }

    private static void stopAnimationVisuals(AbstractClientPlayer player, ResourceLocation id) {
        if (player == null) return;

        ModPlayerAnimator.stopAnimation(player);

        // ★追加：詠唱上書きフラグを解除する
        FlightAnimationHandler.setCastingOverride(false);

        if (id.equals(FLIGHT_MAGIC)) {
            FlightAnimationHandler.onFlightStop(player);
        }
        // ★追加：攻撃魔法などを止めた際、飛行中ならすぐに飛行モーションに復帰させる
        else if (ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
            FlightAnimationHandler.forceResetAnimation();
        }
    }

    private static ResourceLocation getCurrentSelectedSpellId() {
        if (ClientSpellState.currentOverlayMode == null) return null;
        return switch (ClientSpellState.currentOverlayMode) {
            case SUPPORT -> ClientSpellState.getCurrentSupportSpell();
            case ATTACK  -> ClientSpellState.getSelectedSpell();
            case FOLK    -> ClientSpellState.getCurrentFolkSpell();
        };
    }

    @SubscribeEvent
    public static void onInputUpdate(MovementInputUpdateEvent event) {
        if (ClientSpellState.isSupportSpellActive(FLIGHT_MAGIC)) {
            event.getInput().shiftKeyDown = false;
        }
    }
}