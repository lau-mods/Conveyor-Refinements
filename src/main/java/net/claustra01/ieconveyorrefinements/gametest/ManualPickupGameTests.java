package net.claustra01.ieconveyorrefinements.gametest;

import blusunrize.immersiveengineering.common.register.IEItems;
import net.claustra01.ieconveyorrefinements.IEConveyorRefinements;
import net.claustra01.ieconveyorrefinements.conveyor.BeltContact;
import net.claustra01.ieconveyorrefinements.conveyor.BeltItemPicker;
import net.claustra01.ieconveyorrefinements.conveyor.BeltItemPose;
import net.claustra01.ieconveyorrefinements.conveyor.BeltSurfaces;
import net.claustra01.ieconveyorrefinements.network.ManualPickupPayload;
import net.claustra01.ieconveyorrefinements.pickup.ManualPickupPermit;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;


@GameTestHolder(IEConveyorRefinements.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ManualPickupGameTests {
    private static final String TEMPLATE = "empty";

    private ManualPickupGameTests() {
    }

    @GameTest(template = TEMPLATE, templateNamespace = IEConveyorRefinements.MOD_ID)
    public static void manualPickupTargetsOneVisibleItem(GameTestHelper helper) {
        placeConveyor(helper, new BlockPos(6, 1, 5));
        placeConveyor(helper, new BlockPos(6, 1, 6));
        ItemEntity target = item(helper, new Vec3(6.5, 1.1875, 5.5), 3);
        ItemEntity neighbor = item(helper, new Vec3(6.5, 1.1875, 6.5), 4);
        FakePlayer player = player(helper, "target", new Vec3(3.75, 0.0, 5.5));

        BeltContact contact = BeltSurfaces.find(helper.getLevel(), target).orElseThrow();
        Vec3 displayed = BeltItemPose.at(target.position(), contact, false).anchor();
        Vec3 eye = player.getEyePosition();
        Vec3 rayEnd = eye.add(displayed.subtract(eye).normalize().scale(player.getEntityReach()));
        ConveyorPickupGameTests.assertValueEqual(helper,
                BeltItemPicker.pick(helper.getLevel(), player, eye, rayEnd, true,
                        (item, belt) -> BeltItemPose.at(item.position(), belt, false)).orElse(null),
                target,
                "item selected through its display bounds"
        );

        lookAt(player, displayed);
        helper.assertTrue(ManualPickupPayload.tryPickup(player, target.getId()), "visible item was not picked up");
        helper.assertFalse(target.isAlive(), "target item remained after pickup");
        helper.assertTrue(neighbor.isAlive(), "neighboring item was picked up");
        ConveyorPickupGameTests.assertValueEqual(helper, neighbor.getItem().getCount(), 4, "neighboring item count");
        ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().countItem(Items.IRON_INGOT), 3, "picked up item count");
        neighbor.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = IEConveyorRefinements.MOD_ID)
    public static void manualPickupRespectsVanillaRestrictions(GameTestHelper helper) {
        BlockPos beltPosition = new BlockPos(8, 1, 5);
        placeConveyor(helper, beltPosition);
        FakePlayer player = player(helper, "restrictions", new Vec3(5.5, 0.0, 5.5));

        ItemEntity heldItemTarget = item(helper, new Vec3(8.5, 1.1875, 5.5), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IEItems.Tools.HAMMER.get()));
        lookAt(player, heldItemTarget.position());
        helper.assertFalse(ManualPickupPayload.tryPickup(player, heldItemTarget.getId()), "held tool did not preserve normal use");
        helper.assertTrue(heldItemTarget.isAlive(), "held tool request picked up an item");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        heldItemTarget.discard();

        ItemEntity outsideView = item(helper, new Vec3(8.5, 1.1875, 5.5), 1);
        lookAt(player, player.getEyePosition().add(0.0, 0.0, -4.0));
        helper.assertTrue(selected(helper, player).isEmpty(), "out-of-view item consumed right-click");
        helper.assertFalse(ManualPickupPayload.tryPickup(player, outsideView.getId()), "item outside view was picked up");
        outsideView.discard();

        ItemEntity obscured = item(helper, new Vec3(8.5, 1.1875, 5.5), 1);
        helper.setBlock(new BlockPos(7, 1, 5), Blocks.STONE);
        lookAt(player, obscured.position());
        helper.assertTrue(selected(helper, player).isEmpty(), "wall item consumed right-click");
        helper.assertFalse(ManualPickupPayload.tryPickup(player, obscured.getId()), "item behind a wall was picked up");
        helper.setBlock(new BlockPos(7, 1, 5), Blocks.AIR);
        obscured.discard();

        ItemEntity distant = item(helper, new Vec3(8.5, 1.1875, 5.5), 1);
        player.setPos(helper.absoluteVec(new Vec3(1.0, 0.0, 5.5)));
        lookAt(player, distant.position());
        helper.assertTrue(selected(helper, player).isEmpty(), "distant item consumed right-click");
        helper.assertFalse(ManualPickupPayload.tryPickup(player, distant.getId()), "out-of-range item was picked up");
        distant.discard();
        player.setPos(helper.absoluteVec(new Vec3(5.5, 0.0, 5.5)));

        ItemEntity delayed = item(helper, new Vec3(8.5, 1.1875, 5.5), 1);
        delayed.setPickUpDelay(100);
        lookAt(player, delayed.position());
        helper.assertFalse(ManualPickupPayload.tryPickup(player, delayed.getId()), "pickup delay was bypassed");
        helper.assertTrue(delayed.isAlive(), "delayed item disappeared");
        delayed.discard();

        fillInventory(player);
        ItemEntity fullInventory = item(helper, new Vec3(8.5, 1.1875, 5.5), 2);
        lookAt(player, fullInventory.position());
        helper.assertFalse(ManualPickupPayload.tryPickup(player, fullInventory.getId()), "full inventory was bypassed");
        ConveyorPickupGameTests.assertValueEqual(helper, fullInventory.getItem().getCount(), 2, "full-inventory target count");
        fullInventory.discard();

        fillInventory(player);
        player.getInventory().setItem(0, ItemStack.EMPTY);
        player.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 63));
        ItemEntity partial = item(helper, new Vec3(8.5, 1.1875, 5.5), 67);
        lookAt(player, BeltItemPose.at(partial.position(),
                BeltSurfaces.find(helper.getLevel(), partial).orElseThrow(), false).anchor());
        helper.assertTrue(ManualPickupPayload.tryPickup(player, partial.getId()), "partial pickup request was rejected");
        helper.assertTrue(partial.isAlive(), "partial pickup removed the whole entity");
        ConveyorPickupGameTests.assertValueEqual(helper, partial.getItem().getCount(), 2, "partial pickup remainder");
        ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().getItem(9).getCount(), 64, "partial pickup inventory count");
        ConveyorPickupGameTests.assertValueEqual(helper, player.getInventory().getItem(0).getCount(), 64, "partial pickup empty-hand slot");
        partial.discard();
        player.getInventory().clearContent();
        ItemEntity valid = item(helper, new Vec3(8.5, 1.1875, 5.5), 1);
        lookAt(player, BeltItemPose.at(valid.position(),
                BeltSurfaces.find(helper.getLevel(), valid).orElseThrow(), false).anchor());
        ConveyorPickupGameTests.assertValueEqual(helper, selected(helper, player).orElse(null), valid, "valid item was not selected");
        helper.assertTrue(ManualPickupPayload.tryPickup(player, valid.getId()), "valid right-click did not pick up");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = IEConveyorRefinements.MOD_ID)
    public static void manualPickupRejectsInvalidAndDuplicateRequests(GameTestHelper helper) {
        placeConveyor(helper, new BlockPos(7, 1, 5));
        FakePlayer first = player(helper, "first", new Vec3(4.5, 0.0, 5.25));
        FakePlayer second = player(helper, "second", new Vec3(4.5, 0.0, 5.75));
        ItemEntity shared = item(helper, new Vec3(7.5, 1.1875, 5.5), 8);
        lookAt(first, shared.position());
        lookAt(second, shared.position());
        helper.assertTrue(ManualPickupPayload.tryPickup(first, shared.getId()), "first pickup failed");
        helper.assertFalse(ManualPickupPayload.tryPickup(second, shared.getId()), "second pickup duplicated items");
        ConveyorPickupGameTests.assertValueEqual(helper, first.getInventory().countItem(Items.IRON_INGOT), 8, "first pickup count");
        ConveyorPickupGameTests.assertValueEqual(helper, second.getInventory().countItem(Items.IRON_INGOT), 0, "second pickup count");
        int collected = first.getInventory().countItem(Items.IRON_INGOT)
                + second.getInventory().countItem(Items.IRON_INGOT);
        int remaining = shared.isAlive() ? shared.getItem().getCount() : 0;
        ConveyorPickupGameTests.assertValueEqual(helper, collected + remaining, 8, "items after simultaneous requests");

        ItemEntity stale = item(helper, new Vec3(7.5, 1.1875, 5.5), 1);
        int staleId = stale.getId();
        stale.discard();
        helper.assertFalse(ManualPickupPayload.tryPickup(first, staleId), "removed entity request was accepted");

        ItemEntity distant = item(helper, new Vec3(7.5, 1.1875, 5.5), 1);
        first.setPos(helper.absoluteVec(new Vec3(1.0, 0.0, 5.5)));
        lookAt(first, distant.position());
        helper.assertFalse(ManualPickupPayload.tryPickup(first, distant.getId()), "out-of-range request was accepted");
        distant.discard();
        first.setPos(helper.absoluteVec(new Vec3(4.5, 0.0, 5.25)));

        ItemEntity obscured = item(helper, new Vec3(7.5, 1.1875, 5.5), 1);
        helper.setBlock(new BlockPos(6, 1, 5), Blocks.STONE);
        lookAt(first, obscured.position());
        helper.assertFalse(ManualPickupPayload.tryPickup(first, obscured.getId()), "obscured request was accepted");
        helper.setBlock(new BlockPos(6, 1, 5), Blocks.AIR);
        obscured.discard();

        var otherLevel = java.util.Objects.requireNonNull(helper.getLevel().getServer().getLevel(Level.NETHER));
        ItemEntity otherDimension = new ItemEntity(otherLevel, 0.5, 64.0, 0.5, new ItemStack(Items.IRON_INGOT));
        otherLevel.addFreshEntity(otherDimension);
        helper.assertFalse(ManualPickupPayload.tryPickup(first, otherDimension.getId()),
                "other-dimension request was accepted");
        otherDimension.discard();

        ItemEntity offBelt = item(helper, new Vec3(7.5, 3.0, 5.5), 1);
        lookAt(first, offBelt.position());
        helper.assertFalse(ManualPickupPayload.tryPickup(first, offBelt.getId()), "non-conveyor item request was accepted");
        offBelt.discard();

        ItemEntity permitTarget = item(helper, new Vec3(7.5, 1.1875, 5.5), 1);
        ManualPickupPermit.run(first, permitTarget, () -> {
            helper.assertTrue(ManualPickupPermit.allows(first, permitTarget), "owner permit was not active");
            helper.assertFalse(ManualPickupPermit.allows(second, permitTarget), "permit leaked to another player");
        });
        helper.assertFalse(ManualPickupPermit.allows(first, permitTarget), "permit remained after request");
        permitTarget.discard();

        ItemEntity spectatorTarget = item(helper, new Vec3(7.5, 1.1875, 5.5), 1);
        first.setGameMode(GameType.SPECTATOR);
        lookAt(first, spectatorTarget.position());
        helper.assertFalse(ManualPickupPayload.tryPickup(first, spectatorTarget.getId()), "spectator request was accepted");
        spectatorTarget.discard();
        helper.succeed();
    }

    private static FakePlayer player(GameTestHelper helper, String name, Vec3 position) {
        FakePlayer player = ConveyorPickupGameTests.player(helper.getLevel(), "manual-" + name);
        player.setPos(helper.absoluteVec(position));
        return player;
    }

    private static void lookAt(FakePlayer player, Vec3 target) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target);
    }

    private static java.util.Optional<ItemEntity> selected(GameTestHelper helper, FakePlayer player) {
        Vec3 eye = player.getEyePosition();
        return BeltItemPicker.pick(helper.getLevel(), player, eye,
                eye.add(player.getViewVector(1.0F).scale(player.getEntityReach())), true,
                (item, contact) -> BeltItemPose.at(item.position(), contact, false));
    }

    private static ItemEntity item(GameTestHelper helper, Vec3 relativePosition, int count) {
        Vec3 position = helper.absoluteVec(relativePosition);
        ItemEntity item = ConveyorPickupGameTests.item(helper.getLevel(), position, Items.IRON_INGOT);
        item.setItem(new ItemStack(Items.IRON_INGOT, count));
        return item;
    }

    private static void fillInventory(FakePlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
    }

    private static void placeConveyor(GameTestHelper helper, BlockPos relativePosition) {
        ConveyorPickupGameTests.placeConveyor(helper, relativePosition, "basic",
                blusunrize.immersiveengineering.api.tool.conveyor.ConveyorHandler.ConveyorDirection.HORIZONTAL);
    }
}
