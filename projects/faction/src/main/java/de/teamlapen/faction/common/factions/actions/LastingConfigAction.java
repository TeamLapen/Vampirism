package de.teamlapen.faction.common.factions.actions;

import de.teamlapen.faction.api.factions.actions.ILastingAction;
import de.teamlapen.faction.api.factions.skills.ISkillPlayer;
import de.teamlapen.faction.common.config.values.ActionConfig;
import de.teamlapen.faction.common.config.values.LastingActionConfig;

public abstract class LastingConfigAction<TFactionPlayer extends ISkillPlayer<TFactionPlayer>, TConfig extends LastingActionConfig> extends ConfigAction<TFactionPlayer, TConfig> implements ILastingAction<TFactionPlayer> {

    public LastingConfigAction(TConfig config) {
        super(config);
    }

    @Override
    public int getDuration(TFactionPlayer player) {
        return this.config.duration(player.asEntity().level());
    }
}
