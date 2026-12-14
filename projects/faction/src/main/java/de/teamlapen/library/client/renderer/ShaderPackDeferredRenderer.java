package de.teamlapen.library.client.renderer;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import de.teamlapen.faction.api.client.IShaderPackDeferredRenderer;
import de.teamlapen.faction.api.client.ShaderHandler;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fStack;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Keeps the mod's own shaders visible while an Iris shader pack is active.
 * <p>
 * A pack replaces the programs of the vanilla pipelines it knows about and renders the level into its own
 * buffers, then overwrites the main colour target with its final pass. The mod's pipelines are not among the
 * ones it knows, so they keep their own programs - but whatever they draw during the level render lands in a
 * target the final pass paints over, and they vanish. Mapping them onto one of the pack's programs instead would
 * make them visible, but as whatever that program draws rather than as the effect.
 * <p>
 * So while a pack is active these draws are held back until {@link RenderLevelStageEvent.AfterLevel}, which fires
 * after the final pass: the main target then holds the pack's finished image, and its depth is still the scene's,
 * since the pack renders into it directly. The effects come out unlit by the pack, which they are not
 * written to be anyway - they are emissive magic, drawn the way they would be without one.
 * <p>
 * Without a pack all of this steps aside, and geometry goes through the {@link SubmitNodeCollector} as usual.
 */
public class ShaderPackDeferredRenderer implements IShaderPackDeferredRenderer {

    /**
     * Geometry built at submit time, in submission order per render type. Building it right away rather than
     * holding the renderer callbacks keeps them from reading render states that are pooled and refilled by the
     * time the level is done.
     */
    private final Map<RenderType, Pending> PENDING = new LinkedHashMap<>();

    private @Nullable GpuBufferSlice levelFog;

    /**
     * @return whether effects should be drawn after the level, rather than during it
     */
    @Override
    public boolean drawAfterLevel() {
        return ShaderHandler.areShadersActive();
    }

    /**
     * @return whether the current submission is for a shader pack's shadow map, which these effects take no
     * part in - submitting for it would add a second copy at the shadow camera's pose
     */
    @Override
    public boolean isShadowPass() {
        return ShaderHandler.isRenderingShadowPass();
    }

    /**
     * Stand-in for {@link SubmitNodeCollector#submitCustomGeometry} for render types with the mod's own shaders.
     */
    @Override
    public void submitCustomGeometry(SubmitNodeCollector collector, PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer renderer) {
        if (isShadowPass()) {
            return;
        }
        if (!drawAfterLevel()) {
            collector.submitCustomGeometry(poseStack, renderType, renderer);
            return;
        }
        Pending pending = PENDING.computeIfAbsent(renderType, Pending::new);
        renderer.render(poseStack.last(), pending.builder());
    }

    /**
     * Runs a draw made after the level with the fog the level was drawn with. By the time the level is done the
     * shader fog is whatever the pack's passes left behind, so it is captured while it is still the level's.
     */
    @Override
    public void withLevelFog(Runnable draw) {
        GpuBufferSlice previousFog = RenderSystem.getShaderFog();
        if (levelFog != null) {
            RenderSystem.setShaderFog(levelFog);
        }
        try {
            draw.run();
        } finally {
            if (previousFog != null) {
                RenderSystem.setShaderFog(previousFog);
            }
        }
    }

    @SubscribeEvent
    public void onAfterWeather(RenderLevelStageEvent.AfterWeather event) {
        levelFog = RenderSystem.getShaderFog();
    }

    /**
     * Runs before the other after level draws, so the volumes, which do not write depth, end up over the
     * geometry here, which does.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (PENDING.isEmpty()) {
            return;
        }
        // The level's view rotation has been popped off the stack by now, and the poses captured at submit time
        // are camera-relative without it, as they always are.
        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix();
        modelViewStack.mul(event.getModelViewMatrix());
        try {
            withLevelFog(() -> PENDING.values().forEach(Pending::draw));
        } finally {
            modelViewStack.popMatrix();
        }
    }

    private static final class Pending {
        private final RenderType renderType;
        private final ByteBufferBuilder buffer;
        private @Nullable BufferBuilder builder;

        private Pending(RenderType renderType) {
            this.renderType = renderType;
            this.buffer = new ByteBufferBuilder(renderType.bufferSize());
        }

        private BufferBuilder builder() {
            if (this.builder == null) {
                this.builder = new BufferBuilder(this.buffer, this.renderType.mode(), this.renderType.format());
            }
            return this.builder;
        }

        /**
         * Same as {@code MultiBufferSource.BufferSource#endBatch} does for a single render type.
         */
        private void draw() {
            if (this.builder == null) {
                return;
            }
            MeshData mesh = this.builder.build();
            this.builder = null;
            if (mesh != null) {
                if (this.renderType.sortOnUpload()) {
                    mesh.sortQuads(this.buffer, RenderSystem.getProjectionType().vertexSorting());
                }
                this.renderType.draw(mesh);
            }
        }
    }
}
