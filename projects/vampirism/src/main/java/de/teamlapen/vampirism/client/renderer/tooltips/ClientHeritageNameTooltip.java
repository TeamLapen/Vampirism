package de.teamlapen.vampirism.client.renderer.tooltips;

import de.teamlapen.vampirism.client.gui.components.HeritageNameRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

public class ClientHeritageNameTooltip implements ClientTooltipComponent {

    private final HeritageNameTooltip tooltip;

    public ClientHeritageNameTooltip(HeritageNameTooltip tooltip) {
        this.tooltip = tooltip;
    }

    @Override
    public int getHeight(Font font) {
        return 10;
    }

    @Override
    public int getWidth(Font font) {
        return HeritageNameRenderer.width(font, this.tooltip.name());
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        HeritageNameRenderer.draw(graphics, font, this.tooltip.name(), x, y, 0xFFFFFFFF, true, HeritageNameRenderer.Ink.TOOLTIP);
    }
}
