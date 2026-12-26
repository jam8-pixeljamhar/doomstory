package com.doomstory;

import com.doomstory.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** The engine: a timeline, smooth movement, temporary blocks and clean-up. Scenes.java uses it. */
@Mod.EventBusSubscriber(modid = DoomStory.MODID)
public class Director {
    public static final String TAG = "doomstory";

    public static boolean cinematicCamera = true;
    public static int lastScene = 0;

    static ServerLevel level;
    static ServerPlayer player;
    static BlockPos origin;
    static DoomVillain doom;
    static int tick;

    private static final TreeMap<Integer, List<Runnable>> timeline = new TreeMap<>();
    private static final Map<Entity, Move> moves = new LinkedHashMap<>();
    private static final Map<BlockPos, BlockState> temporary = new LinkedHashMap<>();
    private static boolean running, autoplay;
    private static int nextSceneIn;
    private static Long savedDayTime;
    private static ItemStack savedItem;
    private static int savedSlot;

    private record Move(Vec3 from, Vec3 to, int start, int ticks, double arc, boolean turn) {}

    public static boolean isRunning() {
        return running || nextSceneIn > 0;
    }

    // ---------------------------------------------------------------- control

    public static void start(ServerPlayer who, int scene, boolean playAll) {
        cleanup(who);
        level = who.serverLevel();
        player = who;
        House.Data data = House.data(level);
        origin = data.origin;
        House.restore(level, origin);
        data.dirty = true;
        data.setDirty();

        tick = 0;
        running = true;
        autoplay = playAll;
        lastScene = scene;
        savedDayTime = level.getDayTime();
        time(6000);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Net.scene(player, true);
        int end = Scenes.load(scene);
        at(end, Director::finish);
    }

    private static void finish() {
        running = false;
        if (autoplay && lastScene < Script.SCENES.length) {
            nextSceneIn = 30; // keep the last shot on screen until the next scene starts
        } else {
            Net.scene(player, false);
        }
    }

    /** Removes everything a scene added and puts the sets back. */
    public static void reset(ServerPlayer who) {
        cleanup(who);
        lastScene = 0;
        ServerLevel where = who.serverLevel();
        House.Data data = House.data(where);
        if (data.origin != null && data.complete) {
            House.restore(where, data.origin);
            data.dirty = false;
            data.setDirty();
        }
    }

    private static void cleanup(ServerPlayer who) {
        running = false;
        autoplay = false;
        nextSceneIn = 0;
        timeline.clear();
        moves.clear();
        ServerLevel where = who.serverLevel();
        List<BlockPos> positions = new ArrayList<>(temporary.keySet());
        for (int i = positions.size() - 1; i >= 0; i--) {
            where.setBlock(positions.get(i), temporary.get(positions.get(i)), House.FLAGS);
        }
        temporary.clear();
        List<Entity> old = new ArrayList<>();
        for (Entity e : where.getAllEntities()) {
            if (e != null && (e.getTags().contains(TAG) || e instanceof DoomVillain)) old.add(e);
        }
        old.forEach(Entity::discard);
        doom = null;
        if (savedItem != null) {
            who.getInventory().setItem(savedSlot, savedItem);
            savedItem = null;
        }
        if (savedDayTime != null) {
            where.setDayTime(savedDayTime);
            savedDayTime = null;
            who.removeEffect(MobEffects.NIGHT_VISION);
        }
        Net.reset(who);
    }

    // ---------------------------------------------------------------- helpers for scenes

    static void at(int t, Runnable action) {
        timeline.computeIfAbsent(t, k -> new ArrayList<>()).add(action);
    }

