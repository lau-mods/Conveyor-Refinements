package net.claustra01.ieconveyorrefinements.gametest;

import blusunrize.immersiveengineering.api.EnumMetals;
import blusunrize.immersiveengineering.api.tool.conveyor.ConveyorHandler;
import blusunrize.immersiveengineering.api.tool.conveyor.ConveyorHandler.ConveyorDirection;
import blusunrize.immersiveengineering.api.tool.conveyor.ConveyorHandler.IConveyorBlockEntity;
import blusunrize.immersiveengineering.api.tool.conveyor.IConveyorBelt;
import blusunrize.immersiveengineering.api.tool.conveyor.IConveyorType;
import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockBlockEntityMaster;
import blusunrize.immersiveengineering.common.blocks.metal.ConveyorBlock;
import blusunrize.immersiveengineering.common.blocks.multiblocks.IEMultiblocks;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.MetalPressLogic;
import blusunrize.immersiveengineering.common.register.IEItems;
import com.mojang.authlib.GameProfile;
import net.claustra01.ieconveyorrefinements.IEConveyorRefinements;
import net.claustra01.ieconveyorrefinements.conveyor.BeltSurfaces;
import net.claustra01.ieconveyorrefinements.pickup.PickupProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.ForgeGameTestHooks;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@GameTestHolder(IEConveyorRefinements.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConveyorPickupGameTests {
    private static final String TEMPLATE = "empty";

    static {
        if (ForgeGameTestHooks.isGametestServer()) {
            Path report = Path.of("..", "build", "test-results", "gameTestServer", "TESTS-GameTest.xml");
            try {
                Files.createDirectories(report.getParent());
                GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(report.toFile()));
            } catch (IOException | ParserConfigurationException exception) {
                throw new IllegalStateException("Could not configure the GameTest report", exception);
            }
        }
    }

    private ConveyorPickupGameTests() {
    }

    @GameTest(template = TEMPLATE, templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 100)
    public static void conveyorItemsAreNotAutomaticallyPickedUp(GameTestHelper helper) {
        FakePlayer player = player(helper.getLevel(), "transport");
        List<ConveyorCase> cases = List.of(
                new ConveyorCase("basic", ConveyorDirection.HORIZONTAL, false, false),
                new ConveyorCase("basic", ConveyorDirection.UP, false, false),
                new ConveyorCase("basic", ConveyorDirection.DOWN, false, false),
                new ConveyorCase("vertical", ConveyorDirection.HORIZONTAL, true, false),
                new ConveyorCase("dropper", ConveyorDirection.HORIZONTAL, false, false),
                new ConveyorCase("splitter", ConveyorDirection.HORIZONTAL, false, false),
                new ConveyorCase("extract", ConveyorDirection.HORIZONTAL, false, false),
                new ConveyorCase("redstone", ConveyorDirection.HORIZONTAL, false, true),
                new ConveyorCase("redstone", ConveyorDirection.HORIZONTAL, false, false),
                new ConveyorCase("basic", ConveyorDirection.HORIZONTAL, false, false)
        );

        List<ItemEntity> items = new java.util.ArrayList<>();
        List<Vec3> starts = new java.util.ArrayList<>();

        for (int index = 0; index < cases.size(); index++) {
            ConveyorCase conveyorCase = cases.get(index);
            BlockPos relativePosition = new BlockPos(2 + index, 1, 3);
            IConveyorBelt conveyor = placeConveyor(helper, relativePosition, conveyorCase.type(), conveyorCase.direction());
            if (index == cases.size() - 1) {
                conveyor.setCover(Blocks.GLASS);
            }
            if (conveyorCase.powered()) {
                helper.setBlock(relativePosition.below(), Blocks.REDSTONE_BLOCK);
                helper.assertFalse(conveyor.isActive(), "redstone conveyor must be stopped for the protection check");
            }

            Vec3 itemPosition = itemPosition(helper, relativePosition, conveyorCase.vertical(), conveyorCase.direction());
            ItemEntity item = new ItemEntity(helper.getLevel(), itemPosition.x, itemPosition.y, itemPosition.z,
                    new ItemStack(Items.IRON_INGOT), 0.0, 0.0, 0.0);
            item.setNoPickUpDelay();
            helper.getLevel().addFreshEntity(item);
            helper.assertTrue(BeltSurfaces.find(helper.getLevel(), item).isPresent(), "conveyor surface was not detected for " + conveyorCase);
            helper.assertTrue(PickupProtection.shouldBlock(player, item), "pickup was not blocked for " + conveyorCase);
            item.playerTouch(player);
            helper.assertTrue(item.isAlive(), "player automatically collected an item from " + conveyorCase);
            items.add(item);
            starts.add(item.position());
        }
        helper.runAfterDelay(3, () -> {
            for (int index = 0; index < cases.size(); index++) {
                ItemEntity item = items.get(index);
                ConveyorCase conveyorCase = cases.get(index);
                helper.assertTrue(item.isAlive(), "item disappeared during transport on " + conveyorCase);
                if (conveyorCase.powered()) {
                    helper.assertTrue(Math.abs(item.getX() - starts.get(index).x) < 0.01,
                            "powered redstone conveyor moved");
                } else if (conveyorCase.vertical()) {
                    helper.assertTrue(item.getY() > starts.get(index).y + 0.01,
                            "vertical conveyor did not lift item");
                } else if (conveyorCase.type().equals("dropper")) {
                    helper.assertTrue(item.getY() < starts.get(index).y - 0.01,
                            "dropper did not drop item");
                } else {
                    helper.assertTrue(item.getX() > starts.get(index).x + 0.01,
                            "conveyor did not move item on " + conveyorCase);
                }
                item.discard();
            }
            ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().countItem(Items.IRON_INGOT), 0,
                    "automatically collected item count");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 100)
    public static void itemsOutsideTheBeltArePickedUpNormally(GameTestHelper helper) {
        FakePlayer player = player(helper.getLevel(), "outside");
        BlockPos beltPosition = new BlockPos(5, 1, 5);
        placeConveyor(helper, beltPosition, "basic", ConveyorDirection.HORIZONTAL);
        for (int x = 6; x <= 12; x++) {
            helper.setBlock(new BlockPos(x, 0, 5), Blocks.STONE);
        }
        helper.setBlock(new BlockPos(9, 1, 5), Blocks.STONE);

        Vec3 protectedPosition = helper.absoluteVec(new Vec3(5.5, 1.1875, 5.5));
        ItemEntity protectedItem = item(helper.getLevel(), protectedPosition, Items.IRON_INGOT);
        protectedItem.playerTouch(player);
        helper.assertTrue(protectedItem.isAlive(), "belt item was collected");

        List<Vec3> outsidePositions = List.of(
                helper.absoluteVec(new Vec3(6.5, 1.0, 5.5)),
                helper.absoluteVec(new Vec3(9.5, 2.0, 5.5))
        );
        for (Vec3 outsidePosition : outsidePositions) {
            ItemEntity outsideItem = item(helper.getLevel(), outsidePosition, Items.GOLD_INGOT);
            helper.assertTrue(BeltSurfaces.find(helper.getLevel(), outsideItem).isEmpty(), "an item outside the belt was protected");
            outsideItem.playerTouch(player);
            helper.assertFalse(outsideItem.isAlive(), "an item outside the belt was not collected");
        }
        ItemEntity departingItem = item(helper.getLevel(),
                helper.absoluteVec(new Vec3(5.5, 1.1875, 5.5)), Items.GOLD_INGOT);
        departingItem.setDeltaMovement(Vec3.ZERO);
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(departingItem.isAlive(), "departing item disappeared before pickup");
            helper.assertTrue(departingItem.getX() > helper.absolutePos(beltPosition).getX() + 1.0,
                    "item has not passed the belt end");
            helper.assertTrue(BeltSurfaces.find(helper.getLevel(), departingItem).isEmpty(),
                    "item remained protected after leaving the belt");
            departingItem.playerTouch(player);
            helper.assertFalse(departingItem.isAlive(), "departed item was not collected");
            ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().countItem(Items.GOLD_INGOT), 3,
                    "normally collected item count");
            protectedItem.discard();
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 500)
    public static void metalPressConveyorAndChestIoRemainUnchanged(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = player(level, "press");
        BlockPos origin = helper.absolutePos(new BlockPos(6, 1, 8));
        for (StructureBlockInfo block : IEMultiblocks.METAL_PRESS.getStructure(level)) {
            level.setBlock(origin.offset(block.pos()), block.state(), Block.UPDATE_ALL);
        }
        helper.assertTrue(
                IEMultiblocks.METAL_PRESS.createStructure(level, origin.offset(1, 1, 0), Direction.SOUTH, player),
                "metal press did not form"
        );

        BlockEntity masterBlockEntity = level.getBlockEntity(origin.offset(1, 1, 0));
        helper.assertTrue(masterBlockEntity instanceof MultiblockBlockEntityMaster<?>, "metal press master is missing");
        @SuppressWarnings("unchecked")
        MultiblockBlockEntityMaster<MetalPressLogic.State> master =
                (MultiblockBlockEntityMaster<MetalPressLogic.State>) masterBlockEntity;
        MetalPressLogic.State press = master.getHelper().getState();
        press.mold = new ItemStack(IEItems.Molds.MOLD_PLATE.get());
        press.getEnergy().receiveEnergy(16000, false);

        BlockPos inputChestPosition = new BlockPos(4, 2, 8);
        BlockPos extractorPosition = new BlockPos(5, 2, 8);
        BlockPos outputConveyorPosition = new BlockPos(9, 2, 8);
        BlockPos outputChestPosition = new BlockPos(10, 2, 8);
        helper.setBlock(inputChestPosition, Blocks.CHEST);
        helper.setBlock(outputChestPosition, Blocks.CHEST);
        placeConveyor(helper, extractorPosition, "extract", ConveyorDirection.HORIZONTAL);
        placeConveyor(helper, outputConveyorPosition, "basic", ConveyorDirection.HORIZONTAL);

        ChestBlockEntity inputChest = (ChestBlockEntity) helper.getBlockEntity(inputChestPosition);
        inputChest.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        player.setPos(helper.absoluteVec(new Vec3(5.5, 2.2, 8.5)));
        level.addNewPlayer(player);

        Item plate = IEItems.Metals.PLATES.get(EnumMetals.IRON).get();
        helper.succeedWhen(() -> {
            ChestBlockEntity outputChest = (ChestBlockEntity) helper.getBlockEntity(outputChestPosition);
            ConveyorPickupGameTests.assertValueEqual(helper, outputChest.getItem(0).getItem(), plate, "metal press output item");
            ConveyorPickupGameTests.assertValueEqual(helper, outputChest.getItem(0).getCount(), 3, "metal press output count");
            helper.assertTrue(inputChest.isEmpty(), "input chest was not fully extracted");
            ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().countItem(Items.IRON_INGOT), 0,
                    "player collected an input ingot");
            ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().countItem(plate), 0,
                    "player collected a plate");
        });
    }

    static void assertValueEqual(GameTestHelper helper, Object actual, Object expected, String message) {
        helper.assertTrue(java.util.Objects.equals(actual, expected),
                message + ": expected " + expected + ", got " + actual);
    }

    static FakePlayer player(ServerLevel level, String caseName) {
        String name = "conveyor-" + caseName;
        GameProfile profile = new GameProfile(
                UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)), name);
        FakePlayer player = FakePlayerFactory.get(level, profile);
        player.getInventory().clearContent();
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    static ItemEntity item(ServerLevel level, Vec3 position, Item item) {
        ItemEntity entity = new ItemEntity(level, position.x, position.y, position.z, new ItemStack(item));
        entity.setNoPickUpDelay();
        level.addFreshEntity(entity);
        return entity;
    }

    static IConveyorBelt placeConveyor(
            GameTestHelper helper,
            BlockPos relativePosition,
            String typePath,
            ConveyorDirection direction
    ) {
        IConveyorType<?> type = ConveyorHandler.getConveyorTypes().stream()
                .filter(candidate -> candidate.getId().getPath().equals(typePath))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing conveyor type " + typePath));
        Block block = ConveyorHandler.getBlock(type);
        BlockState state = block.defaultBlockState().setValue(ConveyorBlock.FACING, Direction.EAST);
        helper.setBlock(relativePosition, state);
        BlockEntity blockEntity = helper.getBlockEntity(relativePosition);
        if (!(blockEntity instanceof IConveyorBlockEntity<?> conveyorBlockEntity)) {
            throw new IllegalStateException("Missing conveyor block entity for " + typePath);
        }
        IConveyorBelt conveyor = conveyorBlockEntity.getConveyorInstance();
        if (!conveyor.setConveyorDirection(direction) && conveyor.getConveyorDirection() != direction) {
            throw new IllegalStateException(typePath + " does not support " + direction);
        }
        return conveyor;
    }

    private static Vec3 itemPosition(
            GameTestHelper helper,
            BlockPos relativePosition,
            boolean vertical,
            ConveyorDirection direction
    ) {
        double x = relativePosition.getX() + (vertical ? 0.75 : 0.5);
        double y = relativePosition.getY() + switch (direction) {
            case HORIZONTAL -> vertical ? 0.5 : 0.1875;
            case UP, DOWN -> 0.625;
        };
        double z = relativePosition.getZ() + 0.5;
        return helper.absoluteVec(new Vec3(x, y, z));
    }

    private record ConveyorCase(String type, ConveyorDirection direction, boolean vertical, boolean powered) {
    }
}
