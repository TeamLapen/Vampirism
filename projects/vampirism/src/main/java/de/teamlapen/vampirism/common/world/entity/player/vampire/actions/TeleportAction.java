package de.teamlapen.vampirism.common.world.entity.player.vampire.actions;

import de.teamlapen.faction.api.factions.actions.IActionResult;
import de.teamlapen.vampirism.api.world.entity.player.vampire.IVampirePlayer;
import de.teamlapen.vampirism.common.config.ModConfig;
import de.teamlapen.vampirism.common.core.ModRefinements;
import de.teamlapen.vampirism.common.core.ModSounds;
import de.teamlapen.vampirism.common.util.UtilLib;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Set;


public class TeleportAction extends DefaultVampireAction {

    private static final int SMOKE_COLOR = 0x101010;
    private static final double SMOKE_SPACING = 0.15;
    private static final int SMOKE_MAX_STEPS = 300;
    private static final double SMOKE_END_GAP = 0.5;

    public TeleportAction() {
        super();
    }

    @Override
    public IActionResult activateServer(@NotNull IVampirePlayer vampire, ActivationContext context) {
        Player player = vampire.asEntity();
        int dist = ModConfig.balance().vaTeleportMaxDistance.get();
        if (vampire.getRefinementHandler().isRefinementEquipped(ModRefinements.TELEPORT_DISTANCE)) {
            dist *= ModConfig.balance().vrTeleportDistanceMod.get();
        }
        HitResult target = UtilLib.getPlayerLookingSpot(player, dist);
        if (target.getType() == HitResult.Type.MISS) {
            player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 1, 1);
            return IActionResult.fail(Component.translatable("message.vampirism.action.teleport.no_target"));
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return IActionResult.SUCCESS;
        }

        // Teleport to slightly in front of the visual hit spot, towards the player. Executed similar to an ender pearl to reduce the risk of getting stuck.
        Vec3 origin = serverPlayer.position();
        Vec3 hitLocation = target.getLocation();
        Vec3 destination = hitLocation.add(hitLocation.vectorTo(origin).normalize().scale(0.5));

        if (serverPlayer.isPassenger()) {
            serverPlayer.stopRiding();
        }
        serverPlayer.teleport(new TeleportTransition((ServerLevel) serverPlayer.level(), destination, Vec3.ZERO, serverPlayer.getYRot(), serverPlayer.getXRot(), Set.of(), TeleportTransition.DO_NOTHING));
        serverPlayer.resetFallDistance();

        spawnSmokeTrail(serverPlayer.level(), origin, serverPlayer.position(), serverPlayer.getBbWidth(), serverPlayer.getBbHeight());
        serverPlayer.level().playSound(null, origin.x(), origin.y(), origin.z(), ModSounds.TELEPORT_AWAY.get(), SoundSource.PLAYERS, 1f, 1f);
        serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), ModSounds.TELEPORT_HERE.get(), SoundSource.PLAYERS, 1f, 1f);
        return IActionResult.SUCCESS;
    }

    /**
     * Draws smoke in the size of the player along the path of the teleport. It grows from faint at the origin to dense
     * at the destination, relative to the distance, so short and long teleports show the whole gradient.
     */
    private static void spawnSmokeTrail(ServerLevel level, Vec3 origin, Vec3 destination, float width, float height) {
        double distance = origin.distanceTo(destination);
        // ends behind the player to keep their view clear
        Vec3 end = destination.lerp(origin, Math.min(1, SMOKE_END_GAP / Math.max(distance, SMOKE_END_GAP)));
        int steps = Mth.clamp(Mth.ceil(distance / SMOKE_SPACING), 15, SMOKE_MAX_STEPS);
        for (int i = 0; i <= steps; i++) {
            float strength = (float) i / steps;
            // the golden ratio spreads consecutive steps evenly over the height of the player
            double y = Mth.lerp(Mth.frac(i * 0.618034), 0.15, height - 0.15);
            Vec3 pos = origin.lerp(end, strength).add(0, y, 0);
            DustParticleOptions smoke = new DustParticleOptions(SMOKE_COLOR, Mth.lerp(strength, 0.6F, 2.6F));
            int count = Math.round(Mth.lerp(strength, 1, 5));
            // overrides the limiter, otherwise the start of long trails is too far away to be shown
            level.sendParticles(smoke, true, false, pos.x(), pos.y(), pos.z(), count, width / 4, 0.1, width / 4, 0);
        }
    }

    @Override
    protected IActionResult canBeUsedByVampire(@NotNull IVampirePlayer vampire) {
        return IActionResult.otherAction(vampire.getActionHandler(), VampireActions.BAT_FORM);
    }

    @Override
    public int getCooldown(@NotNull IVampirePlayer player) {
        int cooldown = ModConfig.balance().vaTeleportCooldown.get() * 20;
        if (player.getRefinementHandler().isRefinementEquipped(ModRefinements.TELEPORT_DISTANCE)) {
            cooldown = (int)(cooldown * ModConfig.balance().vrTeleportCooldownMod.get());
        }
        return cooldown;
    }

    @Override
    public boolean isEnabled() {
        return ModConfig.balance().vaTeleportEnabled.get();
    }

}
