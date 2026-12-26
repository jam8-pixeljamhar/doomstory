package com.doomstory.net;

import com.doomstory.DoomStory;
import com.doomstory.client.ClientScene;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Server to client messages: camera, subtitles, sky colour. */
public class Net {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DoomStory.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Shot(Vec3 from, Vec3 to, Vec3 lookFrom, Vec3 lookTo, int ticks) {}
    public record Subtitle(String speaker, String text, String sound, int ticks) {}
    public record Sky(float r, float g, float b, int fadeTicks) {}
    public record Scene(boolean active) {}
    public record Reset() {}

    public static void register() {
        CHANNEL.registerMessage(0, Shot.class, (m, b) -> {
            vec(b, m.from()); vec(b, m.to()); vec(b, m.lookFrom()); vec(b, m.lookTo()); b.writeVarInt(m.ticks());
        }, b -> new Shot(vec(b), vec(b), vec(b), vec(b), b.readVarInt()),
                (m, ctx) -> client(ctx, () -> ClientScene.shot(m)));
        CHANNEL.registerMessage(1, Subtitle.class, (m, b) -> {
            b.writeUtf(m.speaker()); b.writeUtf(m.text()); b.writeUtf(m.sound()); b.writeVarInt(m.ticks());
        }, b -> new Subtitle(b.readUtf(), b.readUtf(), b.readUtf(), b.readVarInt()),
                (m, ctx) -> client(ctx, () -> ClientScene.subtitle(m)));
        CHANNEL.registerMessage(2, Sky.class, (m, b) -> {
            b.writeFloat(m.r()); b.writeFloat(m.g()); b.writeFloat(m.b()); b.writeVarInt(m.fadeTicks());
        }, b -> new Sky(b.readFloat(), b.readFloat(), b.readFloat(), b.readVarInt()),
                (m, ctx) -> client(ctx, () -> ClientScene.sky(m)));
        CHANNEL.registerMessage(3, Scene.class, (m, b) -> b.writeBoolean(m.active()),
                b -> new Scene(b.readBoolean()),
                (m, ctx) -> client(ctx, () -> ClientScene.scene(m.active())));
        CHANNEL.registerMessage(4, Reset.class, (m, b) -> {}, b -> new Reset(),
                (m, ctx) -> client(ctx, ClientScene::reset));
    }

    private static void client(Supplier<NetworkEvent.Context> ctx, Runnable action) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> action.run()));
        ctx.get().setPacketHandled(true);
    }

    private static void vec(FriendlyByteBuf b, Vec3 v) {
        b.writeDouble(v.x);
        b.writeDouble(v.y);
        b.writeDouble(v.z);
    }

    private static Vec3 vec(FriendlyByteBuf b) {
        return new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
    }

    private static void send(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void shot(ServerPlayer p, Vec3 from, Vec3 to, Vec3 lookFrom, Vec3 lookTo, int ticks) {
        send(p, new Shot(from, to, lookFrom, lookTo, ticks));
    }

    public static void subtitle(ServerPlayer p, String speaker, String text, String sound, int ticks) {
        send(p, new Subtitle(speaker, text, sound, ticks));
    }

    public static void sky(ServerPlayer p, float r, float g, float b, int fadeTicks) {
        send(p, new Sky(r, g, b, fadeTicks));
    }

    public static void scene(ServerPlayer p, boolean active) {
        send(p, new Scene(active));
    }

    public static void reset(ServerPlayer p) {
        send(p, new Reset());
    }
}
