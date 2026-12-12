package com.example.nanosuit;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;
import java.util.function.Supplier;

public final class NetworkHandler {
    private static final String VERSION = "6";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NanoSuit.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private NetworkHandler() {}

    public static void init() {
        int id = 0;
        CHANNEL.registerMessage(id++, ToggleMsg.class, (m, b) -> {}, b -> new ToggleMsg(), ToggleMsg::handle);
        CHANNEL.registerMessage(id++, OpenMsg.class, (m, b) -> {}, b -> new OpenMsg(), OpenMsg::handle);
        CHANNEL.registerMessage(id++, SyncMsg.class, SyncMsg::encode, SyncMsg::decode, SyncMsg::handle);
        CHANNEL.registerMessage(id++, CannonMsg.class, (m, b) -> {}, b -> new CannonMsg(), CannonMsg::handle);
        CHANNEL.registerMessage(id++, FireMsg.class, (m, b) -> {}, b -> new FireMsg(), FireMsg::handle);
        CHANNEL.registerMessage(id++, FlightMsg.class, (m, b) -> {}, b -> new FlightMsg(), FlightMsg::handle);
        CHANNEL.registerMessage(id++, MechMsg.class, (m, b) -> {}, b -> new MechMsg(), MechMsg::handle);
        CHANNEL.registerMessage(id++, MaskMsg.class, (m, b) -> {}, b -> new MaskMsg(), MaskMsg::handle);
    }

    /** Сообщить самому игроку и всем, кто его видит, - мгновенно, без анимации. */
    public static void sync(ServerPlayer p) {
        send(p, false);
    }

    /** То же, но с анимацией (сборка/разборка, выдвижение пушки, вживление чипа). */
    public static void syncAnimated(ServerPlayer p) {
        send(p, true);
    }

    private static SyncMsg message(ServerPlayer p, boolean animate) {
        boolean active = NanoData.isActive(p);
        int mode = active ? NanoData.getMode(p) : NanoData.MODE_NONE;
        long left = mode == NanoData.MODE_NONE ? 0L
                : Math.max(0L, (NanoData.getModeEnd(p) - p.level().getGameTime()) * 50L);
        return new SyncMsg(p.getUUID(), active, animate, NanoData.hasSuit(p), active && NanoData.isCannon(p),
                active && NanoData.isFlight(p), mode, (int) left, active && NanoData.isMech(p), active && NanoData.isMask(p));
    }

