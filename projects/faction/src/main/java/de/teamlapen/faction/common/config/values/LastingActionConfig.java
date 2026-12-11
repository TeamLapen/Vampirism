package de.teamlapen.faction.common.config.values;

import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

public class LastingActionConfig extends ActionConfig {

    public ModConfigSpec.IntValue duration;

    private final int defaultDuration;

    public LastingActionConfig(String name, int cooldown, int defaultDuration) {
        super(name, cooldown);
        this.defaultDuration = defaultDuration;
    }

    @Override
    protected void register(ModConfigSpec.Builder builder) {
        super.register(builder);
        this.duration = builder
                .comment(String.format("Duration for action: %s", name), "In seconds")
                .defineInRange(String.format("%sDuration", name), defaultDuration, 1, Integer.MAX_VALUE);
    }

    public int duration(Level level) {
        return this.duration.getAsInt();
    }
}
