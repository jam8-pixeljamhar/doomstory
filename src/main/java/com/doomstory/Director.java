package com.doomstory;

import com.doomstory.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Runs a scene as a timeline of actions, one server tick at a time. */
@Mod.EventBusSubscriber(modid = DoomStory.MODID)
public class Director {
    public static boolean cinematicCamera = true;
    public static int lastScene = 0;

    private static final TreeMap<Integer, List<Runnable>> timeline = new TreeMap<>();
    private static final List<FallingBlockEntity> debris = new ArrayList<>();
    private static ServerLevel level;
    private static ServerPlayer player;
    private static BlockPos origin;
    private static DoomVillain doom;
    private static int tick, endTick;
    private static boolean running;
    private static Long savedDayTime;
    private static int descentStart = -1, skyStart = -1;

    private static final int DESCENT_TICKS = 100, SKY_TICKS = 40;
    private static final double DOOM_X = 8.0, DOOM_Z = 6.5, DOOM_TOP = 24.0;

    public static boolean isRunning() {
        return running;
    }

    private static void at(int t, Runnable action) {
        timeline.computeIfAbsent(t, k -> new ArrayList<>()).add(action);
    }

    /** World position of a point relative to the house. */
    private static Vec3 rel(double x, double y, double z) {
        return new Vec3(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
    }

    private static void shot(Vec3 from, Vec3 to, Vec3 lookFrom, Vec3 lookTo, int ticks) {
        if (cinematicCamera) Net.shot(player, from, to, lookFrom, lookTo, ticks);
    }

    private static void line(int number, String speaker, String text) {
        Net.subtitle(player, speaker, text, "voice.s1_line" + number, Timing.ticks(number));
    }

    private static void movePlayer(double x, double z, float yaw) {
        Vec3 p = rel(x, 1, z);
        player.teleportTo(level, p.x, p.y, p.z, yaw, 0f);
    }

    public static void scene1(ServerPlayer who, BlockPos houseOrigin) {
        reset(who, false);
        level = who.serverLevel();
        player = who;
        origin = houseOrigin;
        tick = 0;
        running = true;
        lastScene = 1;
        savedDayTime = level.getDayTime();
        level.setDayTime(savedDayTime - Math.floorMod(savedDayTime, 24000L) + 6000L);
        sendTime();
        Net.scene(player, true);
        movePlayer(8.0, 11.7, 0f);

        int t = 20;
        // 1. Proud owner in front of the house
        at(1, () -> shot(rel(10, 4, 25), rel(8.5, 3.5, 19), rel(8, 4, 9), rel(8, 3, 11), 20 + Timing.ticks(1)));
        at(t, () -> line(1, "Aap", "Doston, 47 din! Poore 47 din laga kar ye ghar banaya hai. "
                + "Ab is duniya mein koi takat ise hila nahi sakti."));
        t += Timing.ticks(1) + 10;

        // 2. BOOM
        final int boom = t;
        at(boom - 8, () -> shot(rel(-5, 8, 28), rel(-6, 9, 30), rel(8, 5, 7), rel(8, 9, 7), 40));
        at(boom, Director::blowRoof);
        t += 35;
        at(t, () -> {
            shot(rel(9.5, 2.8, 15.5), rel(8.6, 2.7, 14), rel(8, 2.5, 11.7), rel(8, 2.6, 11.7), Timing.ticks(2));
            line(2, "Aap", "...Main ne “koi takat” bola tha, challenge nahi diya tha!");
        });
        t += Timing.ticks(2) + 5;

        // 3. Sky turns black
        final int sky = t;
        at(sky, () -> {
            skyStart = sky;
            Net.sky(player, 0.02f, 0.0f, 0.04f, SKY_TICKS);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 600, 0, false, false, false));
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 8, 8, 6, 4f, 0.7f);
            shot(rel(8, 2, 22), rel(8, 2, 22), rel(8, 4, 8), rel(8, 18, 7), SKY_TICKS);
        });
        t += SKY_TICKS;

        // 4. The villain descends through the missing roof
        final int down = t;
        at(down, () -> {
            doom = Registry.DOOM.get().create(level);
            Vec3 p = rel(DOOM_X, DOOM_TOP, DOOM_Z);
            doom.moveTo(p.x, p.y, p.z, 0f, 0f);
            face(0f);
            doom.setAnim(DoomVillain.FLY);
            level.addFreshEntity(doom);
            descentStart = down;
            movePlayer(8.0, 11.7, 180f);
            shot(rel(13, 2, 23), rel(10, 12, 17), rel(8, DOOM_TOP, DOOM_Z), rel(8, 2.5, DOOM_Z), DESCENT_TICKS);
        });
        t += DESCENT_TICKS;
        at(t, () -> {
            descentStart = -1;
            doom.setAnim(DoomVillain.LAND);
            sound(SoundEvents.GENERIC_EXPLODE, DOOM_X, 1, DOOM_Z, 0.8f, 1.6f);
            Vec3 p = rel(DOOM_X, 1.1, DOOM_Z);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, 30, 1.0, 0.1, 1.0, 0.02);
        });
        t += 12;

        // 5. Doom speaks
        at(t, () -> {
            doom.setAnim(DoomVillain.TALK);
            shot(rel(8.6, 2.6, 9.6), rel(8.2, 2.7, 8.8), rel(8, 2.8, DOOM_Z), rel(8, 2.9, DOOM_Z), Timing.ticks(3));
            line(3, "Doom", "DOOM aa chuka hai!");
        });
        t += Timing.ticks(3) + 10;

        // 6. Reply
        at(t, () -> {
            doom.setAnim(DoomVillain.IDLE);
            shot(rel(10, 3.0, 4.2), rel(9.6, 2.9, 4.8), rel(8, 2.3, 11.7), rel(8, 2.3, 11.7), Timing.ticks(4));
            line(4, "Aap", "Bhai DOOM bahar se bhi aa sakta tha, chhat se aana zaroori tha?");
        });
        t += Timing.ticks(4) + 20;

        endTick = t;
        at(endTick, Director::finish);
    }

    private static void face(float yaw) {
        doom.setYRot(yaw);
        doom.setYHeadRot(yaw);
        doom.setYBodyRot(yaw);
    }

    private static void sound(net.minecraft.sounds.SoundEvent s, double x, double y, double z, float vol, float pitch) {
        Vec3 p = rel(x, y, z);
        level.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    private static void blowRoof() {
        House.Data data = House.data(level);
        data.blown = true;
        data.setDirty();
        Vec3 centre = rel(8, House.ROOF_Y, 6.5);
        for (int y = House.SIZE.getY() - 1; y >= House.ROOF_Y; y--) {
            for (int x = 0; x < House.SIZE.getX(); x++) {
                for (int z = 0; z < House.SIZE.getZ(); z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (!House.isRoofBlock(level, pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
                    block.dropItem = false;
                    block.disableDrop(); // vanish on landing instead of littering the set
                    Vec3 out = Vec3.atCenterOf(pos).subtract(centre).multiply(1, 0, 1).normalize();
                    block.setDeltaMovement(
                            out.x * 0.5 + (level.random.nextDouble() - 0.5) * 0.4,
                            0.8 + level.random.nextDouble() * 0.7,
                            out.z * 0.5 + (level.random.nextDouble() - 0.5) * 0.4);
                    block.hurtMarked = true;
                    debris.add(block);
                }
            }
        }
        for (int x = 3; x <= 13; x += 5) {
            Vec3 p = rel(x, House.ROOF_Y + 1, 6.5);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 80, 2, 1, 2, 0.1);
        }
        sound(SoundEvents.GENERIC_EXPLODE, 8, House.ROOF_Y, 6, 6f, 0.8f);
    }

    private static void sendTime() {
        player.connection.send(new ClientboundSetTimePacket(level.getGameTime(), level.getDayTime(),
                level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)));
    }

    /** Ends the camera and HUD hiding but leaves the set as it is, ready for the next scene. */
    private static void finish() {
        running = false;
        Net.scene(player, false);
    }

    /**
     * Puts everything back for a retake. The house is re-placed if the roof is off,
     * or always when forceRestore is true, so unsaved edits survive a scene start.
     */
    public static void reset(ServerPlayer who, boolean forceRestore) {
        running = false;
        if (forceRestore) lastScene = 0;
        timeline.clear();
        descentStart = -1;
        skyStart = -1;
        debris.forEach(FallingBlockEntity::discard);
        debris.clear();
        if (doom != null) doom.discard();
        doom = null;
        ServerLevel where = who.serverLevel();
        where.getEntities(Registry.DOOM.get(), e -> true).forEach(DoomVillain::discard);
        if (savedDayTime != null) {
            where.setDayTime(savedDayTime);
            savedDayTime = null;
            who.removeEffect(MobEffects.NIGHT_VISION);
        }
        House.Data data = House.data(where);
        if (data.origin != null && (forceRestore || data.blown) && House.restore(where, data.origin)) {
            data.blown = false;
            data.setDirty();
        }
        Net.reset(who);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !running) return;
        tick++;
        Map.Entry<Integer, List<Runnable>> first;
        while (running && (first = timeline.firstEntry()) != null && first.getKey() <= tick) {
            timeline.pollFirstEntry();
            first.getValue().forEach(Runnable::run);
        }
        if (skyStart >= 0 && tick - skyStart <= SKY_TICKS) {
            long noon = level.getDayTime() - Math.floorMod(level.getDayTime(), 24000L) + 6000L;
            level.setDayTime(noon + (12000L * (tick - skyStart)) / SKY_TICKS);
            sendTime();
        }
        if (descentStart >= 0 && doom != null) {
            double f = Math.min(1.0, (tick - descentStart) / (double) DESCENT_TICKS);
            double eased = f * f * (3 - 2 * f);
            Vec3 p = rel(DOOM_X, DOOM_TOP + (1.0 - DOOM_TOP) * eased, DOOM_Z);
            doom.setPos(p.x, p.y, p.z);
            face(0f);
            if (tick % 2 == 0) level.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 8, 0.3, 0.1, 0.3, 0.01);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() == player) {
            reset(player, false);
            player = null;
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        running = false;
        timeline.clear();
        debris.clear();
        doom = null;
        player = null;
        savedDayTime = null;
        lastScene = 0;
    }
}
