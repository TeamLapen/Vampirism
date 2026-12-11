package de.teamlapen.vampirism.client.gui.overlay;

import de.teamlapen.faction.client.gui.overlay.TextureOverlay;
import de.teamlapen.vampirism.api.util.VIdentifier;
import de.teamlapen.vampirism.common.config.ModConfig;
import de.teamlapen.vampirism.common.core.ModDataComponents;
import de.teamlapen.vampirism.common.world.entity.player.hunter.HunterPlayer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class NearbyVampireOverlay extends TextureOverlay {

    public static final Identifier AWARENESS_TEXTURE = VIdentifier.mod("textures/gui/overlay/awareness.png");

    @Override
    public void render(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
        if (canRenderOverlays() && ModConfig.client().showNearbyVampireOverlay.get()) {
            Double relativeDistance = HunterPlayer.get(this.player()).get(ModDataComponents.HUNTER_SIXTH_SENSE);
            if (relativeDistance != null) {
                guiGraphics.pose().pushMatrix();
                scaleBy(relativeDistance.floatValue(), 1 / 4f, 2F, 1.0F, guiGraphics);
                renderTextureOverlay(guiGraphics, AWARENESS_TEXTURE, 1.0F);
                guiGraphics.pose().popMatrix();
            }
        }
    }
}
