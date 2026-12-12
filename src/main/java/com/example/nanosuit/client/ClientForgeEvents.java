package com.example.nanosuit.client;

import com.example.nanosuit.ClientState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.example.nanosuit.NanoSuit;
import com.example.nanosuit.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.joml.Quaternionf;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = NanoSuit.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientForgeEvents {
    /** Минимальный интервал между выстрелами с клиента, мс (сервер ограничивает 12 тиков = 600 мс). */
    private static final long FIRE_INTERVAL_MS = 620L;

    /** Игроки, у которых в Pre поставлен наклон (его нужно снять в Post). */
    private static final Set<Integer> LEANED = new HashSet<>();

    /** Скорострельность плечевых стволов меха, мс (сервер: 5 тиков = 250 мс). */
    private static final long MECH_FIRE_INTERVAL_MS = 260L;

    private ClientForgeEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        NanoStatus.tick(mc);
        MechCamera.tick(mc);
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;

        // эффекты наночастиц вокруг всех игроков: сборка костюма, выдвижение пушки, вживление чипа
        if (!mc.isPaused()) {
            for (AbstractClientPlayer pl : level.players()) {
                UUID id = pl.getUUID();
                if (ClientState.isAnimating(id)) {
                    NanoEffects.spawn(level, pl, ClientState.isActive(id), ClientState.progress(id));
                }
                if (ClientState.isCannonAnimating(id)) {
                    NanoEffects.spawnCannon(level, pl, ClientState.isCannon(id), ClientState.cannonProgress(id));
                } else if (ClientState.isCannon(id) && pl.tickCount % 8 == 0) {
                    NanoEffects.spawnCannonIdle(level, pl);
                }
                if (ClientState.implantAgeMs(id) < 2500L) {
                    NanoEffects.spawnImplant(level, pl);
                }
                if (ClientState.isFlying(id) || ClientState.flightProgress(id) > 0.0F) {
                    FlightFx.flight(level, pl);
                }
                if (ClientState.isMaskAnimating(id)) {
                    NanoEffects.spawnMask(level, pl, ClientState.isMaskOff(id), ClientState.maskProgress(id),
                            ClientState.isMech(id) && ClientState.mechProgress(id) >= 1.0F);
                }
                if (ClientState.isMechAssembling(id) || (ClientState.isMechAnimating(id) && !ClientState.isMech(id))) {
                    NanoEffects.spawnMech(level, pl, ClientState.isMech(id), ClientState.mechProgress(id));
                    if (pl.tickCount % 10 == 0) {
                        float mp = ClientState.mechProgress(id);
                        level.playLocalSound(pl.getX(), pl.getY(), pl.getZ(),
                                pl.tickCount % 20 == 0 ? SoundEvents.ANVIL_PLACE : SoundEvents.IRON_GOLEM_REPAIR,
                                SoundSource.PLAYERS, 0.45F, 0.9F + 0.5F * mp, false);
                    }
                }
                int mode = ClientState.mode(id);
                if (mode != 0) FlightFx.mode(level, pl, mode);
            }
        }

        // взлёт: пока идёт анимация, удерживаем режим «летит», иначе клиент на земле сразу его сбросит
        UUID self = mc.player.getUUID();
        if (ClientState.isFlying(self) && ClientState.flightProgress(self) < 1.0F
                && mc.player.getAbilities().mayfly && !mc.player.getAbilities().flying) {
            mc.player.getAbilities().flying = true;
            mc.player.onUpdateAbilities();
        }

        if (mc.screen != null) return;
        while (KeyMappings.MASK.consumeClick()) {
            if (!MechCamera.locked()) NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.MaskMsg());
        }
        while (KeyMappings.MECH.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.MechMsg());
        }
        if (MechCamera.locked()) return; // идёт сборка меха: остальные клавиши молчат
        while (KeyMappings.FLIGHT.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.FlightMsg());
        }
        while (KeyMappings.TOGGLE.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.ToggleMsg());
        }
        while (KeyMappings.OPEN.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.OpenMsg());
        }
        while (KeyMappings.CANNON.consumeClick()) {
            NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.CannonMsg());
        }

        // стрельба: пока пушка выдвинута, левая кнопка мыши стреляет (удержание - очередь)
        UUID me = mc.player.getUUID();
        if (ClientState.isCannon(me) && ClientState.cannonProgress(me) >= 1.0F && mc.options.keyAttack.isDown()) {
            if (mc.gameMode != null) mc.gameMode.stopDestroyBlock(); // удержание не должно ломать блоки
            long now = System.currentTimeMillis();
            long interval = ClientState.isMech(me) ? MECH_FIRE_INTERVAL_MS : FIRE_INTERVAL_MS;
            if (now - NanoStatus.lastShotMs >= interval) {
                NanoStatus.lastShotMs = now;
                NanoStatus.shotCount++;
                NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.FireMsg());
            }
        }
    }

    /** С выдвинутой пушкой клик левой кнопкой не бьёт и не ломает блоки: он только стреляет. */
    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !e.isAttack()) return;
        UUID id = mc.player.getUUID();
        if (MechCamera.locked()) {
            e.setSwingHand(false);
            e.setCanceled(true);
            return;
        }
        if (ClientState.isCannon(id) && ClientState.cannonProgress(id) >= 1.0F) {
            e.setSwingHand(false);
            e.setCanceled(true);
        }
    }

    /**
     * Поднимает правую руку в позу прицеливания, пока пушка выдвинута. Событие приходит уже после
     * PlayerRenderer.setModelProperties и до setupAnim, поэтому поза не перезаписывается; слои костюма
     * и пушки копируют положение костей с основной модели и поэтому следуют за той же рукой.
     */
    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> e) {
        // мех: собранный полностью рисуется вместо обычной модели игрока (событие отменяется)
        if (e.getEntity() instanceof AbstractClientPlayer mp && e.getRenderer().getModel() instanceof PlayerModel<?> mpm
                && !mp.isInvisible() && ClientState.mechProgress(mp.getUUID()) > 0.0F) {
            if (NanoMechRenderer.render(e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(),
                    mp, mpm, e.getPartialTick())) {
                e.setCanceled(true);
                return;
            }
        }
        if (e.getEntity() instanceof AbstractClientPlayer pl && e.getRenderer().getModel() instanceof PlayerModel<?> pm) {
            if (ClientState.cannonProgress(pl.getUUID()) > 0.4F) {
                pm.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
            }
        }
        // в полёте нет анимации ходьбы: ноги и руки не качаются
        if (e.getEntity() instanceof AbstractClientPlayer fp && ClientState.isFlying(fp.getUUID())) {
            fp.walkAnimation.setSpeed(0.0F);
            fp.walkAnimation.update(0.0F, 1.0F); // speed и speedOld становятся нулевыми
        }
        // полёт: тело наклоняется вперёд вокруг бёдер (слои костюма рисуются внутри и наклоняются вместе с ним)
        if (e.getEntity() instanceof AbstractClientPlayer pl) {
            float lean = FlightFx.updateLean(pl);
            if (lean > 0.5F) {
                PoseStack ps = e.getPoseStack();
                ps.pushPose();
                float yaw = Mth.rotLerp(e.getPartialTick(), pl.yBodyRotO, pl.yBodyRot) * Mth.DEG_TO_RAD;
                float fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
                ps.translate(0.0F, FlightFx.PIVOT, 0.0F);
                ps.mulPose(new Quaternionf().rotationAxis(lean * Mth.DEG_TO_RAD, fz, 0.0F, -fx));
                ps.translate(0.0F, -FlightFx.PIVOT, 0.0F);
                LEANED.add(pl.getId());
            }
        }
    }

    /** Снимает наклон, поставленный в onRenderLivingPre. */
    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> e) {
        if (LEANED.remove(e.getEntity().getId())) e.getPoseStack().popPose();
    }

    /** На время сборки меха игрок не может двигаться. */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent e) {
        if (e.getEntity() == Minecraft.getInstance().player && MechCamera.locked()) {
            MechCamera.freeze(e.getInput());
        }
    }

    /** Камера «отъезжает»: поле зрения расширяется на время сборки. */
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov e) {
        float k = MechCamera.fovScale();
        if (k != 1.0F) e.setFOV(e.getFOV() * k);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientState.clear();
        FlightFx.clear();
        MechCamera.reset(Minecraft.getInstance());
        NanoStatus.reset();
    }
}
