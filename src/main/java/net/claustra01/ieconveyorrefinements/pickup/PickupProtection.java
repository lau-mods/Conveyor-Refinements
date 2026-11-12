package net.claustra01.ieconveyorrefinements.pickup;

import net.claustra01.ieconveyorrefinements.conveyor.BeltSurfaces;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

public final class PickupProtection {
    private PickupProtection() {
    }

    public static boolean shouldBlock(Player player, ItemEntity item) {
        return !player.level().isClientSide()
                && !ManualPickupPermit.allows(player, item)
                && BeltSurfaces.find(player.level(), item).isPresent();
    }

    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (shouldBlock(event.getPlayer(), event.getItemEntity())) {
            event.setCanPickup(TriState.FALSE);
        }
    }
}
