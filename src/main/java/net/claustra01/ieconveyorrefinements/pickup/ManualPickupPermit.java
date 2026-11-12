package net.claustra01.ieconveyorrefinements.pickup;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public final class ManualPickupPermit {
    private static final ThreadLocal<Permit> ACTIVE = new ThreadLocal<>();

    private ManualPickupPermit() {
    }

    public static boolean allows(Player player, ItemEntity item) {
        Permit permit = ACTIVE.get();
        return permit != null && permit.player().equals(player.getUUID()) && permit.item().equals(item.getUUID());
    }

    public static void run(Player player, ItemEntity item, Runnable pickup) {
        ACTIVE.set(new Permit(player.getUUID(), item.getUUID()));
        try {
            pickup.run();
        } finally {
            ACTIVE.remove();
        }
    }

    private record Permit(UUID player, UUID item) {
    }
}
