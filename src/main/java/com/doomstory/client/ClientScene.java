package com.doomstory.client;

import com.doomstory.DoomStory;
import com.doomstory.net.Net;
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
        if (subtitle == null) return;
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int width = g.guiWidth();
        List<FormattedCharSequence> lines =
                font.split(Component.literal(subtitle.text()), Math.min(320, width - 40));
        int height = (lines.size() + 1) * 11 + 8;
        int top = g.guiHeight() - height - 28;
        int half = font.width(subtitle.speaker()) / 2;
        for (FormattedCharSequence line : lines) half = Math.max(half, font.width(line) / 2);
        g.fill(width / 2 - half - 8, top, width / 2 + half + 8, top + height, 0xA0000000);
        int colour = subtitle.speaker().equals("Doom") ? 0xFFFF5555 : 0xFFFFDD55;
        g.drawCenteredString(font, subtitle.speaker(), width / 2, top + 5, colour);
        int y = top + 17;
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, width / 2 - font.width(line) / 2, y, 0xFFFFFFFF);
            y += 11;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }
}
