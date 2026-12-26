package com.doomstory.client;

import com.doomstory.DoomStory;
import com.doomstory.net.Net;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = DoomStory.MODID, value = Dist.CLIENT)
public class ClientScene {
    private static boolean sceneActive;
    private static ArmorStand camera;
    private static CameraType previousView;
    private static Net.Shot shot;
    private static int shotAge;

    private static Net.Subtitle subtitle;
    private static int subtitleTicks;
    private static SoundInstance voice;

    private static Net.Sky sky;
    private static int skyAge;

    private static Net.Walk walk;
    private static int walkAge;
    private static SoundInstance music;
    private static Net.Note note;
    private static int noteTicks;

    public static void walk(Net.Walk next) {
        walk = next;
        walkAge = 0;
    }

    public static void music(boolean play) {
        Minecraft mc = Minecraft.getInstance();
        if (music != null) mc.getSoundManager().stop(music);
        music = null;
        if (!play) return;
        music = SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                new ResourceLocation(DoomStory.MODID, "music.emotional")), 1.0f, 0.8f);
        mc.getSoundManager().play(music);
    }

    public static void note(Net.Note next) {
        note = next;
        noteTicks = next.ticks();
    }

    public static void clearSky() {
        sky = null;
    }

    public static void scene(boolean active) {
        sceneActive = active;
        if (!active) releaseCamera();
    }

    public static void shot(Net.Shot next) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        shot = next;
        shotAge = 0;
        boolean fresh = camera == null;
        if (fresh) {
            // Lives only on this client and is never added to the world
            camera = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            camera.setInvisible(true);
            previousView = mc.options.getCameraType();
        }
        moveCamera(true); // cut, don't glide, to the new shot
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(camera);
    }

    private static void moveCamera(boolean cut) {
        float f = Mth.clamp(shotAge / (float) Math.max(1, shot.ticks()), 0f, 1f);
        float e = f * f * (3 - 2 * f);
        Vec3 pos = shot.from().lerp(shot.to(), e);
        Vec3 d = shot.lookFrom().lerp(shot.lookTo(), e).subtract(pos);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        // Keep yaw continuous so it never spins the long way round
        if (!cut) yaw = camera.getYRot() + Mth.wrapDegrees(yaw - camera.getYRot());

        double y = pos.y - camera.getEyeHeight();
        double oldX = cut ? pos.x : camera.getX();
        double oldY = cut ? y : camera.getY();
        double oldZ = cut ? pos.z : camera.getZ();
        float oldYaw = cut ? yaw : camera.getYRot();
        float oldPitch = cut ? pitch : camera.getXRot();

        camera.setPos(pos.x, y, pos.z);
        camera.xo = camera.xOld = oldX;
        camera.yo = camera.yOld = oldY;
        camera.zo = camera.zOld = oldZ;
        camera.setYRot(yaw);
        camera.setXRot(pitch);
        camera.setYHeadRot(yaw);
        camera.yRotO = oldYaw;
        camera.yHeadRotO = oldYaw;
        camera.xRotO = oldPitch;
    }

    private static void releaseCamera() {
        if (camera == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.setCameraEntity(mc.player);
        if (previousView != null) mc.options.setCameraType(previousView);
        camera = null;
        shot = null;
    }

    public static void subtitle(Net.Subtitle next) {
        stopVoice();
        subtitle = next;
        subtitleTicks = next.ticks();
        voice = SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                new ResourceLocation(DoomStory.MODID, next.sound())), 1.0f, 1.0f);
        Minecraft.getInstance().getSoundManager().play(voice);
    }

    private static void stopVoice() {
        if (voice != null) Minecraft.getInstance().getSoundManager().stop(voice);
        voice = null;
    }

    public static void sky(Net.Sky next) {
        sky = next;
        skyAge = 0;
    }

    public static void reset() {
        sceneActive = false;
        releaseCamera();
        stopVoice();
        subtitle = null;
        subtitleTicks = 0;
        sky = null;
        walk = null;
        note = null;
        noteTicks = 0;
        music(false);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || Minecraft.getInstance().isPaused()) return;
        if (camera != null && shot != null) {
            shotAge++;
            moveCamera(false);
        }
        if (subtitleTicks > 0 && --subtitleTicks == 0) subtitle = null;
        if (sky != null) skyAge++;
        if (noteTicks > 0 && --noteTicks == 0) note = null;
    }

    // Runs after the player's own tick so the walk is drawn smoothly
    @SubscribeEvent
    public static void afterTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || walk == null || mc.player == null || mc.isPaused()) return;
        walkAge++;
        double f = Math.min(1.0, walkAge / (double) Math.max(1, walk.ticks()));
        Vec3 p = walk.from().lerp(walk.to(), f);
        double step = walk.to().distanceTo(walk.from()) / Math.max(1, walk.ticks());
        mc.player.setPos(p.x, p.y, p.z);
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.setYRot(walk.yaw());
        mc.player.setXRot(0f);
        mc.player.yBodyRot = walk.yaw();
        mc.player.yHeadRot = walk.yaw();
        mc.player.walkAnimation.update((float) Math.min(1.0, step * 6), 0.4f);
        if (f >= 1.0) walk = null;
    }

    // Paints the whole sky in one colour (the dark red of the final fight)
    @SubscribeEvent
    public static void onSky(RenderLevelStageEvent event) {
        if (sky == null || !sky.dome() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        float a = Mth.clamp(skyAge / (float) Math.max(1, sky.fadeTicks()), 0f, 1f);
        Matrix4f m = event.getPoseStack().last().pose();
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float s = 40f;
        float[][] corners = {
                {-s, -s, -s}, {s, -s, -s}, {s, -s, s}, {-s, -s, s},
                {-s, s, -s}, {s, s, -s}, {s, s, s}, {-s, s, s}};
        int[][] faces = {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 2, 6, 7}, {0, 3, 7, 4}, {1, 2, 6, 5}};
        for (int[] face : faces) {
            for (int i : face) {
                buf.vertex(m, corners[i][0], corners[i][1], corners[i][2])
                        .color(sky.r(), sky.g(), sky.b(), a).endVertex();
            }
        }
        tess.end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.ComputeFogColor event) {
        if (sky == null) return;
        float f = Mth.clamp(skyAge / (float) Math.max(1, sky.fadeTicks()), 0f, 1f);
        event.setRed(Mth.lerp(f, event.getRed(), sky.r()));
        event.setGreen(Mth.lerp(f, event.getGreen(), sky.g()));
        event.setBlue(Mth.lerp(f, event.getBlue(), sky.b()));
    }

    // Clean picture while a scene plays: no hotbar, crosshair, chat or hand
    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (sceneActive) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (sceneActive) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        if (note != null) drawNote(g, font);
        if (subtitle == null) return;
        int width = g.guiWidth();
        List<FormattedCharSequence> lines =
                font.split(Component.literal(subtitle.text()), Math.min(320, width - 40));
        int height = (lines.size() + 1) * 11 + 8;
        int top = g.guiHeight() - height - 28;
        int half = font.width(subtitle.speaker()) / 2;
        for (FormattedCharSequence line : lines) half = Math.max(half, font.width(line) / 2);
        g.fill(width / 2 - half - 8, top, width / 2 + half + 8, top + height, 0xA0000000);
        int colour = subtitle.speaker().startsWith("Doom") ? 0xFFFF5555 : 0xFFFFDD55;
        g.drawCenteredString(font, subtitle.speaker(), width / 2, top + 5, colour);
        int y = top + 17;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, width / 2 - font.width(line) / 2, y, 0xFFFFFFFF);
            y += 11;
        }
    }

    // The little parchment from the last scene
    private static void drawNote(GuiGraphics g, Font font) {
        List<FormattedCharSequence> lines = font.split(Component.literal(note.text()), 150);
        int w = 180, h = lines.size() * 12 + 50;
        int x = g.guiWidth() / 2 - w / 2, y = g.guiHeight() / 2 - h / 2 - 20;
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF6B4A23);
        g.fill(x, y, x + w, y + h, 0xFFE9D5A1);
        int row = y + 25;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, g.guiWidth() / 2 - font.width(line) / 2, row, 0xFF3B2A14, false);
            row += 12;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }
}
