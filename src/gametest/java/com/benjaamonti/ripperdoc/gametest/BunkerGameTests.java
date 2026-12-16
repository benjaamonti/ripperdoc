package com.benjaamonti.ripperdoc.gametest;

import com.benjaamonti.ripperdoc.world.BunkerStyle;
import com.benjaamonti.ripperdoc.world.NestPiece;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.entity.Cyberpsycho;
import com.benjaamonti.ripperdoc.npc.RipperdocNpc;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import com.benjaamonti.ripperdoc.registry.ModStructures;
import com.benjaamonti.ripperdoc.world.BunkerPiece;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ripperdoc.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BunkerGameTests {
    /** How far above the floor the ground is in these tests. */
    private static final int SURFACE = 16;

    private BunkerGameTests() {}

    /** Builds a whole bunker inside the test area, the way world generation would. */
    private static BunkerPiece build(GameTestHelper helper, Direction orientation) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        BunkerPiece piece = new BunkerPiece(orientation, at.getX(), at.getY(), at.getZ(), SURFACE);
        ServerLevel level = helper.getLevel();
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(7),
                //? if >=26.3 {
                /*piece.getBoundingBox(), ChunkPos.containing(at), at);
                *///?} else {
                piece.getBoundingBox(), new ChunkPos(at), at);
                //?}
        return piece;
    }

    private static RipperdocNpc doctor(GameTestHelper helper, BunkerPiece piece) {
        List<RipperdocNpc> docs = helper.getLevel().getEntitiesOfClass(RipperdocNpc.class, AABB.of(piece.getBoundingBox()));
        helper.assertValueEqual(docs.size(), 1, "ripperdocs living in the bunker");
        return docs.get(0);
    }

    private static boolean passable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof DoorBlock || state.getCollisionShape(level, pos).isEmpty();
    }

    /** Every spot a player can walk to from a starting spot, up and down steps, doors opened. */
    private static Set<BlockPos> walkable(ServerLevel level, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos next = pos.relative(side).above(dy);
                    if (seen.contains(next) || !passable(level, next) || !passable(level, next.above())) continue;
                    if (dy > 0 && !passable(level, pos.above(2))) continue;
                    if (dy < 0 && !passable(level, next.above(2))) continue;
                    if (level.getBlockState(next.below()).getCollisionShape(level, next.below()).isEmpty()) continue;
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        return seen;
    }

    @GameTest(template = "bunker", timeoutTicks = 100, batch = "bunker")
    public static void bunkerRoomsAreReachableDownTheStairs(GameTestHelper helper) {
        BunkerPiece piece = build(helper, Direction.NORTH);
        ServerLevel level = helper.getLevel();

        // Real steps from the ground down to the blast door, no ladder.
        int[] heights = BunkerPiece.stairHeights(SURFACE);
        int top = BunkerPiece.topRow(SURFACE);
        helper.assertValueEqual(heights[top], SURFACE - 1, "the top step is level with the ground");
        for (int z = top; z < BunkerPiece.TUNNEL; z++) {
            helper.assertTrue(!level.getBlockState(piece.worldPos(BunkerPiece.AXIS, heights[z], z)).is(Blocks.LADDER), "no ladder at row " + z);
        }

        Set<BlockPos> reach = walkable(level, piece.worldPos(BunkerPiece.AXIS, SURFACE, top));
        Map<String, BlockPos> spots = Map.of(
                "the ripperdoc", piece.worldPos(BunkerPiece.DOC_X, 1, BunkerPiece.DOC_Z),
                "where the cyberpsycho comes in", piece.worldPos(BunkerPiece.ARRIVAL_X, 1, BunkerPiece.ARRIVAL_Z),
                "the records log", piece.insidePos(10, 1, 12),
                "the operating room log", piece.insidePos(4, 1, 23),
                "the lab log", piece.insidePos(12, 1, 27),
                "the quarantine log", piece.insidePos(37, 1, 23),
                "the ward log", piece.insidePos(37, 1, 37),
                "the barracks", piece.insidePos(4, 1, 40),
                "the generators", piece.insidePos(32, 1, 50),
                "the end of the corridor", piece.insidePos(BunkerPiece.AXIS, 1, 50));
        spots.forEach((name, pos) -> helper.assertTrue(reach.contains(pos), "can walk to " + name));

        // The stairs start inside an abandoned house: in at its door, past the bent gate and down.
        int front = top - BunkerPiece.HOUSE_FRONT;
        Set<BlockPos> fromDoor = walkable(level, piece.worldPos(BunkerPiece.AXIS, SURFACE, front));
        helper.assertTrue(fromDoor.contains(piece.worldPos(BunkerPiece.AXIS, SURFACE, top)), "the door leads to the top step");
        helper.assertTrue(fromDoor.contains(piece.worldPos(BunkerPiece.DOC_X, 1, BunkerPiece.DOC_Z)), "and on down to the ripperdoc");
        for (int[] corner : new int[][] {{-1, front}, {1, front}, {-1, top + BunkerPiece.HOUSE_BACK}, {1, top + BunkerPiece.HOUSE_BACK}}) {
            BlockPos post = piece.worldPos(BunkerPiece.AXIS + corner[0] * BunkerPiece.HOUSE_SIDE, SURFACE + 1, corner[1]);
            helper.assertTrue(level.getBlockState(post).is(BlockTags.LOGS), "a corner post of the house at " + corner[0] + "," + corner[1]);
        }
        helper.assertTrue(level.getBlockState(piece.worldPos(BunkerPiece.AXIS - 1, SURFACE, top - 1)).is(Blocks.IRON_BARS),
                "an iron gate by the hole in the floor");
        helper.succeed();
    }

    @GameTest(template = "bunker", timeoutTicks = 100, batch = "bunker")
    public static void bunkerHasItsDoctorLogsAndDangers(GameTestHelper helper) {
        BunkerPiece piece = build(helper, Direction.EAST);
        ServerLevel level = helper.getLevel();

        RipperdocNpc doc = doctor(helper, piece);
        helper.assertTrue(doc.isResident(), "the ripperdoc lives here");
        helper.assertValueEqual(doc.home(), piece.worldPos(BunkerPiece.DOC_X, 1, BunkerPiece.DOC_Z), "home is the clinic");
        helper.assertValueEqual(doc.psychoArrival(), piece.worldPos(BunkerPiece.ARRIVAL_X, 1, BunkerPiece.ARRIVAL_Z),
                "cyberpsychos come in through the airlock");

        int[][] lecterns = {{10, 13}, {3, 23}, {13, 27}, {38, 23}, {38, 37}};
        for (int i = 0; i < lecterns.length; i++) {
            String log = BunkerPiece.LOGS.get(i);
            BlockPos pos = piece.insidePos(lecterns[i][0], 1, lecterns[i][1]);
            helper.assertTrue(level.getBlockEntity(pos) instanceof LecternBlockEntity lectern && lectern.hasBook(), log + " lectern has its book");
            ItemStack book = ((LecternBlockEntity) level.getBlockEntity(pos)).getBook();
            WrittenBookContent content = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
            helper.assertTrue(content != null && content.pages().size() == BunkerPiece.pages(log), log + " has all its pages");
        }

        for (int[] at : new int[][] {{31, 28}, {32, 36}}) {
            BlockPos pos = piece.insidePos(at[0], 1, at[1]);
            helper.assertTrue(level.getBlockEntity(pos) instanceof SpawnerBlockEntity, "a spawner at " + at[0] + "," + at[1]);
            CompoundTag data = level.getBlockEntity(pos).saveWithoutMetadata(level.registryAccess());
            helper.assertTrue(data.toString().contains("ripperdoc:cyberzombie"), "it spawns cyberzombies");
        }

        for (int[] at : new int[][] {{34, 19}, {14, 14}, {13, 23}, {2, 29}, {35, 29}, {38, 34}, {14, 44}, {10, 47}}) {
            BlockPos pos = piece.insidePos(at[0], 1, at[1]);
            helper.assertTrue(level.getBlockEntity(pos) instanceof ChestBlockEntity chest && chest.getLootTable() != null,
                    "a loot chest at " + at[0] + "," + at[1]);
        }

        BlockPos sign = piece.insidePos(24, 3, 12);
        helper.assertTrue(level.getBlockEntity(sign) instanceof SignBlockEntity, "a sign by the clinic door");
        //? if >=26.3 {
        /*Component line = ((SignBlockEntity) level.getBlockEntity(sign)).getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT).getMessages(false).get(0);
        *///?} else {
        Component line = ((SignBlockEntity) level.getBlockEntity(sign)).getFrontText().getMessage(0, false);
        //?}
        helper.assertTrue(line.getContents() instanceof TranslatableContents words
                && words.getKey().equals("ripperdoc.bunker.sign.clinic.1"), "the sign follows the reader's language");
        helper.succeed();
    }

    @GameTest(template = "bunker", timeoutTicks = 100, batch = "bunker_water")
    public static void specimenTanksKeepTheirWater(GameTestHelper helper) {
        BunkerPiece piece = build(helper, Direction.SOUTH);
        ServerLevel level = helper.getLevel();
        helper.runAfterDelay(40, () -> {
            for (int x = 2; x <= 14; x++) {
                for (int z = 26; z <= 33; z++) {
                    boolean tank = z == 32 && (x == 4 || x == 12);
                    if (tank) continue;
                    BlockPos pos = piece.insidePos(x, 1, z);
                    helper.assertTrue(level.getFluidState(pos).isEmpty() && level.getFluidState(pos.above()).isEmpty(),
                            "the lab floor stays dry at " + x + "," + z);
                }
            }
            helper.assertTrue(level.getFluidState(piece.insidePos(4, 3, 32)).isSource(), "the intact tanks are still full");
            helper.succeed();
        });
    }

    @GameTest(template = "bunker", timeoutTicks = 200, batch = "bunker_psycho")
    public static void cyberpsychoComesInThroughTheAirlock(GameTestHelper helper) {
        // Facing south the bunker lies along the template, so the ripperdoc and the airlock hall are in chunks the
        // test keeps ticking. Facing east or west it runs past the template's end, and now and then the ripperdoc's
        // chunk would be one where nothing moves, so no cyberpsycho would ever be sent.
        BunkerPiece piece = build(helper, Direction.SOUTH);
        ServerLevel level = helper.getLevel();
        AABB bunker = AABB.of(piece.getBoundingBox()).inflate(48);
        level.getEntitiesOfClass(Cyberpsycho.class, bunker).forEach(Cyberpsycho::discard);
        RipperdocNpc doc = doctor(helper, piece);
        doc.setPsychoIn(5);
        Vec3 hall = Vec3.atBottomCenterOf(piece.worldPos(BunkerPiece.ARRIVAL_X, 1, BunkerPiece.ARRIVAL_Z));
        helper.succeedWhen(() -> {
            List<Cyberpsycho> found = level.getEntitiesOfClass(Cyberpsycho.class, bunker);
            helper.assertValueEqual(found.size(), 1, "one cyberpsycho came");
            Cyberpsycho psycho = found.get(0);
            helper.assertTrue(psycho.position().distanceTo(hall) <= 3.5, "it came in through the hall, "
                    + (int) psycho.position().distanceTo(hall) + " blocks off");
            helper.assertTrue(psycho.getY() < piece.getBoundingBox().minY() + SURFACE, "it's down in the bunker, not on the surface");
            found.forEach(Cyberpsycho::discard);
            doc.discard();
        });
    }

    private static void generate(GameTestHelper helper, net.minecraft.world.level.levelgen.structure.StructurePiece piece) {
        ServerLevel level = helper.getLevel();
        BlockPos at = piece.getBoundingBox().getCenter();
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(7),
                //? if >=26.3 {
                /*piece.getBoundingBox(), ChunkPos.containing(at), at);
                *///?} else {
                piece.getBoundingBox(), new ChunkPos(at), at);
                //?}
    }

    @GameTest(template = "bunker_nest", timeoutTicks = 100, batch = "bunker_nest")
    public static void northTunnelLeadsToTheNest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 1 + NestPiece.DROP, 1));
        BunkerPiece bunker = new BunkerPiece(Direction.SOUTH, at.getX(), at.getY(), at.getZ(), SURFACE, BunkerStyle.PLAINS, true);
        NestPiece nest = NestPiece.behind(bunker);
        generate(helper, bunker);
        generate(helper, nest);
        int end = BunkerPiece.CORRIDOR.z1();
        helper.assertTrue(level.getBlockState(bunker.insidePos(BunkerPiece.AXIS, 1, end)).isAir(), "the far door is torn open");
        helper.assertFalse(level.getBlockState(bunker.insidePos(BunkerPiece.AXIS, 1, end + 1)).isAir(), "rubble fills the tunnel behind it");
        helper.assertFalse(level.getBlockState(nest.worldPos(NestPiece.AXIS, NestPiece.DROP + 1, 0)).isAir(), "the rubble goes on past the bunker");
        helper.assertValueEqual(nest.worldPos(NestPiece.AXIS, NestPiece.DROP, 0), bunker.worldPos(BunkerPiece.AXIS, 0, BunkerPiece.DEPTH),
                "the tunnel starts where the bunker ends, level with its floor");

        // Dig through the rubble, as a player would.
        for (int x = BunkerPiece.AXIS - 1; x <= BunkerPiece.AXIS + 1; x++) {
            for (int y = 1; y <= 2; y++) {
                for (int z = end + 1; z < BunkerPiece.INSIDE; z++) level.removeBlock(bunker.insidePos(x, y, z), false);
                for (int z = 0; z < NestPiece.RUBBLE; z++) level.removeBlock(nest.worldPos(x, NestPiece.DROP + y, z), false);
            }
        }
        Set<BlockPos> reach = walkable(level, bunker.insidePos(BunkerPiece.AXIS, 1, end - 3));
        // The cave's floor has bones and scrap strewn over it, so any spot near its middle will do.
        BlockPos middle = nest.worldPos(NestPiece.AXIS, 2, NestPiece.CAVE_Z);
        helper.assertTrue(reach.stream().anyMatch(pos -> pos.distManhattan(middle) <= 3 && pos.getY() <= middle.getY() + 1),
                "the tunnel leads down into the cave");
        BlockPos chestAt = nest.worldPos(NestPiece.CHEST_X, 2, NestPiece.CHEST_Z);
        helper.assertTrue(reach.stream().anyMatch(pos -> pos.distManhattan(chestAt) <= 2 && pos.getY() <= chestAt.getY() + 1),
                "the nest's chest can be reached");

        helper.assertTrue(level.getBlockState(nest.worldPos(NestPiece.CHEST_X, 2, NestPiece.CHEST_Z)).is(Blocks.CHEST), "its chest");
        helper.assertTrue(level.getBlockEntity(nest.worldPos(NestPiece.CHEST_X, 2, NestPiece.CHEST_Z)) instanceof ChestBlockEntity chest
                && NestPiece.LOOT.equals(chest.getLootTable()), "with the nest's loot");
        helper.assertTrue(level.getBlockState(nest.worldPos(NestPiece.SPAWNER_X, 2, NestPiece.SPAWNER_Z)).is(Blocks.SPAWNER),
                "something still comes out of the dark");
        List<GlowItemFrame> trophies = level.getEntitiesOfClass(GlowItemFrame.class, AABB.of(nest.getBoundingBox()));
        helper.assertValueEqual(trophies.size(), 5, "chrome hung on the wall as trophies");
        helper.assertTrue(trophies.stream().noneMatch(frame -> frame.getItem().isEmpty()), "every frame holds something");
        helper.succeed();
    }

    @GameTest(template = "bunker_nest", timeoutTicks = 100, batch = "bunker_nest_water")
    public static void nestKeepsTheWaterOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 1 + NestPiece.DROP, 1));
        BunkerPiece bunker = new BunkerPiece(Direction.SOUTH, at.getX(), at.getY(), at.getZ(), SURFACE, BunkerStyle.PLAINS, true);
        NestPiece nest = NestPiece.behind(bunker);
        // Sunk in an aquifer: water everywhere the nest will be dug.
        BoundingBox box = nest.getBoundingBox();
        BlockState water = Blocks.WATER.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX() + 1, box.minY() + 1, box.minZ() + 1, box.maxX() - 1, box.maxY() - 1, box.maxZ() - 1)) {
            level.setBlock(pos, water, Block.UPDATE_CLIENTS);
        }
        generate(helper, nest);
        int open = 0;
        int wet = 0;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (!level.getBlockState(pos).isAir()) continue;
            open++;
            for (Direction side : Direction.values()) if (!level.getFluidState(pos.relative(side)).isEmpty()) wet++;
        }
        helper.assertTrue(open > 1000, "the tunnel and the cave are dug out");
        helper.assertValueEqual(wet, 0, "open spots touching water");
        helper.assertTrue(level.getBlockState(nest.worldPos(NestPiece.AXIS, 3, NestPiece.CAVE_Z)).isAir(), "the cave is dry");
        // Drain what's left, so it doesn't run out of the test area.
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (!level.getFluidState(pos).isEmpty()) level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bunkerPieceSavesAndLoads(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(BlockPos.ZERO);
        BunkerPiece piece = new BunkerPiece(Direction.SOUTH, at.getX(), at.getY(), at.getZ(), 23);
        CompoundTag tag = piece.createTag(StructurePieceSerializationContext.fromLevel(helper.getLevel()));
        helper.assertValueEqual(tag.getString("id"), Ripperdoc.id("clinic_bunker").toString(), "saved as the bunker piece");
        BunkerPiece loaded = new BunkerPiece(tag);
        helper.assertValueEqual(loaded.surface(), 23, "keeps how deep it is");
        helper.assertValueEqual(loaded.getBoundingBox(), piece.getBoundingBox(), "keeps where it is");
        helper.assertValueEqual(loaded.getOrientation(), Direction.SOUTH, "keeps which way it faces");
        helper.assertFalse(loaded.nest(), "a bunker with no nest stays sealed");
        BunkerPiece dug = new BunkerPiece(Direction.EAST, at.getX(), at.getY(), at.getZ(), 23, BunkerStyle.DESERT, true);
        BunkerPiece dugLoaded = new BunkerPiece(dug.createTag(StructurePieceSerializationContext.fromLevel(helper.getLevel())));
        helper.assertTrue(dugLoaded.nest(), "keeps its nest");
        helper.assertValueEqual(dugLoaded.style(), BunkerStyle.DESERT, "keeps its house's style");
        NestPiece nest = NestPiece.behind(dug);
        CompoundTag nestTag = nest.createTag(StructurePieceSerializationContext.fromLevel(helper.getLevel()));
        helper.assertValueEqual(nestTag.getString("id"), Ripperdoc.id("clinic_nest").toString(), "saved as the nest piece");
        helper.assertValueEqual(new NestPiece(nestTag).getBoundingBox(), nest.getBoundingBox(), "the nest keeps where it is");
        // Clinics built before the move underground still load.
        //? if >=26.3 {
        /*var pieces = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE_PIECE);
        *///?} else {
        var pieces = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE_PIECE);
        //?}
        helper.assertTrue(pieces.containsKey(Ripperdoc.id("clinic")), "the old clinic piece is still known");
        //? if >=26.3 {
        /*helper.assertValueEqual(pieces.getValue(Ripperdoc.id("clinic_bunker")), ModStructures.BUNKER_PIECE.get(), "the bunker piece is registered");
        *///?} else {
        helper.assertValueEqual(pieces.get(Ripperdoc.id("clinic_bunker")), ModStructures.BUNKER_PIECE.get(), "the bunker piece is registered");
        //?}

        //? if >=26.3 {
        /*var structure = helper.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Ripperdoc.id("clinic"));
        *///?} else {
        var structure = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE).get(Ripperdoc.id("clinic"));
        //?}
        helper.assertTrue(structure != null && structure.step() == GenerationStep.Decoration.UNDERGROUND_STRUCTURES,
                "the clinic is built with the underground structures");
        helper.assertValueEqual(structure.terrainAdaptation(), TerrainAdjustment.NONE, "the ground isn't reshaped around it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bunkerTextsAreTranslated(GameTestHelper helper) {
        for (String lang : List.of("en_us", "es_ar", "es_es", "es_mx")) {
            JsonObject words;
            try (InputStream in = Ripperdoc.class.getResourceAsStream("/assets/ripperdoc/lang/" + lang + ".json")) {
                helper.assertTrue(in != null, lang + " is there");
                words = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            for (String log : BunkerPiece.LOGS) {
                ItemStack book = BunkerPiece.log(log);
                for (var page : book.get(DataComponents.WRITTEN_BOOK_CONTENT).pages()) {
                    String key = ((TranslatableContents) page.raw().getContents()).getKey();
                    helper.assertTrue(words.has(key), lang + " has " + key);
                }
                String title = ((TranslatableContents) book.get(DataComponents.CUSTOM_NAME).getContents()).getKey();
                helper.assertTrue(words.has(title), lang + " has " + title);
            }
            for (String sign : List.of("clinic", "notice", "west_wing", "east_wing", "quarantine", "ward")) {
                for (int line = 1; line <= 4; line++) {
                    helper.assertTrue(words.has("ripperdoc.bunker.sign." + sign + "." + line), lang + " has sign " + sign + " line " + line);
                }
            }
        }
        helper.succeed();
    }
}
