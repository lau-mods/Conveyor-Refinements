package net.claustra01.ieconveyorrefinements.conveyor;

import blusunrize.immersiveengineering.api.tool.conveyor.IConveyorBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record BeltContact(
        BlockPos conveyorPosition,
        IConveyorBelt conveyor,
        Vec3 planeOrigin,
        Vec3 planeNormal,
        Vec3 transportDirection,
        AABB bounds,
        boolean vertical,
        boolean covered
) {
}
