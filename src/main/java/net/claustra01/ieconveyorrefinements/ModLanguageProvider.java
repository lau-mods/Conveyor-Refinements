package net.claustra01.ieconveyorrefinements;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, IEConveyorRefinements.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("config.ieconveyorrefinements.beltItemVisuals", "Ground items on conveyors");
    }
}
