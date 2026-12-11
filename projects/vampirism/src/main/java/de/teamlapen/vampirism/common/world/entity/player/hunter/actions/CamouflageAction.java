package de.teamlapen.vampirism.common.world.entity.player.hunter.actions;

import de.teamlapen.faction.api.factions.actions.IActionResult;
import de.teamlapen.faction.api.factions.actions.ILastingAction;
import de.teamlapen.faction.common.config.values.LastingActionConfig;
import de.teamlapen.faction.common.factions.actions.DefaultAction;
import de.teamlapen.faction.common.factions.actions.LastingConfigAction;
import de.teamlapen.vampirism.api.world.entity.player.hunter.IHunterPlayer;
import de.teamlapen.vampirism.common.config.BalanceConfig;
import de.teamlapen.vampirism.common.config.ModConfig;
import de.teamlapen.vampirism.common.world.entity.player.hunter.HunterPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Allows a hunter player to camouflage themselves which makes them less visible and reduces the detection radius for mobs
 */
public class CamouflageAction extends LastingConfigAction<IHunterPlayer, CamouflageAction.Config> implements ILastingAction<IHunterPlayer> {
    public static final int FADE_TICKS = 20;

    public CamouflageAction() {
        super(ModConfig.balance().haCamouflage);
    }

    @Override
    public IActionResult activateServer(IHunterPlayer player, ActivationContext context) {
        ((HunterPlayer) player).getSpecialAttributes().activateCamouflage();
        return IActionResult.SUCCESS;
    }

    @Override
    public IActionResult canBeUsedBy(IHunterPlayer player) {
        return IActionResult.otherAction(player.getActionHandler(), HunterActions.SIXTH_SENSE);
    }

    @Override
    public void onActivatedClient(IHunterPlayer player) {
        ((HunterPlayer) player).getSpecialAttributes().activateCamouflage();

    }

    @Override
    public void onDeactivated(IHunterPlayer player) {
        ((HunterPlayer) player).getSpecialAttributes().resetCamouflage();

    }

    @Override
    public void onReActivatedServer(IHunterPlayer player) {
        ((HunterPlayer) player).getSpecialAttributes().activateCamouflage();

    }

    @Override
    public boolean onUpdate(IHunterPlayer player) {
        ((HunterPlayer) player).getSpecialAttributes().increaseCamouflageTicks();
        return false;
    }

    public static class Config extends LastingActionConfig {

        private ModConfigSpec.DoubleValue haCamouflageVisibilityMod;
        private ModConfigSpec.IntValue haCamouflageInvisibleSQ;

        public Config() {
            super("camouflage", 0, Integer.MAX_VALUE);
        }

        @Override
        protected void register(ModConfigSpec.Builder builder) {
            this.haCamouflageVisibilityMod = builder
                    .comment("Multiplier applied to mob detection radius while a hunter is in camouflage.")
                    .defineInRange("camouflageVisibilityMod", 0.2D, 0, 1);
            this.haCamouflageInvisibleSQ = builder
                    .comment("Squared distance within which a hunter in camouflage is completely invisible to mobs.")
                    .defineInRange("camouflageInvisibleSQ", 256, 1, Integer.MAX_VALUE);
        }
    }

}
