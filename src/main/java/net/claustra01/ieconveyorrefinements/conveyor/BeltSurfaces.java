package net.claustra01.ieconveyorrefinements.conveyor;

import blusunrize.immersiveengineering.api.tool.conveyor.ConveyorHandler.ConveyorDirection;
import blusunrize.immersiveengineering.api.tool.conveyor.ConveyorHandler.IConveyorBlockEntity;
import blusunrize.immersiveengineering.api.tool.conveyor.IConveyorBelt;
import blusunrize.immersiveengineering.common.blocks.metal.ConveyorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

public final class BeltSurfaces {
    private static final double BELT_HEIGHT = 2.0 / 16.0;
    private static final double CONTACT_TOLERANCE = 1.5 / 16.0;

    private BeltSurfaces() {
    }

    public static Optional<BeltContact> find(Level level, ItemEntity item) {
        return find(level, item.position(), item.getBoundingBox());
    }

    public static Optional<BeltContact> find(Level level, Vec3 position, AABB bounds) {
        BlockPos itemPosition = BlockPos.containing(position);
        Set<BlockPos> candidates = new LinkedHashSet<>();
        candidates.add(itemPosition);
        candidates.add(itemPosition.below());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            candidates.add(itemPosition.relative(direction));
        }

        for (BlockPos candidate : candidates) {
            Optional<BeltContact> contact = findAt(level, candidate, bounds);
            if (contact.isPresent()) {
                return contact;
            }
        }
        return Optional.empty();
    }

    private static Optional<BeltContact> findAt(Level level, BlockPos position, AABB itemBounds) {
        if (!level.hasChunkAt(position) || !(level.getBlockState(position).getBlock() instanceof ConveyorBlock)) {
            return Optional.empty();
        }
        BlockEntity blockEntity = level.getBlockEntity(position);
        if (!(blockEntity instanceof IConveyorBlockEntity<?> conveyorBlockEntity)) {
            return Optional.empty();
        }
        IConveyorBelt conveyor = conveyorBlockEntity.getConveyorInstance();
        ConveyorDirection slope = conveyor.getConveyorDirection();
        Direction facing = conveyor.getFacing();
        boolean vertical = slope == ConveyorDirection.HORIZONTAL && hasVerticalTransport(conveyor);
        if (vertical) {
            return verticalContact(position, conveyor, facing, itemBounds);
        }
        return slopedContact(position, conveyor, facing, slope, itemBounds);
    }

    private static boolean hasVerticalTransport(IConveyorBelt conveyor) {
        for (Direction direction : conveyor.sigTransportDirections()) {
            if (direction == Direction.UP) {
                return true;
            }
        }
        return false;
    }

    private static Optional<BeltContact> slopedContact(
            BlockPos position,
            IConveyorBelt conveyor,
            Direction facing,
            ConveyorDirection slope,
            AABB itemBounds
    ) {
        if (itemBounds.maxX <= position.getX() || itemBounds.minX >= position.getX() + 1.0
                || itemBounds.maxZ <= position.getZ() || itemBounds.minZ >= position.getZ() + 1.0) {
            return Optional.empty();
        }

        double minimumForward = forwardCoordinate(position, facing, itemBounds, false);
        double maximumForward = forwardCoordinate(position, facing, itemBounds, true);
        double startHeight = switch (slope) {
            case HORIZONTAL, UP -> position.getY() + BELT_HEIGHT;
            case DOWN -> position.getY() + 1.0 + BELT_HEIGHT;
        };
        double gradient = switch (slope) {
            case HORIZONTAL -> 0.0;
            case UP -> 1.0;
            case DOWN -> -1.0;
        };
        double firstHeight = startHeight + gradient * minimumForward;
        double secondHeight = startHeight + gradient * maximumForward;
        double minimumHeight = Math.min(firstHeight, secondHeight);
        double maximumHeight = Math.max(firstHeight, secondHeight);
        if (itemBounds.minY < minimumHeight - CONTACT_TOLERANCE
                || itemBounds.minY > maximumHeight + CONTACT_TOLERANCE) {
            return Optional.empty();
        }

        Vec3 normal = new Vec3(-gradient * facing.getStepX(), 1.0, -gradient * facing.getStepZ()).normalize();
        Vec3 origin = new Vec3(position.getX() + 0.5, startHeight + gradient * 0.5, position.getZ() + 0.5);
        Vec3 transport = new Vec3(facing.getStepX(), gradient, facing.getStepZ()).normalize();
        AABB bounds = new AABB(
                position.getX(), Math.min(startHeight, startHeight + gradient), position.getZ(),
                position.getX() + 1.0, Math.max(startHeight, startHeight + gradient), position.getZ() + 1.0
        ).inflate(0.0, CONTACT_TOLERANCE, 0.0);
        return Optional.of(new BeltContact(
                position.immutable(), conveyor, origin, normal, transport, bounds, false,
                conveyor.getCover() != Blocks.AIR
        ));
    }

    private static Optional<BeltContact> verticalContact(
            BlockPos position,
            IConveyorBelt conveyor,
            Direction facing,
            AABB itemBounds
    ) {
        Vec3 facingVector = new Vec3(facing.getStepX(), 0.0, facing.getStepZ());
        Vec3 center = Vec3.atCenterOf(position);
        Vec3 origin = center.add(facingVector.scale(0.5 - BELT_HEIGHT));
        double itemFacingEdge = maximumProjection(itemBounds, facingVector);
        double planeProjection = origin.dot(facingVector);
        if (Math.abs(itemFacingEdge - planeProjection) > CONTACT_TOLERANCE
                || itemBounds.maxY <= position.getY() || itemBounds.minY >= position.getY() + 1.0) {
            return Optional.empty();
        }

        double face = planeProjection * (facing.getStepX() + facing.getStepZ());
        double outer = facing.getAxis() == Direction.Axis.X
                ? position.getX() + (facing.getStepX() > 0 ? 1.0 : 0.0)
                : position.getZ() + (facing.getStepZ() > 0 ? 1.0 : 0.0);
        AABB bounds = facing.getAxis() == Direction.Axis.X
                ? new AABB(Math.min(face, outer) - CONTACT_TOLERANCE, position.getY(), position.getZ(),
                        Math.max(face, outer) + CONTACT_TOLERANCE, position.getY() + 1.0, position.getZ() + 1.0)
                : new AABB(position.getX(), position.getY(), Math.min(face, outer) - CONTACT_TOLERANCE,
                        position.getX() + 1.0, position.getY() + 1.0, Math.max(face, outer) + CONTACT_TOLERANCE);
        return Optional.of(new BeltContact(
                position.immutable(), conveyor, origin, facingVector.scale(-1.0), new Vec3(0.0, 1.0, 0.0),
                bounds, true, conveyor.getCover() != Blocks.AIR
        ));
    }

    private static double forwardCoordinate(BlockPos position, Direction facing, AABB bounds, boolean maximum) {
        double coordinate;
        if (facing.getAxis() == Direction.Axis.X) {
            coordinate = facing.getStepX() > 0
                    ? (maximum ? bounds.maxX : bounds.minX) - position.getX()
                    : position.getX() + 1.0 - (maximum ? bounds.minX : bounds.maxX);
        } else {
            coordinate = facing.getStepZ() > 0
                    ? (maximum ? bounds.maxZ : bounds.minZ) - position.getZ()
                    : position.getZ() + 1.0 - (maximum ? bounds.minZ : bounds.maxZ);
        }
        return Math.clamp(coordinate, 0.0, 1.0);
    }

    private static double maximumProjection(AABB bounds, Vec3 axis) {
        double x = axis.x >= 0.0 ? bounds.maxX : bounds.minX;
        double z = axis.z >= 0.0 ? bounds.maxZ : bounds.minZ;
        return x * axis.x + z * axis.z;
    }
}
