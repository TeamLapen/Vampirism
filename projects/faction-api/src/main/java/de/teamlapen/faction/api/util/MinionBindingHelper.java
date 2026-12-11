package de.teamlapen.faction.api.util;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.Random;
import java.util.UUID;

/**
 * Helpers for deciding whether an entity can be bound as a minion by a lord player.
 * <p>
 * All results are derived from the entity's UUID, so they are stable across saves and reloads without storing anything.
 */
@SuppressWarnings("unused")
public class MinionBindingHelper {

    private static final long BIND_SALT = 0x5EED_B1D1_0000_0001L;
    private static final long MESSAGE_SALT = 0x5EED_B1D1_0000_0002L;

    /**
     * Chance that an entity of the given level can be bound.
     * Level 0 is always bindable, max level uses {@code minChance}. The chance drops quadratically in between.
     */
    public static double getBindChance(int level, int maxLevel, double minChance) {
        if (maxLevel <= 0 || level <= 0) return 1;
        double t = Math.min(1, level / (double) maxLevel);
        return minChance + (1 - minChance) * (1 - t) * (1 - t);
    }

    /**
     * @return whether the given entity can be bound, stable for the entity's lifetime
     */
    public static boolean canBeBound(Entity entity, int level, int maxLevel, double minChance) {
        return random(entity, BIND_SALT).nextDouble() < getBindChance(level, maxLevel, minChance);
    }

    /**
     * @return a stable index in [0, count) for the given entity
     */
    public static int getStableIndex(Entity entity, int count) {
        return random(entity, MESSAGE_SALT).nextInt(count);
    }

    /**
     * @param keyPrefix translation key prefix, the suffix {@code 1..count} is appended
     * @return a refusal message that is always the same for the given entity
     */
    public static Component getStableMessage(Entity entity, String keyPrefix, int count) {
        return Component.translatable(keyPrefix + (getStableIndex(entity, count) + 1));
    }

    private static Random random(Entity entity, long salt) {
        UUID uuid = entity.getUUID();
        return new Random(uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits() ^ salt);
    }
}
