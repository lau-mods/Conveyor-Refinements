package net.claustra01.ieconveyorrefinements;

import net.claustra01.ieconveyorrefinements.pickup.PickupProtection;
import net.minecraft.data.structures.SnbtToNbt;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@Mod(IEConveyorRefinements.MOD_ID)
public final class IEConveyorRefinements {
    public static final String MOD_ID = "ieconveyorrefinements";

    public IEConveyorRefinements(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(PickupProtection::onItemPickup);
        modBus.addListener(IEConveyorRefinements::gatherData);
    }

    private static void gatherData(GatherDataEvent event) {
        event.addProvider(new SnbtToNbt(event.getGenerator().getPackOutput(), event.getInputs()));
    }
}
