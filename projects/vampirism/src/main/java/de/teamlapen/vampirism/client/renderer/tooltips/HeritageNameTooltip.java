package de.teamlapen.vampirism.client.renderer.tooltips;

import de.teamlapen.vampirism.common.features.heritage.HeritageName;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * Tooltip data for the name of a heritage member, drawn with its ink blots and corruption.
 */
public record HeritageNameTooltip(HeritageName name) implements TooltipComponent {
}
