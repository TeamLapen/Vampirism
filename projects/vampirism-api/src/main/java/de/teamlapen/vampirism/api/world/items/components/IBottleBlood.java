package de.teamlapen.vampirism.api.world.items.components;

import de.teamlapen.vampirism.api.VReference;
import org.jetbrains.annotations.Range;

/**
 * Interface for components that have a blood bottle level.
 * Should only be used by the blood bottle item.
 */
public interface IBottleBlood {

    int MAX_VALUE = 5;
    /**
     * Amount of mB per bottle blood level. One level equals one blood in the player's blood stats
     */
    int MULTIPLIER = VReference.FOOD_TO_FLUID_BLOOD;

    @Range(from = 0, to = MAX_VALUE)
    int blood();
}
