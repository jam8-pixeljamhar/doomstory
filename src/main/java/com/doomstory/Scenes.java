package com.doomstory;

import com.doomstory.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.doomstory.Director.*;

/** The six scenes of the script. Times are in ticks (20 = 1 second). */
public class Scenes {
    /** Schedules a scene and returns its end time. */
    static int load(int scene) {
        return switch (scene) {
            case 1 -> hook();
            case 2 -> meeting();
            case 3 -> job();
            case 4 -> plans();
            case 5 -> fight();
            default -> ending();
        };
    }

    // ================================================================ 1. Hook
    private static int hook() {
        movePlayer(P(8, 1, 11.7), 0f);
        int t = 20;
        at(1, () -> shot(P(10, 4, 25), P(8.5, 3.5, 19), P(8, 4, 9), P(8, 3, 11), 20 + Timing.ticks(1, 1)));
        t = talk(t, 1, 1) + 2;

        final int boom = t;
        at(boom - 8, () -> shot(P(-5, 8, 28), P(-6, 9, 30), P(8, 5, 7), P(8, 9, 7), 40));
        at(boom, () -> removeRoof(true));
        t += 35;
        at(t, () -> shot(P(9.5, 2.8, 15.5), P(8.6, 2.7, 14), P(8, 2.5, 11.7), P(8, 2.6, 11.7), Timing.ticks(1, 2)));
        t = talk(t, 1, 2);

        final int sky = t;
        at(sky, () -> {
            Net.sky(player, 0.02f, 0.0f, 0.04f, 40, false);
            nightVision();
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, P(8, 8, 6), 4f, 0.7f);
            still(P(8, 2, 22), P(8, 14, 7), 40);
        });
        for (int i = 1; i <= 40; i++) {
            final int step = i;
            at(sky + i, () -> time(6000 + 300L * step));
        }
        t += 40;

