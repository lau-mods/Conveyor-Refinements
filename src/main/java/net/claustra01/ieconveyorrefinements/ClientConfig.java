package net.claustra01.ieconveyorrefinements;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue BELT_ITEM_VISUALS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        BELT_ITEM_VISUALS = builder
                .translation("config.ieconveyorrefinements.beltItemVisuals")
                .define("beltItemVisuals", true);
        SPEC = builder.build();
    }

    private ClientConfig() {
    }
}
