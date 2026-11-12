package net.claustra01.ieconveyorrefinements.conveyor;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record BeltItemPose(Vec3 anchor, float yaw, float pitch, AABB bounds) {
    private static final double SURFACE_OFFSET = 1.0 / 256.0;

    public static BeltItemPose at(Vec3 itemPosition, BeltContact contact, boolean threeDimensional) {
        return at(itemPosition, contact, threeDimensional,
                threeDimensional ? 3.0 / 16.0 : 2.0 / 16.0, 0.5);
    }

    public static BeltItemPose at(
            Vec3 itemPosition, BeltContact contact, boolean threeDimensional,
            double groundTranslationY, double groundScaleY
    ) {
        Vec3 normal = contact.planeNormal();
        double planeDistance = itemPosition.subtract(contact.planeOrigin()).dot(normal);
        // Preserve progress along the belt: projecting along the slope normal
        // would turn IE's vertical bouncing into horizontal jumps as well.
        Vec3 projected = contact.vertical()
                ? itemPosition.subtract(normal.scale(planeDistance))
                : itemPosition.add(0.0, -planeDistance / normal.y, 0.0);
        double lift = threeDimensional
                ? 0.5 * groundScaleY - groundTranslationY + SURFACE_OFFSET
                : SURFACE_OFFSET;
        Vec3 anchor = projected.add(normal.scale(lift));
        Vec3 transport = contact.transportDirection();
        Vec3 yawDirection = Math.abs(transport.x) + Math.abs(transport.z) > 0.001
                ? transport
                : normal.scale(-1.0);
        float yaw = (float)Math.toDegrees(Math.atan2(yawDirection.x, yawDirection.z));
        float pitch = (float)-Math.toDegrees(Math.asin(transport.y));

        Vec3 absoluteNormal = new Vec3(Math.abs(normal.x), Math.abs(normal.y), Math.abs(normal.z));
        double tangentRadius = 0.5 * groundScaleY;
        double normalRadius = threeDimensional ? 0.5 * groundScaleY : 0.02;
        double xRadius = tangentRadius * Math.sqrt(1.0 - absoluteNormal.x * absoluteNormal.x)
                + normalRadius * absoluteNormal.x;
        double yRadius = tangentRadius * Math.sqrt(1.0 - absoluteNormal.y * absoluteNormal.y)
                + normalRadius * absoluteNormal.y;
        double zRadius = tangentRadius * Math.sqrt(1.0 - absoluteNormal.z * absoluteNormal.z)
                + normalRadius * absoluteNormal.z;
        Vec3 center = threeDimensional ? anchor.add(normal.scale(groundTranslationY)) : anchor;
        AABB bounds = new AABB(
                center.x - xRadius, center.y - yRadius, center.z - zRadius,
                center.x + xRadius, center.y + yRadius, center.z + zRadius
        );
        return new BeltItemPose(anchor, yaw, pitch, bounds);
    }
}