        final int down = t;
        at(down, () -> {
            spawnDoom(P(8, 24, 6.5), 0f, DoomVillain.FLY);
            move(doom, P(8, 1, 6.5), 100, 0, false);
            movePlayer(P(8, 1, 11.7), 180f);
            shot(P(13, 2, 23), P(10, 12, 17), P(8, 24, 6.5), P(8, 2.5, 6.5), 100);
        });
        for (int i = 2; i < 100; i += 2) {
            at(down + i, () -> particles(ParticleTypes.SMOKE, doom.position(), 8, 0.3, 0.01));
        }
        t += 101;
        at(t, () -> {
            doom.setAnim(DoomVillain.LAND);
            sound(SoundEvents.GENERIC_EXPLODE, P(8, 1, 6.5), 0.8f, 1.6f);
            particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, P(8, 1.1, 6.5), 30, 0.8, 0.02);
        });
        t += 12;

        at(t, () -> {
            doom.setAnim(DoomVillain.TALK);
            shot(P(8.6, 2.6, 9.6), P(8.2, 2.7, 8.8), P(8, 2.8, 6.5), P(8, 2.9, 6.5), Timing.ticks(1, 3));
        });
        t = talk(t, 1, 3);
        at(t, () -> {
            doom.setAnim(DoomVillain.IDLE);
            shot(P(10, 3.0, 4.2), P(9.6, 2.9, 4.8), P(8, 2.3, 11.7), P(8, 2.3, 11.7), Timing.ticks(1, 4));
        });
        return talk(t, 1, 4) + 15;
    }

    // ================================================================ 2. First meeting
    private static int meeting() {
        removeRoof(false);
        movePlayer(P(8, 1, 8.5), 180f);
        spawnDoom(P(8, 1, 4.5), 0f, DoomVillain.IDLE);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(Enchantments.SHARPNESS, 5);
        giveItem(sword);

        Vec3 doomShot = P(9.0, 2.8, 7.2), doomLook = P(8, 2.8, 4.5);
        Vec3 aapShot = P(6.6, 2.9, 5.2), aapLook = P(8, 2.3, 8.5);
        Vec3 wide = P(12.3, 4.5, 9.3), wideLook = P(7.5, 2, 6);

        int t = 10;
        at(t, () -> { doom.setAnim(DoomVillain.TALK); shot(doomShot, P(8.7, 2.8, 6.8), doomLook, doomLook, 70); });
        t = talk(t, 2, 1);
        at(t, () -> { doom.setAnim(DoomVillain.IDLE); still(aapShot, aapLook, 80); });
        t = talk(t, 2, 2);
        at(t, () -> { doom.setAnim(DoomVillain.TALK); still(doomShot, doomLook, 60); });
        t = talk(t, 2, 3);
        at(t, () -> { doom.setAnim(DoomVillain.IDLE); still(wide, wideLook, 60); });
        t = talk(t, 2, 4);

        at(t, () -> {
            doom.setAnim(DoomVillain.POINT);
            sound(SoundEvents.EVOKER_CAST_SPELL, doom.position(), 2f, 1f);
            shot(P(11, 2.6, 6.5), P(10.4, 2.5, 6.5), P(8, 2.3, 6.5), P(8, 2.3, 7), 50);
        });
        for (int i = 8; i < 32; i += 2) {
            final double f = (i - 8) / 24.0;
            at(t + i, () -> particles(ParticleTypes.WITCH, P(7.6, 2.4, 5.2).lerp(P(8.3, 2.0, 8.2), f), 6, 0.08, 0));
        }
        t += 34;
        at(t, () -> {
            ItemStack carrot = new ItemStack(Items.CARROT);
            carrot.setHoverName(Component.literal("Gajar (Vitamin A)"));
            giveItem(carrot);
            sound(SoundEvents.ITEM_PICKUP, player.position(), 2f, 0.6f);
            particles(ParticleTypes.HAPPY_VILLAGER, P(8.3, 2.0, 8.2), 25, 0.3, 0);
            still(P(7.0, 2.4, 6.6), P(8.4, 2.0, 8.4), 60);
        });
        t = talk(t + 10, 2, 5);
        at(t, () -> { doom.setAnim(DoomVillain.TALK); still(doomShot, doomLook, 50); });
        return talk(t, 2, 6) + 15;
    }

    // ================================================================ 3. The job
    private static int job() {
        removeRoof(false);
        // Aap in a cage
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        for (int x = 21; x <= 23; x++) {
            for (int z = 15; z <= 17; z++) {
                if (x == 22 && z == 16) continue;
                for (int y = 0; y <= 2; y++) temp(pos(C(x, y, z)), bars);
            }
        }
        movePlayer(C(22.5, 0, 16.5), 180f);
        spawnDoom(C(19.5, 0, 12), 0f, DoomVillain.IDLE);
        face(doom, C(22.5, 0, 16.5));

        Vec3 doomShot = C(21.8, 2.2, 14.2), doomLook = C(19.5, 1.8, 12);
        Vec3 aapShot = C(19.8, 2.2, 13.5), aapLook = C(22.5, 1.3, 16.5);

        int t = 10;
        at(1, () -> shot(C(34, 12, 34), C(28, 7, 26), C(16, 2, 10), C(21, 1, 14), 80));
        t = 80;
        at(t, () -> { doom.setAnim(DoomVillain.TALK); still(doomShot, doomLook, 70); });
        t = talk(t, 3, 1);
        at(t, () -> { doom.setAnim(DoomVillain.IDLE); still(aapShot, aapLook, 50); });
        t = talk(t, 3, 2);
        at(t, () -> { doom.setAnim(DoomVillain.TALK); still(doomShot, doomLook, 50); });
        t = talk(t, 3, 3);
        at(t, () -> { doom.setAnim(DoomVillain.IDLE); still(aapShot, aapLook, 50); });
        t = talk(t, 3, 4) + 10;

        // Time-lapse: one layer every 2 ticks
        final int lapse = t;
        at(lapse, () -> shot(P(80, 8, 70), P(104, 55, 90), P(92, 10, 2), P(92, 52, 2), 220));
        for (int y = 0; y < 100; y++) {
            final int layer = y;
            at(lapse + 5 + y * 2, () -> {
                statueLayer(layer);
                if (layer % 6 == 0) sound(SoundEvents.STONE_PLACE, P(92, layer + 1, 2), 6f, 0.8f);
            });
        }
        t = lapse + 230;

        at(t, () -> {
            move(doom, C(30, 14, 30), 1, 0, false);
            doom.setAnim(DoomVillain.FLY);
        });
        at(t + 3, () -> {
            face(doom, P(92, 88, 8));
            shot(P(92, 70, 55), P(92, 86, 34), P(92, 86, 7), P(92, 88, 7), 60);
        });
        t += 45;
        at(t, () -> {
            face(doom, C(36, 14, 36));
            doom.setAnim(DoomVillain.TALK);
            still(C(33, 15.8, 33), C(30, 15.6, 30), 50);
        });
        t = talk(t, 3, 5);
        at(t, () -> still(aapShot, aapLook, 60));
        t = talk(t, 3, 6);

        final int blast = t;
        at(blast, () -> {
            face(doom, P(92, 50, 2));
            doom.setAnim(DoomVillain.BLAST);
            sound(SoundEvents.EVOKER_PREPARE_ATTACK, doom.position(), 4f, 0.7f);
            shot(P(52, 30, 75), P(48, 34, 80), P(72, 20, 4), P(76, 30, 4), 90);
        });
        for (int i = 10; i < 30; i++) {
            final double f = (i - 10) / 19.0;
            at(blast + i, () -> particles(ParticleTypes.FLAME, doom.position().add(0, 1.5, 0).lerp(P(92, 50, 6), f), 40, 0.8, 0.02));
        }
        at(blast + 30, () -> {
            blowStatue();
            damageCastle(true);
        });
        t = blast + 110;

        at(t, () -> {
            move(doom, C(12, 0, 16), 1, 0, false);
            doom.setAnim(DoomVillain.IDLE);
        });
        at(t + 3, () -> {
            face(doom, C(16, 0, 26));
            doom.setAnim(DoomVillain.TALK);
            shot(C(14, 2.5, 21), C(13, 2.3, 20), C(12, 1.8, 16), C(12, 1.8, 16), 80);
        });
        return talk(t + 3, 3, 7) + 20;
    }

    // ================================================================ 4. Jugaad plans
    private static int plans() {
        removeRoof(false);
        damageCastle(false);
        time(18000);
        nightVision();

        movePlayer(C(16.5, -6, 33), 180f);
        int t = 5;
        at(1, () -> shot(C(23, -2, 38), C(21, -3, 36), C(16.5, -4, 30), C(16.5, -4, 30), 120));
        at(5, () -> walkPlayer(C(16.5, -6, 33), C(16.5, -6, 30.5), 50, 180f));
        at(60, () -> still(C(21, -3.5, 31.5), C(16.5, -4.6, 30.5), 90));
        t = talk(60, 4, 1) + 10;

        // ---- Plan A: TNT and force field
        final int a = t;
        at(a, () -> {
            movePlayer(C(16.5, 0, 23), 180f);
            spawnDoom(C(12.5, 0, 16), 0f, DoomVillain.IDLE);
            face(doom, C(16.5, 0, 23));
            for (int x = 11; x <= 13; x++) temp(pos(C(x, 0, 18)), Blocks.TNT.defaultBlockState());
            shot(C(22, 5, 25), C(21, 4, 24), C(13, 1, 18), C(13, 1, 17), 90);
        });
        final List<PrimedTnt> bombs = new ArrayList<>();
        at(a + 30, () -> {
            for (int x = 11; x <= 13; x++) {
                temp(pos(C(x, 0, 18)), Blocks.AIR.defaultBlockState());
                Vec3 p = C(x + 0.5, 0, 18.5);
                PrimedTnt tnt = new PrimedTnt(level, p.x, p.y, p.z, null);
                tnt.setFuse(200);
                tnt.setDeltaMovement(Vec3.ZERO);
                bombs.add(spawn(tnt, p, 0f));
            }
            sound(SoundEvents.TNT_PRIMED, C(12, 0, 18), 2f, 1f);
        });
        at(a + 50, () -> {
            doom.setAnim(DoomVillain.POINT);
            forceField(C(12.5, 0, 16));
        });
        at(a + 65, () -> {
            for (PrimedTnt tnt : bombs) {
                // Straight flight to Aap in 20 ticks (TNT keeps 98% of its speed each tick)
                Vec3 v = player.position().add(0, 0.3, 0).subtract(tnt.position()).scale(0.02 / (1 - Math.pow(0.98, 20)));
                tnt.setNoGravity(true);
                tnt.setDeltaMovement(v);
                tnt.hurtMarked = true;
            }
            still(C(21, 3, 22), C(14, 1, 20), 60);
        });
        at(a + 85, () -> {
            bombs.forEach(Entity::discard);
            boom(player.position().add(0, 1, 0));
            walkPlayer(C(16.5, 0, 23), C(18.5, 0, 23.5), 8, 150f);
        });
        t = a + 100;
        at(t, () -> still(C(20.5, 1.8, 20.5), C(18.5, 1.3, 23.5), 60));
        t = talk(t, 4, 2) + 10;

        // ---- Plan B: 50 chickens
        final int b = t;
        at(b, () -> {
            unforceField();
            movePlayer(C(9, 0, 22), 210f);
            move(doom, C(16.5, 1, 5.5), 1, 0, false);
            doom.setAnim(DoomVillain.IDLE);
            shot(C(8, 9, 24), C(10, 7, 21), C(15, 0, 12), C(16, 0, 9), 100);
        });
        for (int i = 0; i < 50; i++) {
            final int n = i;
            at(b + 5 + i, () -> {
                face(doom, C(16.5, 1, 20));
                RandomSource r = level.random;
                Vec3 p = n < 4 ? C(16.2 + (n % 2) * 0.6, 1.0, 4.3 + (n / 2) * 0.3) : C(5 + r.nextInt(9), 1.5, 7 + r.nextInt(15));
                Chicken chicken = EntityType.CHICKEN.create(level);
                chicken.setPersistenceRequired();
                spawn(chicken, p, r.nextFloat() * 360f);
                particles(ParticleTypes.POOF, p, 4, 0.2, 0.02);
                if (n % 6 == 0) sound(SoundEvents.CHICKEN_AMBIENT, p, 2f, 1f);
            });
        }
        t = b + 80;
        at(t, () -> {
            for (int i = 0; i < 8; i++) {
                ItemEntity egg = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.EGG));
                egg.setNeverPickUp();
                spawn(egg, C(14.8 + i * 0.45, 1.1, 5.6 + (i % 2) * 0.3), 0f);
            }
            doom.setAnim(DoomVillain.TALK);
            shot(C(18, 3.2, 9), C(17.5, 3, 8.2), C(16.5, 1.8, 5.5), C(16.5, 1.8, 5.5), 110);
        });
        t = talk(t, 4, 3) + 10;

        // ---- Plan C: the cake
        final int c = t;
        at(c, () -> {
            removeChickens();
            temp(pos(C(16, 0, 12)), Blocks.CAKE.defaultBlockState());
            movePlayer(C(16.5, 0, 16), 180f);
            move(doom, C(16.5, 0, 7.5), 1, 0, false);
            doom.setAnim(DoomVillain.IDLE);
            shot(C(21, 3, 17), C(19.5, 2.4, 15.5), C(16.5, 0.6, 12.5), C(16.5, 0.8, 13), 80);
        });
        t = talk(c + 15, 4, 4) + 10;
        final int silence = t;
        at(silence, () -> {
            face(doom, C(16.5, 0, 16));
            doom.setAnim(DoomVillain.TALK);
            Net.music(player, true);
            shot(C(15, 2.2, 11), C(15.6, 2.1, 10), C(16.5, 1.7, 7.5), C(16.5, 1.7, 7.5), 140);
        });
        t = talk(silence + 40, 4, 5) + 10;
        final int walk = t;
        at(walk, () -> {
            doom.setAnim(DoomVillain.WALK);
            move(doom, C(16.5, 0, 11.6), 60, 0, false);
            shot(C(22, 4, 14), C(21, 4, 14), C(16.5, 1, 9), C(16.5, 0.5, 12.5), 60);
        });
        t = walk + 62;
        final int fall = t;
        at(fall, () -> {
            Net.music(player, false);
            openPit();
            doom.setAnim(DoomVillain.FALL);
            move(doom, C(16.5, -6, 12.5), 25, 0, false);
            sound(SoundEvents.WOODEN_TRAPDOOR_OPEN, C(16.5, 0, 12.5), 3f, 0.6f);
            shot(C(16.5, 9, 15.5), C(16.5, 8, 15), C(16.5, 0, 12.5), C(16.5, -4, 12.5), 40);
        });
        talk(fall + 8, 4, 6);
        at(fall + 26, () -> {
            sound(SoundEvents.GENERIC_EXPLODE, C(16.5, -6, 12.5), 1f, 1.5f);
            particles(ParticleTypes.CLOUD, C(16.5, -5.5, 12.5), 40, 0.8, 0.05);
        });
        return fall + 8 + Timing.ticks(4, 6) + 25;
    }

    // ================================================================ 5. Final fight
    private static int fight() {
        removeRoof(false);
        damageCastle(false);
        openPit();
        spawnDoom(C(16.5, -6, 12.5), 0f, DoomVillain.FALL);
        movePlayer(C(10.5, 0, 19), 180f);
        giveItem(new ItemStack(Items.CARROT));

        int t = 10;
        at(1, () -> shot(C(24, 4, 22), C(22, 7, 24), C(16.5, 0, 12.5), C(16.5, 5, 12.5), 80));
        at(20, () -> {
            doom.setAnim(DoomVillain.FLY);
            move(doom, C(16.5, 8, 12.5), 40, 0, false);
            sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, C(16.5, 0, 12.5), 4f, 0.6f);
        });
        for (int i = 20; i < 60; i += 2) at(i, () -> particles(ParticleTypes.FLAME, doom.position(), 12, 0.3, 0.02));
        at(40, () -> {
            Net.sky(player, 0.28f, 0.0f, 0.0f, 40, true);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, C(16.5, 10, 12), 6f, 0.6f);
        });
        t = 75;
        at(t, () -> {
            face(doom, C(10.5, 0, 19));
            doom.setAnim(DoomVillain.BLAST);
            shot(C(13, 8, 19), C(14, 8.5, 17.5), C(16.5, 9.2, 12.5), C(16.5, 9.4, 12.5), 70);
        });
        t = talk(t, 5, 1);
        at(t, () -> still(C(12, 1.6, 16.5), C(10.5, 1.4, 19), 60));
        t = talk(t, 5, 2);

        // Boss fight: Doom lands and keeps pushing Aap back
        final int f = t;
        at(f, () -> {
            move(doom, C(10.5, 0, 12), 20, 0, false);
            doom.setAnim(DoomVillain.FLY);
            shot(C(3.5, 4, 23), C(3.5, 4, 25), C(10.5, 1, 15), C(10.5, 1, 18), 110);
        });
        for (int k = 0; k < 3; k++) {
            final int hit = f + 28 + k * 28;
            final double z = 19 + k * 1.2;
            at(hit, () -> {
                face(doom, player.position());
                doom.setAnim(DoomVillain.BLAST);
                sound(SoundEvents.EVOKER_CAST_SPELL, doom.position(), 2f, 0.8f);
            });
            for (int i = 0; i < 8; i++) {
                final double g = i / 7.0;
                at(hit + 6 + i, () -> particles(ParticleTypes.SOUL_FIRE_FLAME,
                        doom.position().add(0, 1.4, 0).lerp(C(10.5, 1, z), g), 14, 0.15, 0.01));
            }
            at(hit + 14, () -> {
                sound(SoundEvents.PLAYER_HURT, player.position(), 2f, 1f);
                boom(C(10.5, 1, z));
                walkPlayer(C(10.5, 0, z), C(10.5, 0, z + 1.2), 8, 180f);
            });
            at(hit + 22, () -> doom.setAnim(DoomVillain.IDLE));
        }
        t = f + 120;

        // Villagers and golems march in up the stairs
        final int march = t;
        final List<Villager> crowd = new ArrayList<>();
        final List<IronGolem> golems = new ArrayList<>();
        at(march, () -> {
            for (int i = 0; i < 12; i++) {
                Villager v = EntityType.VILLAGER.create(level);
                v.setNoAi(true);
                v.setInvulnerable(true);
                crowd.add(spawn(v, C(14.5 + (i % 3) * 2, -6, 30 + (i / 3) * 1.8), 180f));
                move(v, C(14.5 + (i % 3) * 2, 0, 23.5 + (i / 3) * 0.2), 60 + (i / 3) * 6, 0, true);
            }
            for (int i = 0; i < 3; i++) {
                IronGolem g = EntityType.IRON_GOLEM.create(level);
                g.setNoAi(true);
                g.setInvulnerable(true);
                golems.add(spawn(g, C(14 + i * 2.5, -6, 40), 180f));
                move(g, C(14 + i * 2.5, -6, 30), 80, 0, true);
            }
            sound(SoundEvents.VILLAGER_AMBIENT, C(16.5, -4, 30), 4f, 1f);
            shot(C(16.5, 5, 18), C(16.5, 4, 20), C(16.5, -2, 30), C(16.5, 0, 28), 90);
        });
        at(march + 90, () -> {
            for (int i = 0; i < crowd.size(); i++) {
                move(crowd.get(i), C(5 + (i % 4) * 1.6 + (i % 4 >= 2 ? 6 : 0), 0, 14.5 + (i / 4) * 1.7), 45, 0, true);
            }
            for (int i = 0; i < golems.size(); i++) move(golems.get(i), C(14 + i * 2.5, 0, 24), 45, 0, true);
            still(C(10.5, 6, 25), C(10.5, 0.5, 14), 80);
        });
        at(march + 140, () -> {
            crowd.forEach(v -> face(v, doom.position()));
            face(doom, C(10.5, 0, 16));
            sound(SoundEvents.VILLAGER_NO, C(10.5, 0, 15), 4f, 1f);
            still(C(8.5, 2.2, 12.8), C(8, 1.4, 15), 60);
        });
        t = talk(march + 140, 5, 3);
        at(t, () -> still(C(12.5, 2, 25.2), C(10.5, 1.4, 22.6), 70));
        t = talk(t, 5, 4);

        // Golem launch
        final int go = t;
        at(go, () -> {
            IronGolem g = golems.get(0);
            move(g, C(10.5, 0, 13.6), 30, 0, true);
            shot(C(17, 3, 18), C(17, 3, 17), C(11, 1.5, 13), C(10.5, 1.5, 12.5), 40);
        });
        at(go + 34, () -> {
            IronGolem g = golems.get(0);
            face(g, doom.position());
            level.broadcastEntityEvent(g, (byte) 4);
            sound(SoundEvents.IRON_GOLEM_ATTACK, doom.position(), 4f, 0.8f);
        });
        at(go + 40, () -> {
            doom.setAnim(DoomVillain.LAUNCHED);
            move(doom, C(10.5, 70, -10), 90, 0, false);
            boom(doom.position().add(0, 1, 0));
            shot(C(20, 2, 26), C(20, 2, 26), C(10.5, 2, 12), C(10.5, 60, -5), 90);
        });
        for (int i = 42; i < 130; i += 2) at(go + i, () -> particles(ParticleTypes.CLOUD, doom.position(), 6, 0.2, 0.01));
        talk(go + 45, 5, 5);
        at(go + 132, () -> {
            particles(ParticleTypes.FLASH, doom.position(), 3, 0, 0);
            particles(ParticleTypes.FIREWORK, doom.position(), 80, 0.5, 0.2);
            doom.discard();
            Net.clearSky(player);
            sound(SoundEvents.VILLAGER_CELEBRATE, C(10, 0, 15), 4f, 1f);
            shot(C(3, 5, 24), C(5, 4, 22), C(10, 1, 15), C(10, 1, 15), 60);
        });
        return go + 185;
    }

    // ================================================================ 6. Ending
    private static int ending() {
        removeRoof(false);
        time(11500);
        movePlayer(P(8, 1, 13), 0f);
        int t = 10;
        at(1, () -> shot(P(14, 8, 26), P(9.5, 3.5, 18), P(8, 4, 6), P(8, 2.5, 12), Timing.ticks(6, 1) + 10));
        t = talk(t, 6, 1) + 5;

        final int knock = t;
        at(knock, () -> {
            doors(false);
            movePlayer(P(8, 1, 7.5), 0f);
            still(P(10.5, 3, 4), P(8, 1.8, 10), 70);
        });
        for (int i = 0; i < 3; i++) {
            at(knock + 20 + i * 10, () -> sound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, P(8, 2, 10.5), 1f, 1.2f));
        }
        t = knock + 65;
        at(t, () -> {
            doors(true);
            sound(SoundEvents.WOODEN_DOOR_OPEN, P(8, 2, 10.5), 2f, 1f);
            ItemEntity paper = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.PAPER));
            paper.setNeverPickUp();
            spawn(paper, P(8, 1.1, 11.6), 0f);
            walkPlayer(P(8, 1, 7.5), P(8, 1, 9.5), 30, 0f);
            shot(P(9.5, 3, 14), P(8.8, 2.4, 13), P(8, 1.2, 11.6), P(8, 1.2, 11.6), 60);
        });
        t += 45;
        final int note = t;
        at(note, () -> Net.note(player, Script.NOTE, 100));
        t = note + 108;
        at(t, () -> {
            movePlayer(P(8, 1, 12), 0f);
            shot(P(8, 2.6, 16), P(8, 9, 30), P(8, 2.4, 12), P(8, 4, 8), Timing.ticks(6, 2));
        });
        return talk(t, 6, 2) + 30;
    }

    // ================================================================ set pieces

    private static void boom(Vec3 p) {
        particles(ParticleTypes.EXPLOSION_EMITTER, p, 1, 0, 0);
        particles(ParticleTypes.LARGE_SMOKE, p, 30, 0.8, 0.05);
        sound(SoundEvents.GENERIC_EXPLODE, p, 3f, 1f);
    }

    private static void removeRoof(boolean explode) {
        Vec3 centre = P(8, House.ROOF_Y, 6.5);
        for (int y = 11; y >= House.ROOF_Y; y--) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 14; z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (level.getBlockState(pos).isAir()) continue;
                    if (!explode) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), House.FLAGS);
                        continue;
                    }
                    Vec3 out = Vec3.atCenterOf(pos).subtract(centre).multiply(1, 0, 1).normalize();
                    launch(pos, new Vec3(
                            out.x * 0.5 + (level.random.nextDouble() - 0.5) * 0.4,
                            0.8 + level.random.nextDouble() * 0.7,
                            out.z * 0.5 + (level.random.nextDouble() - 0.5) * 0.4));
                }
            }
        }
        if (!explode) return;
        for (int x = 3; x <= 13; x += 5) boom(P(x, House.ROOF_Y + 1, 6.5));
    }

    private static void statueLayer(int y) {
        BlockPos base = House.Part.STATUE.origin(origin);
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 12; z++) {
                BlockState s = House.statueBlock(x, y, z);
                if (s != null) level.setBlock(base.offset(x, y, z), s, House.FLAGS);
            }
        }
    }

    private static void blowStatue() {
        BlockPos base = House.Part.STATUE.origin(origin);
        int count = 0;
        for (int y = 99; y >= 0; y--) {
            for (int x = 0; x < 32; x++) {
                for (int z = 0; z < 12; z++) {
                    BlockPos pos = base.offset(x, y, z);
                    if (level.getBlockState(pos).isAir()) continue;
                    if (++count % 25 == 0) {
                        launch(pos, new Vec3(level.random.nextDouble() - 0.5,
                                level.random.nextDouble() * 0.8, level.random.nextDouble() - 0.3));
                    } else {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), House.FLAGS);
                    }
                }
            }
        }
        for (int y = 10; y <= 90; y += 16) boom(P(92, y, 4));
    }

    /** The statue blast also takes the right half of the castle with it. */
    private static void damageCastle(boolean explode) {
        BlockPos base = House.Part.CASTLE.origin(origin);
        int count = 0;
        for (int y = 21; y >= 7; y--) {
            for (int x = 20; x < 33; x++) {
                for (int z = 0; z < 30; z++) {
                    // jagged edge
                    if (x < 23 && (x + y + z) % 3 != 0 && y < 10) continue;
                    BlockPos pos = base.offset(x, y, z);
                    if (level.getBlockState(pos).isAir()) continue;
                    if (explode && ++count % 6 == 0) {
                        launch(pos, new Vec3(level.random.nextDouble() * 0.8,
                                0.4 + level.random.nextDouble() * 0.6, level.random.nextDouble() - 0.5));
                    } else {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), House.FLAGS);
                    }
                }
            }
        }
        if (explode) {
            boom(C(27, 2, 6));
            boom(C(27, 2, 20));
        }
    }

    private static final List<BlockPos> field = new ArrayList<>();

    private static void forceField(Vec3 centre) {
        field.clear();
        BlockPos c = pos(centre);
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    BlockPos p = c.offset(x, y, z);
                    if (d >= 2.6 && d < 3.5 && level.getBlockState(p).isAir()) {
                        temp(p, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                        field.add(p);
                    }
                }
            }
        }
        particles(ParticleTypes.ELECTRIC_SPARK, centre.add(0, 1.5, 0), 150, 1.6, 0.2);
        sound(SoundEvents.BEACON_ACTIVATE, centre, 3f, 1.4f);
    }

    private static void unforceField() {
        field.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), House.FLAGS));
        field.clear();
    }

    private static void removeChickens() {
        List<Entity> gone = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if ((e instanceof Chicken || e instanceof ItemEntity) && e.getTags().contains(TAG)) gone.add(e);
        }
        gone.forEach(Entity::discard);
    }

    private static void openPit() {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = 15; x <= 17; x++) {
            for (int z = 11; z <= 13; z++) {
                temp(pos(C(x, 0, z)), air);
                temp(pos(C(x, -1, z)), air);
            }
        }
        particles(ParticleTypes.POOF, C(16.5, -0.5, 12.5), 40, 0.8, 0.05);
    }

    private static void doors(boolean open) {
        for (int x = 7; x <= 8; x++) {
            for (int y = 1; y <= 2; y++) {
                BlockPos p = origin.offset(x, y, 10);
                BlockState s = level.getBlockState(p);
                if (s.hasProperty(DoorBlock.OPEN)) level.setBlock(p, s.setValue(DoorBlock.OPEN, open), House.FLAGS);
            }
        }
    }
}
