package net.claustra01.ieconveyorrefinements;

import net.claustra01.ieconveyorrefinements.pickup.PickupProtection;
import net.claustra01.ieconveyorrefinements.network.ManualPickupPayload;
import net.minecraft.data.structures.SnbtToNbt;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.data.event.GatherDataEvent;

@Mod(IEConveyorRefinements.MOD_ID)
public final class IEConveyorRefinements {
    public static final String MOD_ID = "ieconveyorrefinements";

    public IEConveyorRefinements() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        MinecraftForge.EVENT_BUS.addListener(PickupProtection::onItemPickup);
        modBus.addListener(IEConveyorRefinements::gatherData);
        ManualPickupPayload.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
    }

    private static void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(true, new SnbtToNbt(event.getGenerator().getPackOutput(), event.getInputs()));
        if (event.includeClient()) {
            event.getGenerator().addProvider(true, new ModLanguageProvider(event.getGenerator().getPackOutput()));
        }
    }
}
