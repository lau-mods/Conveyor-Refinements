package net.claustra01.ieconveyorrefinements;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue BELT_ITEM_VISUALS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        BELT_ITEM_VISUALS = builder
                .translation("config.ieconveyorrefinements.beltItemVisuals")
                .define("beltItemVisuals", true);
        SPEC = builder.build();
    }

    private ClientConfig() {
    }
}
