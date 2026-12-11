package de.teamlapen.faction.common.config.values;

import net.neoforged.neoforge.common.ModConfigSpec;

public abstract class ConfigHolder {
    protected final String name;

    public ConfigHolder(String name) {
        this.name = name;
    }

    public final void registerAll(ModConfigSpec.Builder builder) {
        builder.push(name);
        register(builder);
        builder.pop();
    }

    protected abstract void register(ModConfigSpec.Builder builder);
}
