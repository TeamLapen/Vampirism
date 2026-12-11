package de.teamlapen.vampirism.common.world.entity.player.vampire.actions;

import de.teamlapen.faction.api.factions.IFaction;
import de.teamlapen.faction.api.factions.IFactionEntity;
import de.teamlapen.faction.api.factions.actions.IActionResult;
import de.teamlapen.faction.api.factions.actions.ILastingAction;
import de.teamlapen.faction.common.core.DefaultFactions;
import de.teamlapen.vampirism.api.world.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.common.config.ModConfig;
import de.teamlapen.vampirism.common.world.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.common.world.entity.player.vampire.properties.VampireDisguise;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * Disguise skill
 */
public class DisguiseAction extends DefaultVampireAction implements ILastingAction<IVampirePlayer> {

    private static final double AGGRO_RESET_RADIUS = 64;

    public DisguiseAction() {
        super();
    }

    @Override
    public IActionResult activateServer(IVampirePlayer player, ActivationContext context) {
        activate(player);
        return IActionResult.SUCCESS;
    }

    protected void activate(IVampirePlayer player) {
        player.getDisguise().disguiseAs(DefaultFactions.NEUTRAL);
    }

    @Override
    public int getCooldown(IVampirePlayer player) {
        return ModConfig.balance().vaDisguiseCooldown.get() * 20;
    }

    @Override
    public int getDuration(IVampirePlayer player) {
        return ModConfig.balance().vaDisguiseDuration.get() * 20;
    }

    @Override
    public boolean isEnabled() {
        return ModConfig.balance().vaDisguiseEnabled.get();
    }

    @Override
    public void onActivatedClient(IVampirePlayer player) {
        activate(player);
    }

    @Override
    public void onDeactivated(IVampirePlayer player) {
        player.getDisguise().unDisguise();
        if (player instanceof VampirePlayer vampire) {
            clearDisguiseAggro(vampire);
        }
    }

    /**
     * While disguised, mobs that usually ignore vampires may target the player. Once the disguise ends, they would keep that target.
     * Reset the target of every such mob the player has not attacked during the disguise. Mobs that are actually hostile to the player will pick them up again on their own.
     */
    private void clearDisguiseAggro(VampirePlayer vampire) {
        Player player = vampire.asEntity();
        if (player.level().isClientSide()) return;
        VampireDisguise disguise = vampire.getDisguise();
        player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(AGGRO_RESET_RADIUS), mob -> mob.getTarget() == player && !disguise.hasAttackedWhileDisguised(mob)).forEach(mob -> {
            if (!(mob instanceof IFactionEntity factionEntity) || IFaction.is(factionEntity.getFaction(), vampire.getFaction())) {
                mob.setTarget(null);
            }
        });
        disguise.clearAttackedEntities();
    }

    @Override
    public void onReActivatedServer(IVampirePlayer player) {
        activate(player);
    }

    @Override
    public boolean onUpdate(de.teamlapen.vampirism.api.world.entity.player.vampire.IVampirePlayer player) {
        return ILastingAction.super.onUpdate(player);
    }

}