    /** Point relative to the house origin. */
    static Vec3 P(double x, double y, double z) {
        return new Vec3(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
    }

    /** Point relative to the castle; h = 0 means standing on the castle floor. */
    static Vec3 C(double x, double h, double z) {
        return P(36 + x, 7 + h, -8 + z);
    }

    static void shot(Vec3 from, Vec3 to, Vec3 lookFrom, Vec3 lookTo, int ticks) {
        if (cinematicCamera) Net.shot(player, from, to, lookFrom, lookTo, ticks);
    }

    static void still(Vec3 from, Vec3 look, int ticks) {
        shot(from, from, look, look, ticks);
    }

    /** Schedules a subtitle line at time t and returns the time the next thing can start. */
    static int talk(int t, int scene, int line) {
        int length = Timing.ticks(scene, line);
        at(t, () -> {
            String[] l = Script.SCENES[scene - 1][line - 1];
            Net.subtitle(player, l[0], l[1], "voice.s" + scene + "_line" + line, length);
        });
        return t + length + 8;
    }

    static <T extends Entity> T spawn(T entity, Vec3 pos, float yaw) {
        entity.moveTo(pos.x, pos.y, pos.z, yaw, 0f);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        entity.addTag(TAG);
        level.addFreshEntity(entity);
        return entity;
    }

    static DoomVillain spawnDoom(Vec3 pos, float yaw, int anim) {
        doom = Registry.DOOM.get().create(level);
        doom.setAnim(anim);
        return spawn(doom, pos, yaw);
    }

    static void face(Entity e, Vec3 target) {
        float yaw = (float) Math.toDegrees(Math.atan2(target.z - e.getZ(), target.x - e.getX())) - 90f;
        turn(e, yaw);
    }

    private static void turn(Entity e, float yaw) {
        e.setYRot(yaw);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
    }

    /** Glide an entity to a point. arc adds height in the middle of the path. */
    static void move(Entity e, Vec3 to, int ticks, double arc, boolean turnToPath) {
        moves.put(e, new Move(e.position(), to, tick, Math.max(1, ticks), arc, turnToPath));
    }

    static void movePlayer(Vec3 pos, float yaw) {
        player.teleportTo(level, pos.x, pos.y, pos.z, yaw, 0f);
    }

    /** Smooth walk (done on the client), then the server is moved to the same spot. */
    static void walkPlayer(Vec3 from, Vec3 to, int ticks, float yaw) {
        Net.walk(player, from, to, ticks, yaw);
        at(tick + ticks + 1, () -> movePlayer(to, yaw));
    }

    /** A block that is undone at the next scene or reset. */
    static void temp(BlockPos pos, BlockState state) {
        temporary.putIfAbsent(pos, level.getBlockState(pos));
        level.setBlock(pos, state, House.FLAGS);
        level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), 2);
    }

    static BlockPos pos(Vec3 v) {
        return BlockPos.containing(v);
    }

    /** Turns a block into flying debris that vanishes when it lands. */
    static void launch(BlockPos pos, Vec3 velocity) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
        block.dropItem = false;
        block.disableDrop();
        block.addTag(TAG);
        block.setDeltaMovement(velocity);
        block.hurtMarked = true;
    }

    static void particles(ParticleOptions type, Vec3 p, int count, double spread, double speed) {
        level.sendParticles(type, p.x, p.y, p.z, count, spread, spread, spread, speed);
    }

    static void sound(SoundEvent sound, Vec3 p, float volume, float pitch) {
        level.playSound(null, p.x, p.y, p.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static void giveItem(ItemStack stack) {
        if (savedItem == null) {
            savedSlot = player.getInventory().selected;
            savedItem = player.getMainHandItem().copy();
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    static void time(long dayTime) {
        level.setDayTime(level.getDayTime() - Math.floorMod(level.getDayTime(), 24000L) + dayTime);
        player.connection.send(new ClientboundSetTimePacket(level.getGameTime(), level.getDayTime(),
                level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)));
    }

    static void nightVision() {
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 600, 0, false, false, false));
    }

    // ---------------------------------------------------------------- events

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (nextSceneIn > 0 && --nextSceneIn == 0) {
            start(player, lastScene + 1, true);
            return;
        }
        if (!running) return;
        tick++;
        Map.Entry<Integer, List<Runnable>> first;
        while (running && (first = timeline.firstEntry()) != null && first.getKey() <= tick) {
            timeline.pollFirstEntry();
            first.getValue().forEach(Runnable::run);
        }
        moves.entrySet().removeIf(entry -> {
            Entity e = entry.getKey();
            Move m = entry.getValue();
            double f = Math.min(1.0, (tick - m.start()) / (double) m.ticks());
            Vec3 p = m.from().lerp(m.to(), f);
            if (m.turn() && m.to().subtract(m.from()).horizontalDistanceSqr() > 0.25) face(e, m.to());
            e.setPos(p.x, p.y + Math.sin(Math.PI * f) * m.arc(), p.z);
            return f >= 1.0 || e.isRemoved();
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() == player) {
            cleanup(player);
            player = null;
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        running = false;
        autoplay = false;
        nextSceneIn = 0;
        timeline.clear();
        moves.clear();
        temporary.clear();
        doom = null;
        player = null;
        savedDayTime = null;
        savedItem = null;
        lastScene = 0;
    }
}
