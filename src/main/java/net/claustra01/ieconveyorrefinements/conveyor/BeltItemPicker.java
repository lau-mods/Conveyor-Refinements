package net.claustra01.ieconveyorrefinements.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.function.BiFunction;

public final class BeltItemPicker {
    private BeltItemPicker() {
    }

    public static Optional<ItemEntity> pick(
            Level level,
            Entity viewer,
            Vec3 start,
            Vec3 end,
            boolean useDisplayBounds,
            BiFunction<ItemEntity, BeltContact, BeltItemPose> displayPose
    ) {
        ItemEntity selected = null;
        double selectedDistance = Double.MAX_VALUE;
        AABB search = new AABB(start, end).inflate(0.75);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, search, ItemEntity::isAlive)) {
            BeltContact contact = BeltSurfaces.find(level, item).orElse(null);
            if (contact == null || contact.covered()) {
                continue;
            }
            AABB bounds = useDisplayBounds
                    ? displayPose.apply(item, contact).bounds()
                    : item.getBoundingBox();
            Optional<Vec3> intersection = bounds.clip(start, end);
            if (intersection.isEmpty() || isBlocked(level, viewer, start, intersection.get(), contact.conveyorPosition())) {
                continue;
            }
            double distance = start.distanceToSqr(intersection.get());
            if (distance < selectedDistance) {
                selected = item;
                selectedDistance = distance;
            }
        }
        return Optional.ofNullable(selected);
    }

    public static boolean isVisible(Level level, Entity viewer, ItemEntity item, BeltContact contact, Vec3 start, Vec3 end) {
        return !contact.covered() && java.util.List.of(
                        item.getBoundingBox(),
                        BeltItemPose.at(item.position(), contact, false).bounds(),
                        BeltItemPose.at(item.position(), contact, true).bounds()
                ).stream()
                    .map(candidate -> candidate.clip(start, end))
                    .flatMap(Optional::stream)
                    .anyMatch(hit -> !isBlocked(level, viewer, start, hit, contact.conveyorPosition()));
    }

    private static boolean isBlocked(Level level, Entity viewer, Vec3 start, Vec3 end, BlockPos conveyorPosition) {
        BlockHitResult hit = level.clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer
        ));
        if (hit.getType() == HitResult.Type.MISS) {
            return false;
        }
        BlockPos hitPosition = hit.getBlockPos();
        return !hitPosition.equals(conveyorPosition);
    }
}
