package de.teamlapen.faction.common.config.values;

import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

public class ActionConfig extends ConfigHolder {

    private ModConfigSpec.IntValue cooldown;
    private ModConfigSpec.BooleanValue enabled;

    private final int defaultCooldown;

    public ActionConfig(String name, int cooldown) {
        super(name);
        this.defaultCooldown = cooldown;
    }

    @Override
    protected void register(ModConfigSpec.Builder builder) {
        this.enabled = builder
                .comment(String.format("When disabled, the action can not be used: %s", this.name))
                .define(String.format("%sEnabled", this.name), true);
        this.cooldown = builder
                .comment(String.format("Cooldown for action: %s", this.name), "In seconds")
                .defineInRange(String.format("%sCooldown", this.name), this.defaultCooldown, 1, Integer.MAX_VALUE);
    }

    public boolean isEnabled() {
        return this.enabled.getAsBoolean();
    }

    public int cooldown(Level level){
        return this.cooldown.getAsInt();
    }


}
