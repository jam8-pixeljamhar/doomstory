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
 * "My house". The front faces south. All coordinates are relative to the north-west
 * bottom corner of a 16 x 12 x 14 box, saved as the structure doomstory:house.
 */
public class House {
    public static final Vec3i SIZE = new Vec3i(16, 12, 14);
    /** Everything at this height or above is the roof that blows off. */
    public static final int ROOF_Y = 5;
    private static final ResourceLocation ID = new ResourceLocation(DoomStory.MODID, "house");
    // 2 = send to client, 16 = don't recalculate shapes (keeps stairs and doors as saved)
    private static final int FLAGS = 2 | 16;

    public static class Data extends SavedData {
        public BlockPos origin;
        /** True while the roof is off, even after quitting the world. */
        public boolean blown;

        static Data load(CompoundTag tag) {
            Data d = new Data();
            if (tag.contains("origin")) d.origin = BlockPos.of(tag.getLong("origin"));
            d.blown = tag.getBoolean("blown");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (origin != null) tag.putLong("origin", origin.asLong());
            tag.putBoolean("blown", blown);
            return tag;
        }
    }

    public static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "doomstory_house");
    }

    /** Builds the default house and saves it as a structure. */
    public static void build(ServerLevel level, BlockPos origin) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState wall = Blocks.BIRCH_PLANKS.defaultBlockState();
        BlockState log = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState glass = Blocks.GLASS.defaultBlockState();

        // Clear the box, lay grass with a path to the door
        for (int x = 0; x < SIZE.getX(); x++) {
            for (int z = 0; z < SIZE.getZ(); z++) {
                for (int y = 1; y < SIZE.getY(); y++) set(level, origin, x, y, z, air);
                boolean path = (x == 7 || x == 8) && z >= 11;
                set(level, origin, x, 0, z, (path ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK).defaultBlockState());
            }
        }
        // Floor and walls (x 2..13, z 2..10)
        for (int x = 2; x <= 13; x++) {
            for (int z = 2; z <= 10; z++) {
                set(level, origin, x, 0, z, planks);
                boolean edgeX = x == 2 || x == 13;
                boolean edgeZ = z == 2 || z == 10;
                if (!edgeX && !edgeZ) continue;
                for (int y = 1; y <= 4; y++) {
                    BlockState s = (edgeX && edgeZ) ? log : (y == 1 ? stone : wall);
                    boolean frontWindow = z == 10 && (x == 4 || x == 5 || x == 10 || x == 11);
                    boolean sideWindow = edgeX && (z == 5 || z == 7);
                    if ((frontWindow || sideWindow) && (y == 2 || y == 3)) s = glass;
                    set(level, origin, x, y, z, s);
                }
            }
        }
        // Double door, standing open
        door(level, origin, 7, 10, DoorHingeSide.LEFT);
        door(level, origin, 8, 10, DoorHingeSide.RIGHT);
        // Furniture
        set(level, origin, 3, 1, 3, Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, origin, 4, 1, 3, Blocks.FURNACE.defaultBlockState());
        set(level, origin, 12, 1, 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, origin, 12, 2, 3, Blocks.BOOKSHELF.defaultBlockState());
        set(level, origin, 3, 1, 9, Blocks.GLOWSTONE.defaultBlockState());
        set(level, origin, 12, 1, 9, Blocks.GLOWSTONE.defaultBlockState());
        // Lamp posts so night shots stay lit
        for (int x : new int[]{1, 14}) {
            set(level, origin, x, 1, 12, Blocks.OAK_FENCE.defaultBlockState());
            set(level, origin, x, 2, 12, Blocks.LANTERN.defaultBlockState());
        }
        // Gable roof (z 1..11, ridge at z = 6) with end walls
        for (int z = 1; z <= 11; z++) {
            int y = ROOF_Y + 5 - Math.abs(z - 6);
            BlockState roof = z == 6 ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                    : Blocks.DARK_OAK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, z < 6 ? Direction.SOUTH : Direction.NORTH);
            for (int x = 1; x <= 14; x++) set(level, origin, x, y, z, roof);
            if (z >= 2 && z <= 10) {
                for (int gy = ROOF_Y; gy < y; gy++) {
                    set(level, origin, 2, gy, z, wall);
                    set(level, origin, 13, gy, z, wall);
                }
            }
        }
        save(level, origin);
    }

    private static void door(ServerLevel level, BlockPos origin, int x, int z, DoorHingeSide hinge) {
        BlockState base = Blocks.OAK_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.NORTH)
                .setValue(DoorBlock.HINGE, hinge)
                .setValue(DoorBlock.OPEN, true);
        set(level, origin, x, 1, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(level, origin, x, 2, z, base.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void set(ServerLevel level, BlockPos origin, int x, int y, int z, BlockState state) {
        level.setBlock(origin.offset(x, y, z), state, FLAGS);
    }

    /** Saves whatever stands in the box now, so your own edits are kept for retakes. */
    public static boolean save(ServerLevel level, BlockPos origin) {
        StructureTemplateManager manager = level.getServer().getStructureManager();
        StructureTemplate template = manager.getOrCreate(ID);
        template.fillFromWorld(level, origin, SIZE, false, Blocks.STRUCTURE_VOID);
        return manager.save(ID);
    }

    public static boolean restore(ServerLevel level, BlockPos origin) {
        return level.getServer().getStructureManager().get(ID)
                .map(t -> t.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, FLAGS))
                .orElse(false);
    }

    public static boolean isRoofBlock(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.is(Blocks.STRUCTURE_VOID);
    }
}
