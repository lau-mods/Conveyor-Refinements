package net.claustra01.ieconveyorrefinements.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public record BeltContact(
        BlockPos conveyorPosition,
            Vec3 planeOrigin,
        Vec3 planeNormal,
        Vec3 transportDirection,
            boolean vertical,
        boolean covered
) {
}
