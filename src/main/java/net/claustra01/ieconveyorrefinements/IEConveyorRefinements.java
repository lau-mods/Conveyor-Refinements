package net.claustra01.ieconveyorrefinements;

import net.claustra01.ieconveyorrefinements.pickup.PickupProtection;
import net.claustra01.ieconveyorrefinements.network.ManualPickupPayload;
import net.minecraft.data.structures.SnbtToNbt;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(IEConveyorRefinements.MOD_ID)
public final class IEConveyorRefinements {
    public static final String MOD_ID = "ieconveyorrefinements";

    public IEConveyorRefinements(IEventBus modBus, ModContainer container) {
        NeoForge.EVENT_BUS.addListener(PickupProtection::onItemPickup);
        modBus.addListener(IEConveyorRefinements::gatherData);
        modBus.addListener(IEConveyorRefinements::registerPayloads);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
    }

    private static void gatherData(GatherDataEvent event) {
        event.addProvider(new SnbtToNbt(event.getGenerator().getPackOutput(), event.getInputs()));
        if (event.includeClient()) {
            event.addProvider(new ModLanguageProvider(event.getGenerator().getPackOutput()));
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                ManualPickupPayload.TYPE,
                ManualPickupPayload.STREAM_CODEC,
                ManualPickupPayload::handle
        );
    }
}
