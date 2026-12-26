package com.doomstory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * All the sets: house, half-built castle (with the cake pit inside) and statue site.
 * The house origin is the anchor; everything else is placed relative to it.
 */
public class House {
    /** 2 = send to client, 16 = don't recalculate shapes (keeps stairs and doors as saved). */
    public static final int FLAGS = 2 | 16;
    public static final int ROOF_Y = 5;

    public enum Part {
        HOUSE("house", new Vec3i(0, 0, 0), new Vec3i(16, 12, 14)),
        CASTLE("castle", new Vec3i(36, 0, -8), new Vec3i(33, 22, 30)),
        STATUE("statue_site", new Vec3i(76, 1, -4), new Vec3i(32, 100, 12));

        public final String id;
        public final Vec3i offset, size;

        Part(String id, Vec3i offset, Vec3i size) {
            this.id = id;
            this.offset = offset;
            this.size = size;
        }

        public BlockPos origin(BlockPos anchor) {
            return anchor.offset(offset);
        }
    }

    public static class Data extends SavedData {
        public BlockPos origin;
        /** True once a scene has changed the sets, even after quitting the world. */
        public boolean dirty;
        /** True once the castle and statue exist. */
        public boolean complete;

        static Data load(CompoundTag tag) {
            Data d = new Data();
            if (tag.contains("origin")) d.origin = BlockPos.of(tag.getLong("origin"));
            d.dirty = tag.getBoolean("dirty");
            d.complete = tag.getBoolean("complete");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (origin != null) tag.putLong("origin", origin.asLong());
            tag.putBoolean("dirty", dirty);
            tag.putBoolean("complete", complete);
            return tag;
        }
    }

