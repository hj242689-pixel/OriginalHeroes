package com.originalheroes;

import com.originalheroes.client.ClientData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Network {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HeroMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    // client -> server: type 0 = choose hero, 1 = use ability, 2 = show quest
    public record Action(int type, int value) {}
    // server -> client
    public record Sync(int entity, int hero, int level, int kills, int uses, boolean flying) {}
    public record Anim(int entity, int anim) {}
    public record OpenSelect() {}

    public static void register() {
        CHANNEL.registerMessage(0, Action.class,
                (m, b) -> { b.writeVarInt(m.type()); b.writeVarInt(m.value()); },
                b -> new Action(b.readVarInt(), b.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> handle(m, ctx.get().getSender()));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(1, Sync.class,
                (m, b) -> {
                    b.writeVarInt(m.entity()); b.writeVarInt(m.hero()); b.writeVarInt(m.level());
                    b.writeVarInt(m.kills()); b.writeVarInt(m.uses()); b.writeBoolean(m.flying());
                },
                b -> new Sync(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.sync(m)));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(2, Anim.class,
                (m, b) -> { b.writeVarInt(m.entity()); b.writeVarInt(m.anim()); },
                b -> new Anim(b.readVarInt(), b.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.anim(m)));
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(3, OpenSelect.class,
                (m, b) -> {},
                (FriendlyByteBuf b) -> new OpenSelect(),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.openSelect()));
                    ctx.get().setPacketHandled(true);
                });
    }

    private static void handle(Action m, ServerPlayer p) {
        if (p == null) return;
        if (m.type() == 0) {
            Hero h = Hero.byIndex(m.value());
            // Free choice only once. Later changes need an emblem.
            if (h != Hero.NONE && HeroData.hero(p) == Hero.NONE) Abilities.transform(p, h);
        } else if (m.type() == 1) {
            Abilities.use(p, m.value());
        } else if (m.type() == 2) {
            if (HeroData.hero(p) == Hero.NONE) openSelect(p);
            else Abilities.showQuest(p);
        }
    }

    private static Sync snapshot(ServerPlayer p) {
        Hero h = HeroData.hero(p);
        return new Sync(p.getId(), h.ordinal(), HeroData.level(p, h), HeroData.kills(p, h), HeroData.uses(p, h),
                h == Hero.SURYA && p.getAbilities().flying);
    }

    public static void sync(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), snapshot(p));
    }

    public static void syncTo(ServerPlayer target, ServerPlayer watcher) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), snapshot(target));
    }

    public static void anim(ServerPlayer p, int anim) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Anim(p.getId(), anim));
    }

    public static void openSelect(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenSelect());
    }

    public static void send(int type, int value) {
        CHANNEL.sendToServer(new Action(type, value));
    }
}
