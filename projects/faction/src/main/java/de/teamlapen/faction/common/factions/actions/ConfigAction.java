package de.teamlapen.faction.common.factions.actions;

import de.teamlapen.faction.api.factions.skills.ISkillPlayer;
import de.teamlapen.faction.common.config.values.ActionConfig;

public abstract class ConfigAction<TFactionPlayer extends ISkillPlayer<TFactionPlayer>, TConfig extends ActionConfig>  extends DefaultAction<TFactionPlayer> {
    protected final TConfig config;

    public ConfigAction(TConfig config) {
        this.config = config;
    }

    @Override
    public boolean isEnabled() {
        return this.config.isEnabled();
    }

    @Override
    public int getCooldown(TFactionPlayer player) {
        return this.config.cooldown(player.asEntity().level());
    }
}