    public static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "doomstory_house");
    }

    // ---------------------------------------------------------------- saving

    public static boolean save(ServerLevel level, BlockPos anchor) {
        StructureTemplateManager manager = level.getServer().getStructureManager();
        boolean ok = true;
        for (Part part : Part.values()) {
            ResourceLocation id = new ResourceLocation(DoomStory.MODID, part.id);
            StructureTemplate template = manager.getOrCreate(id);
            template.fillFromWorld(level, part.origin(anchor), part.size, false, Blocks.STRUCTURE_VOID);
            ok &= manager.save(id);
        }
        return ok;
    }

    public static void restore(ServerLevel level, BlockPos anchor) {
        for (Part part : Part.values()) {
            BlockPos at = part.origin(anchor);
            level.getServer().getStructureManager().get(new ResourceLocation(DoomStory.MODID, part.id))
                    .ifPresent(t -> t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.random, FLAGS));
        }
    }

    // ---------------------------------------------------------------- building

    public static void build(ServerLevel level, BlockPos anchor) {
        buildHouse(level, Part.HOUSE.origin(anchor));
        buildCastle(level, Part.CASTLE.origin(anchor));
        clear(level, Part.STATUE.origin(anchor), Part.STATUE.size);
        save(level, anchor);
    }

    private static void set(ServerLevel level, BlockPos o, int x, int y, int z, BlockState state) {
        level.setBlock(o.offset(x, y, z), state, FLAGS);
    }

    private static void fill(ServerLevel level, BlockPos o, int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++) set(level, o, x, y, z, s);
    }

    private static void clear(ServerLevel level, BlockPos o, Vec3i size) {
        fill(level, o, 0, 0, 0, size.getX() - 1, size.getY() - 1, size.getZ() - 1, Blocks.AIR.defaultBlockState());
    }

    private static void buildHouse(ServerLevel level, BlockPos o) {
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState wall = Blocks.BIRCH_PLANKS.defaultBlockState();
        BlockState log = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState glass = Blocks.GLASS.defaultBlockState();

        clear(level, o, Part.HOUSE.size);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 14; z++) {
                boolean path = (x == 7 || x == 8) && z >= 11;
                set(level, o, x, 0, z, (path ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK).defaultBlockState());
            }
        }
        for (int x = 2; x <= 13; x++) {
            for (int z = 2; z <= 10; z++) {
                set(level, o, x, 0, z, planks);
                boolean edgeX = x == 2 || x == 13;
                boolean edgeZ = z == 2 || z == 10;
                if (!edgeX && !edgeZ) continue;
                for (int y = 1; y <= 4; y++) {
                    BlockState s = (edgeX && edgeZ) ? log : (y == 1 ? stone : wall);
                    boolean front = z == 10 && (x == 4 || x == 5 || x == 10 || x == 11);
                    boolean side = edgeX && (z == 5 || z == 7);
                    if ((front || side) && (y == 2 || y == 3)) s = glass;
                    set(level, o, x, y, z, s);
                }
            }
        }
        door(level, o, 7, 10, DoorHingeSide.LEFT);
        door(level, o, 8, 10, DoorHingeSide.RIGHT);
        set(level, o, 3, 1, 3, Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, o, 4, 1, 3, Blocks.FURNACE.defaultBlockState());
        set(level, o, 12, 1, 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, o, 12, 2, 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, o, 3, 1, 9, Blocks.GLOWSTONE.defaultBlockState());
        set(level, o, 12, 1, 9, Blocks.GLOWSTONE.defaultBlockState());
        for (int x : new int[]{1, 14}) {
            set(level, o, x, 1, 12, Blocks.OAK_FENCE.defaultBlockState());
            set(level, o, x, 2, 12, Blocks.LANTERN.defaultBlockState());
        }
        for (int z = 1; z <= 11; z++) {
            int y = ROOF_Y + 5 - Math.abs(z - 6);
            BlockState roof = z == 6 ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                    : Blocks.DARK_OAK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, z < 6 ? Direction.SOUTH : Direction.NORTH);
            for (int x = 1; x <= 14; x++) set(level, o, x, y, z, roof);
            if (z >= 2 && z <= 10) {
                for (int gy = ROOF_Y; gy < y; gy++) {
                    set(level, o, 2, gy, z, wall);
                    set(level, o, 13, gy, z, wall);
                }
            }
        }
    }

    private static void door(ServerLevel level, BlockPos o, int x, int z, DoorHingeSide hinge) {
        BlockState base = Blocks.OAK_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.NORTH)
                .setValue(DoorBlock.HINGE, hinge)
                .setValue(DoorBlock.OPEN, true);
        set(level, o, x, 1, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(level, o, x, 2, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Raised half-built castle. Floor blocks are at y = 6; the pit is hidden under x 15..17, z 11..13. */
    private static void buildCastle(ServerLevel level, BlockPos o) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState brick = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState cracked = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        BlockState dark = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();

        clear(level, o, Part.CASTLE.size);
        fill(level, o, 0, 0, 0, 32, 0, 29, Blocks.COARSE_DIRT.defaultBlockState());
        fill(level, o, 2, 0, 2, 30, 5, 24, dark);
        fill(level, o, 2, 6, 2, 30, 6, 24, floor);
        fill(level, o, 15, 1, 11, 17, 5, 13, air); // the pit

        // Front stairs
        BlockState stair = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        for (int i = 0; i < 5; i++) {
            int top = 5 - i;
            if (top > 0) fill(level, o, 13, 0, 25 + i, 19, top - 1, 25 + i, dark);
            fill(level, o, 13, top, 25 + i, 19, top, 25 + i, stair);
        }

        // Ragged walls: {from, to} along each edge with a different height per column
        for (int x = 2; x <= 30; x++) {
            column(level, o, x, 2, 7 + (x % 7 == 0 ? 1 : 0), brick, cracked);
            if (x < 13 || x > 19) column(level, o, x, 24, 2 + (x * 3 % 4), brick, cracked);
        }
        for (int z = 3; z <= 23; z++) {
            column(level, o, 2, z, 4 + (z * 5 % 3), brick, cracked);
            column(level, o, 30, z, 2 + (z * 7 % 4), brick, cracked);
        }
        tower(level, o, 0, 0, 14, true);
        tower(level, o, 28, 0, 9, false);
        tower(level, o, 0, 22, 8, false);
        tower(level, o, 28, 22, 6, false);
        for (int y = 7; y <= 11; y++) {
            set(level, o, 27, y, 6, Blocks.SCAFFOLDING.defaultBlockState());
            set(level, o, 27, y, 9, Blocks.SCAFFOLDING.defaultBlockState());
        }

        // Throne, carpet and lights
        fill(level, o, 14, 7, 3, 18, 7, 5, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        fill(level, o, 15, 8, 3, 17, 11, 3, Blocks.RED_WOOL.defaultBlockState());
        set(level, o, 15, 8, 4, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, o, 17, 8, 4, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, o, 16, 12, 3, Blocks.GOLD_BLOCK.defaultBlockState());
        for (int z = 6; z <= 24; z++) {
            if (z < 11 || z > 13) set(level, o, 16, 7, z, Blocks.RED_CARPET.defaultBlockState());
        }
        for (int z = 5; z <= 21; z += 8) {
            for (int x : new int[]{6, 26}) {
                set(level, o, x, 6, z, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
    }

    private static void column(ServerLevel level, BlockPos o, int x, int z, int height, BlockState a, BlockState b) {
        for (int y = 7; y < 7 + height; y++) {
            set(level, o, x, y, z, (x * 31 + y * 17 + z * 13) % 6 == 0 ? b : a);
        }
    }

    private static void tower(ServerLevel level, BlockPos o, int x0, int z0, int height, boolean finished) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                if (!edge) continue;
                int top = finished ? height + 6 : height + 6 - ((x + z) % 3);
                for (int y = 1; y <= top; y++) set(level, o, x0 + x, y, z0 + z, Blocks.STONE_BRICKS.defaultBlockState());
                if (finished && (x + z) % 2 == 0) {
                    set(level, o, x0 + x, top + 1, z0 + z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
            }
        }
    }

    // ---------------------------------------------------------------- statue

    private static final String[] CREEPER = {
            "........", "........", ".##..##.", ".##..##.", "...##...", "..####..", "..####..", "..#..#.."};

    /** Block of the 100-tall statue at local position, or null for empty space. Front is z = 11. */
    public static BlockState statueBlock(int x, int y, int z) {
        BlockState coat = Blocks.GREEN_TERRACOTTA.defaultBlockState();
        BlockState steel = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState trim = Blocks.ORANGE_CONCRETE.defaultBlockState();

        if (y >= 76) { // Creeper head
            if (x < 4 || x > 27) return null;
            boolean shell = x == 4 || x == 27 || z == 0 || z == 11 || y == 76 || y == 99;
            if (!shell) return null;
            if (z == 11 && CREEPER[(99 - y) / 3].charAt((x - 4) / 3) == '#') {
                return Blocks.BLACK_CONCRETE.defaultBlockState();
            }
            return ((x / 3 * 7 + y / 3 * 5 + z) % 3 == 0 ? Blocks.GREEN_CONCRETE : Blocks.LIME_CONCRETE).defaultBlockState();
        }
        if (y >= 40) { // torso and arms
            boolean torso = x >= 6 && x <= 25 && z >= 1 && z <= 10;
            boolean arm = y >= 44 && (x <= 5 || x >= 26) && z >= 3 && z <= 8;
            if (torso) {
                if (!(x == 6 || x == 25 || z == 1 || z == 10 || y == 40 || y == 75)) return null;
                return y <= 43 ? trim : coat;
            }
            if (arm) {
                if (!(x == 0 || x == 5 || x == 26 || x == 31 || z == 3 || z == 8 || y == 44 || y == 75)) return null;
                return y >= 70 ? trim : steel;
            }
            return null;
        }
        boolean left = x >= 6 && x <= 13, right = x >= 18 && x <= 25;
        if ((!left && !right) || z < 2 || z > 9) return null;
        boolean shell = x == 6 || x == 13 || x == 18 || x == 25 || z == 2 || z == 9 || y == 0 || y == 39;
        return shell ? (y < 10 ? steel : coat) : null;
    }
}
