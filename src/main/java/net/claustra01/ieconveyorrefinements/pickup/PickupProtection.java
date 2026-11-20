package net.claustra01.ieconveyorrefinements.pickup;

import net.claustra01.ieconveyorrefinements.conveyor.BeltSurfaces;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;

public final class PickupProtection {
    private PickupProtection() {
    }

    public static boolean shouldBlock(Player player, ItemEntity item) {
        return !player.level().isClientSide()
                && !ManualPickupPermit.allows(player, item)
                && BeltSurfaces.find(player.level(), item).isPresent();
    }

    public static void onItemPickup(EntityItemPickupEvent event) {
        if (shouldBlock(event.getEntity(), event.getItem())) {
            event.setCanceled(true);
        }
    }
}