    private static void send(ServerPlayer p, boolean animate) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), message(p, animate));
    }

    /** Сообщить одному зрителю о состоянии цели (когда цель попала в зону видимости). */
    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), message(target, false));
    }

    /** Клиент -> сервер: включить/выключить костюм (клавиша G). */
    public static class ToggleMsg {
        public static void handle(ToggleMsg m, Supplier<NetworkEvent.Context> s) {
            NetworkEvent.Context ctx = s.get();
            ctx.enqueueWork(() -> {
                ServerPlayer p = ctx.getSender();
                if (p == null) return;
                if (NanoData.isActive(p)) {
                    NanoData.setActive(p, false);
                    NanoData.setCannon(p, false);
                    FlightLogic.shutdown(p);
                    p.displayClientMessage(Component.translatable("msg.nanosuit.off"), true);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                            SoundSource.PLAYERS, 0.8f, 1.2f);
                } else if (NanoData.hasSuit(p)) {
                    NanoData.setActive(p, true);
                    p.displayClientMessage(Component.translatable("msg.nanosuit.on"), true);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                            SoundSource.PLAYERS, 0.8f, 1.5f);
                } else {
                    p.displayClientMessage(Component.translatable("msg.nanosuit.no_suit"), true);
                    return;
                }
                SuitEffects.apply(p, NanoData.isActive(p));
                syncAnimated(p);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Клиент -> сервер: открыть окно отдельного слота (клавиша N). */
    public static class OpenMsg {
        public static void handle(OpenMsg m, Supplier<NetworkEvent.Context> s) {
            NetworkEvent.Context ctx = s.get();
            ctx.enqueueWork(() -> {
                ServerPlayer p = ctx.getSender();
                if (p == null) return;
                NetworkHooks.openScreen(p, new SimpleMenuProvider(
                        (id, inv, pl) -> new NanoSuitMenu(id, inv),
                        Component.translatable("gui.nanosuit.title")));
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Клиент -> сервер: выдвинуть/убрать руку-пушку (клавиша V). */
    public static class CannonMsg {
        public static void handle(CannonMsg m, Supplier<NetworkEvent.Context> s) {
            NetworkEvent.Context ctx = s.get();
            ctx.enqueueWork(() -> {
                ServerPlayer p = ctx.getSender();
                if (p == null) return;
                if (!NanoData.isActive(p)) {
                    p.displayClientMessage(Component.translatable("msg.nanosuit.cannon.offline"), true);
                    return;
                }
                boolean on = !NanoData.isCannon(p);
                NanoData.setCannon(p, on);
                String kind = NanoData.isMech(p) ? "guns" : "cannon";
                p.displayClientMessage(Component.translatable("msg.nanosuit." + kind + (on ? ".on" : ".off")), true);
                p.level().playSound(null, p.blockPosition(), on ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                        SoundSource.PLAYERS, 0.7f, on ? 1.6f : 1.9f);
                syncAnimated(p);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Клиент -> сервер: включить/выключить реактивный полёт (клавиша R). */
    public static class FlightMsg {
        public static void handle(FlightMsg m, Supplier<NetworkEvent.Context> s) {
            NetworkEvent.Context ctx = s.get();
            ctx.enqueueWork(() -> {
                ServerPlayer p = ctx.getSender();
                if (p != null) FlightLogic.toggle(p);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Клиент -> сервер: снять/надеть маску (клавиша H). */
    public static class MaskMsg {
        public static void handle(MaskMsg m, Supplier<NetworkEvent.Context> s) {
            NetworkEvent.Context ctx = s.get();
            ctx.enqueueWork(() -> {
                ServerPlayer p = ctx.getSender();
                if (p == null) return;
                if (!NanoData.isActive(p) || !NanoData.hasSuit(p)) {
                    p.displayClientMessage(Component.translatable("msg.nanosuit.mask.offline"), true);
                    return;
                }
                boolean off = !NanoData.isMask(p);
                NanoData.setMask(p, off);
                p.displayClientMessage(Component.translatable(off ? "msg.nanosuit.mask.off" : "msg.nanosuit.mask.on"), true);
                p.level().playSound(null, p.blockPosition(),
                        off ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                        SoundSource.PLAYERS, 0.6F, off ? 1.7F : 1.9F);
                syncAnimated(p);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Клиент -> сервер: надеть/снять меха-броню (клавиша B). */
    public static class MechMsg {
        public static void handle(MechMsg m, Supplier<NetworkEvent.Context> s) {
            NetworkEvent.Context ctx = s.get();
            ctx.enqueueWork(() -> {
                ServerPlayer p = ctx.getSender();
                if (p != null) MechLogic.toggle(p);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Клиент -> сервер: выстрел из руки-пушки (левая кнопка мыши, пока пушка выдвинута). */
    public static class FireMsg {
        public static void handle(FireMsg m, Supplier<NetworkEvent.Context> s) {
            NetworkEvent.Context ctx = s.get();
            ctx.enqueueWork(() -> {
                ServerPlayer p = ctx.getSender();
                if (p != null) CannonLogic.fire(p);
            });
            ctx.setPacketHandled(true);
        }
    }

    /** Сервер -> клиент: состояние костюма, пушки и импланта для рендера и HUD. */
    public static class SyncMsg {
        public final UUID player;
        public final boolean active;
        public final boolean animate;
        public final boolean implanted;
        public final boolean cannon;
        public final boolean flying;
        public final int mode;
        public final int modeMs;
        public final boolean mech;
        public final boolean mask;

        public SyncMsg(UUID player, boolean active, boolean animate, boolean implanted, boolean cannon,
                       boolean flying, int mode, int modeMs, boolean mech, boolean mask) {
            this.mask = mask;
            this.mech = mech;
            this.flying = flying;
            this.mode = mode;
            this.modeMs = modeMs;
            this.player = player;
            this.active = active;
            this.animate = animate;
            this.implanted = implanted;
            this.cannon = cannon;
        }

        public static void encode(SyncMsg m, FriendlyByteBuf b) {
            b.writeUUID(m.player);
            b.writeBoolean(m.active);
            b.writeBoolean(m.animate);
            b.writeBoolean(m.implanted);
            b.writeBoolean(m.cannon);
            b.writeBoolean(m.flying);
            b.writeVarInt(m.mode);
            b.writeVarInt(m.modeMs);
            b.writeBoolean(m.mech);
            b.writeBoolean(m.mask);
        }

        public static SyncMsg decode(FriendlyByteBuf b) {
            UUID id = b.readUUID();
            boolean active = b.readBoolean();
            boolean animate = b.readBoolean();
            boolean implanted = b.readBoolean();
            boolean cannon = b.readBoolean();
            boolean flying = b.readBoolean();
            int mode = b.readVarInt();
            int modeMs = b.readVarInt();
            boolean mech = b.readBoolean();
            boolean mask = b.readBoolean();
            return new SyncMsg(id, active, animate, implanted, cannon, flying, mode, modeMs, mech, mask);
        }

        public static void handle(SyncMsg m, Supplier<NetworkEvent.Context> s) {
            NetworkEvent.Context ctx = s.get();
            ctx.enqueueWork(() -> ClientState.set(m.player, m.active, m.animate, m.implanted, m.cannon,
                    m.flying, m.mode, m.modeMs, m.mech, m.mask));
            ctx.setPacketHandled(true);
        }
    }
}
