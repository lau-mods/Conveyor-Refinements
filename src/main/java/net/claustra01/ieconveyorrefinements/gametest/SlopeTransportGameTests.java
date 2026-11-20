package net.claustra01.ieconveyorrefinements.gametest;

import blusunrize.immersiveengineering.api.tool.conveyor.ConveyorHandler.ConveyorDirection;
import net.claustra01.ieconveyorrefinements.IEConveyorRefinements;
import net.claustra01.ieconveyorrefinements.conveyor.BeltSurfaces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import blusunrize.immersiveengineering.common.blocks.metal.ConveyorBlock;
import net.claustra01.ieconveyorrefinements.conveyor.BeltItemPose;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(IEConveyorRefinements.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SlopeTransportGameTests {
    private SlopeTransportGameTests() {
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 120)
    public static void ascendingItemsStayGroundedEast(GameTestHelper helper) {
        movingItemsStayGrounded(helper, true, Direction.EAST);
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 120)
    public static void ascendingItemsStayGroundedWest(GameTestHelper helper) {
        movingItemsStayGrounded(helper, true, Direction.WEST);
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 120)
    public static void ascendingItemsStayGroundedNorth(GameTestHelper helper) {
        movingItemsStayGrounded(helper, true, Direction.NORTH);
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 120)
    public static void ascendingItemsStayGroundedSouth(GameTestHelper helper) {
        movingItemsStayGrounded(helper, true, Direction.SOUTH);
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 120)
    public static void descendingItemsStayGroundedEast(GameTestHelper helper) {
        movingItemsStayGrounded(helper, false, Direction.EAST);
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 120)
    public static void descendingItemsStayGroundedWest(GameTestHelper helper) {
        movingItemsStayGrounded(helper, false, Direction.WEST);
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 120)
    public static void descendingItemsStayGroundedNorth(GameTestHelper helper) {
        movingItemsStayGrounded(helper, false, Direction.NORTH);
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID, timeoutTicks = 120)
    public static void descendingItemsStayGroundedSouth(GameTestHelper helper) {
        movingItemsStayGrounded(helper, false, Direction.SOUTH);
    }

    private static Vec3 trackPosition(double along, double y, Direction facing) {
        return new Vec3(10 + along * facing.getStepX(), y, 10 + along * facing.getStepZ());
    }

    private static void place(GameTestHelper helper, int along, int y, Direction facing, ConveyorDirection slope) {
        BlockPos pos = BlockPos.containing(trackPosition(along, y, facing));
        ConveyorPickupGameTests.placeConveyor(helper, pos, "basic", slope);
        helper.setBlock(pos, helper.getBlockState(pos).setValue(ConveyorBlock.FACING, facing));
    }

    private static void movingItemsStayGrounded(GameTestHelper helper, boolean up, Direction facing) {
        int startY = up ? 1 : 5;
        place(helper, 1, startY, facing, ConveyorDirection.HORIZONTAL);
        for (int along = 2; along <= 5; along++) {
            place(helper, along, up ? along - 1 : 6 - along, facing,
                    up ? ConveyorDirection.UP : ConveyorDirection.DOWN);
        }
        place(helper, 6, up ? 5 : 1, facing, ConveyorDirection.HORIZONTAL);
        Vec3 base = helper.absoluteVec(new Vec3(10.5, 0, 10.5));
        Vec3 start = base.add(facing.getStepX(), startY + 0.1875, facing.getStepZ());
        ItemEntity item = new ItemEntity(helper.getLevel(), start.x, start.y, start.z,
                new ItemStack(Items.IRON_INGOT), 0, 0, 0);
        item.setNeverPickUp();
        helper.getLevel().addFreshEntity(item);
        Vec3[] previous = {start};
        int[] observed = {0};
        boolean[] leftBelt = {false};
        for (int tick = 1; tick <= 100; tick++) {
            int time = tick;
            helper.runAtTickTime(tick, () -> {
                for (int frame = 1; frame <= 4; frame++) {
                    Vec3 pos = previous[0].lerp(item.position(), frame / 4.0);
                    double along = pos.subtract(base).dot(new Vec3(facing.getStepX(), 0, facing.getStepZ()));
                    var contact = BeltSurfaces.find(helper.getLevel(), pos,
                            item.getBoundingBox().move(pos.subtract(item.position())));
                    if (along > 1.6 && along < 5.4) {
                        helper.assertTrue(contact.isPresent(), "Lost slope contact at tick " + time + " / " + facing + " / " + pos);
                        Vec3 anchor = BeltItemPose.at(pos, contact.orElseThrow(), false).anchor();
                        double expectedY = base.y + (up ? along - 0.375 : 6.625 - along);
                        helper.assertTrue(Math.abs(anchor.y - expectedY) < 0.01, "Rendered item left the continuous slope at " + pos);
                        helper.assertTrue(Math.abs(anchor.x - pos.x) < 0.004 && Math.abs(anchor.z - pos.z) < 0.004,
                                "Vertical IE motion changed horizontal display position");
                        observed[0]++;
                    }
                    if (along > 6.7) {
                        helper.assertTrue(contact.isEmpty(), "Item remained attached after the conveyor end");
                        leftBelt[0] = true;
                    }
                }
                previous[0] = item.position();
                if (time == 100) {
                    helper.assertTrue(observed[0] >= 80, "Did not exercise all four slopes");
                    helper.assertTrue(leftBelt[0], "Item did not reach the end of the conveyors");
                    item.discard();
                    helper.succeed();
                }
            });
        }
    }

    @GameTest(template = "empty", templateNamespace = IEConveyorRefinements.MOD_ID)
    public static void nearbyItemsAreNotAttachedToSlopes(GameTestHelper helper) {
        ConveyorPickupGameTests.placeConveyor(helper, new BlockPos(4, 1, 4), "basic", ConveyorDirection.UP);
        var player = ConveyorPickupGameTests.player(helper.getLevel(), "slope-outside");
        ItemEntity protectedItem = ConveyorPickupGameTests.item(helper.getLevel(),
                helper.absoluteVec(new Vec3(4.5, 1.625, 4.5)), Items.IRON_INGOT);
        player.setPos(protectedItem.position());
        protectedItem.playerTouch(player);
        helper.assertTrue(protectedItem.isAlive(), "Slope item was automatically picked up");
        ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().countItem(Items.IRON_INGOT), 0, "protected item count");
        for (Vec3 pos : new Vec3[]{new Vec3(4.5, 2.6, 4.5), new Vec3(4.5, 0.9, 4.5), new Vec3(4.5, 1.6, 5.5)}) {
            Vec3 absolute = helper.absoluteVec(pos);
            ItemEntity item = ConveyorPickupGameTests.item(helper.getLevel(), absolute, Items.IRON_INGOT);
            helper.assertTrue(BeltSurfaces.find(helper.getLevel(), item).isEmpty(), "Unrelated item was attached to a slope at " + pos);
            player.setPos(item.position());
            item.playerTouch(player);
            helper.assertFalse(item.isAlive(), "Item outside the slope was not collected at " + pos);
        }
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.OAK_TRAPDOOR);
        Vec3 shelf = helper.absoluteVec(new Vec3(4.5, 2.1875, 4.5));
        ItemEntity item = ConveyorPickupGameTests.item(helper.getLevel(), shelf, Items.IRON_INGOT);
        helper.assertTrue(BeltSurfaces.find(helper.getLevel(), item).isEmpty(), "Item on a separate surface was attached to the slope below");
        player.setPos(item.position());
        item.playerTouch(player);
        helper.assertFalse(item.isAlive(), "Item on a separate surface was not collected");
        ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().countItem(Items.IRON_INGOT), 4, "collected off-slope items");
        protectedItem.discard();
        helper.succeed();
    }
}
