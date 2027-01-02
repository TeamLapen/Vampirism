package de.teamlapen.vampirism.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import de.teamlapen.vampirism.api.util.VIdentifier;
import de.teamlapen.vampirism.common.core.ModAttachments;
import de.teamlapen.vampirism.common.features.heritage.HeritageResearchStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Shows the progress of a heritage research above the lectern: runes circle above the book and light up one after
 * another. If the research is paused because bookshelves are missing, the runes stop and turn gray and a bookshelf
 * appears above them.
 */
public final class HeritageResearchRenderer {

    private static final double VIEW_DISTANCE = 8;
    private static final FontDescription RUNE_FONT = new FontDescription.Resource(VIdentifier.mc("alt"));
    /**
     * One rune for each of the {@link HeritageResearchStatus#STEPS}
     */
    private static final String RUNES = "HERITAGBLD";
    private static final float RUNE_SCALE = 0.022f;
    private static final float CIRCLE_HEIGHT = 1.55f;
    private static final float CIRCLE_RADIUS = 0.55f;
    private static final float TURN_MILLIS = 24000;
    private static final float PULSE_MILLIS = 2000;
    private static final float SHELF_HEIGHT = 1.9f;
    private static final float SHELF_SCALE = 0.4f;
    /**
     * Matches the glyphs flying to the lectern
     */
    private static final int COMPLETED_COLOR = 0xFFD94DF2;
    private static final int PAUSED_COLOR = 0xFF909090;
    private static final int PENDING_COLOR = 0x60301038;

    private HeritageResearchRenderer() {
    }

    /**
     * @return what to show above the lectern, or null if there is no research or the camera is too far away
     */
    public static @Nullable RenderState extract(LecternBlockEntity lectern, Vec3 cameraPosition) {
        HeritageResearchStatus status = lectern.getExistingDataOrNull(ModAttachments.HERITAGE_RESEARCH_STATUS);
        if (status == null || !lectern.hasLevel() || !lectern.getBlockPos().closerToCenterThan(cameraPosition, VIEW_DISTANCE)) {
            return null;
        }
        ItemStackRenderState missingShelf = new ItemStackRenderState();
        if (!status.active()) {
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(missingShelf, Items.BOOKSHELF.getDefaultInstance(), ItemDisplayContext.GUI, lectern.getLevel(), null, 0);
        }
        return new RenderState(status, missingShelf);
    }

    public static void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector nodeCollector, CameraRenderState camera) {
        float rotation = state.status.active() ? Util.getMillis() % (long) TURN_MILLIS / TURN_MILLIS * Mth.TWO_PI : 0;
        for (int i = 0; i < HeritageResearchStatus.STEPS; i++) {
            float angle = rotation + i * Mth.TWO_PI / HeritageResearchStatus.STEPS;
            FormattedCharSequence rune = Component.literal(RUNES.substring(i, i + 1)).withStyle(style -> style.withFont(RUNE_FONT)).getVisualOrderText();
            poseStack.pushPose();
            poseStack.translate(0.5f + CIRCLE_RADIUS * Mth.cos(angle), CIRCLE_HEIGHT + 0.04f * Mth.sin(angle * 2), 0.5f + CIRCLE_RADIUS * Mth.sin(angle));
            poseStack.mulPose(camera.orientation);
            poseStack.scale(RUNE_SCALE, -RUNE_SCALE, RUNE_SCALE);
            nodeCollector.submitText(poseStack, -Minecraft.getInstance().font.width(rune) / 2f, -4, rune, false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, getRuneColor(i, state.status), 0, 0);
            poseStack.popPose();
        }
        if (!state.status.active()) {
            poseStack.pushPose();
            poseStack.translate(0.5f, SHELF_HEIGHT, 0.5f);
            poseStack.mulPose(camera.orientation);
            poseStack.scale(SHELF_SCALE, SHELF_SCALE, SHELF_SCALE);
            state.missingShelf.submit(poseStack, nodeCollector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    private static int getRuneColor(int index, HeritageResearchStatus status) {
        if (index < status.step()) {
            return status.active() ? COMPLETED_COLOR : PAUSED_COLOR;
        }
        if (index > status.step() || !status.active()) {
            return PENDING_COLOR;
        }
        float pulse = 0.5f - 0.5f * Mth.cos(Util.getMillis() % (long) PULSE_MILLIS / PULSE_MILLIS * Mth.TWO_PI);
        return ARGB.srgbLerp(pulse, PENDING_COLOR, COMPLETED_COLOR);
    }

    public record RenderState(HeritageResearchStatus status, ItemStackRenderState missingShelf) {
    }
}
