package de.teamlapen.vampirism.client.renderer.entities.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import de.teamlapen.vampirism.client.core.ModEntityRenderStates;
import de.teamlapen.vampirism.client.renderer.entities.ConvertedCreatureRenderer;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Render the vampire overlay for converted creatures
 */
public class ConvertedVampireEntityLayer<Z extends LivingEntityRenderState, U extends EntityModel<Z>> extends RenderLayer<Z, U> {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Overlay texture for adults. If null it is derived from the entity type: {@code <namespace>:textures/entity/overlay/<path>.png}.
     * Babies use a separate model and texture layout, so their overlay is {@code <overlay>_baby.png}.
     */
    @Nullable
    private Overlay adult;
    @Nullable
    private Overlay baby;

    public ConvertedVampireEntityLayer(RenderLayerParent<Z, U> entityRendererIn) {
        this(entityRendererIn, null);
    }

    public ConvertedVampireEntityLayer(RenderLayerParent<Z, U> entityRendererIn, @Nullable Identifier overlay) {
        super(entityRendererIn);
        if (overlay != null) {
            setOverlay(overlay);
        }
    }

    private void setOverlay(Identifier overlay) {
        this.adult = new Overlay(overlay);
        this.baby = new Overlay(overlay.withPath(path -> path.replaceFirst("\\.png$", "_baby.png")));
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector nodeCollector, int packedLight, Z renderState, float yRot, float xRot) {
        if (!renderState.isInvisible) {
            if (this.adult == null) {
                setOverlay(renderState.entityType.builtInRegistryHolder().key().identifier().withPrefix("textures/entity/overlay/").withSuffix(".png"));
            }
            Overlay overlay = renderState.isBaby ? this.baby : this.adult;
            //noinspection DataFlowIssue
            if (overlay.exists()) {
                renderColoredCutoutModel(this.getParentModel(), overlay.texture, poseStack, nodeCollector, packedLight, renderState, -1, 1);
            }
        }
    }

    private static class Overlay {
        private final Identifier texture;
        @Nullable
        private Boolean exists;

        private Overlay(Identifier texture) {
            this.texture = texture;
        }

        private boolean exists() {
            if (this.exists == null) {
                this.exists = Minecraft.getInstance().getResourceManager().getResource(this.texture).isPresent();
                if (!this.exists) {
                    LOGGER.warn("Missing converted creature overlay texture {}", this.texture);
                }
            }
            return this.exists;
        }
    }
}
