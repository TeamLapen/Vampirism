package de.teamlapen.vampirism.client.renderer.bloodvision;

import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import de.teamlapen.faction.api.client.ShaderHandler;
import de.teamlapen.faction.client.IMinecraftAccessor;
import de.teamlapen.library.client.renderer.NoOpOutlineBufferSource;
import de.teamlapen.vampirism.api.util.VIdentifier;
import de.teamlapen.vampirism.client.core.ModEntityRenderStates;
import de.teamlapen.vampirism.client.renderer.bloodvision.entries.BloodEntityEntry;
import de.teamlapen.vampirism.client.renderer.bloodvision.entries.IEntityEntry;
import de.teamlapen.vampirism.client.renderer.bloodvision.entries.PoisonBloodEntry;
import de.teamlapen.vampirism.common.config.ModConfig;
import de.teamlapen.vampirism.common.world.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.misc.extension.client.ILevelRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelPartFeatureRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jetbrains.annotations.UnknownNullability;
import org.jspecify.annotations.Nullable;
import org.joml.Matrix4fStack;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Renders the vampire blood vision. Entities with blood near the player show up as clouds of blood, from pale to deep red
 * depending on how much blood they have left, and poisonous ones in green with the garlic vision skill.
 * <p>
 * The entities are first drawn as flat colored silhouettes into a separate target ({@link #bloodVisionTarget}), with its
 * own depth so that they are visible through walls, and using the nearest surface of each entity so that overlapping
 * model parts merge into one shape. The {@code vampirism:blood_vision} post chain then composites them onto the world:
 * dimmed world with a crimson vignette, and the silhouettes heavily blurred into colored clouds.
 * <p>
 * Shader parameters that change every frame are passed through the 1x1 {@link #paramsTarget}, as post chain uniforms are static.
 * <p>
 * With a shader pack the world is only finished once the pack's final pass has run, so everything is done after the
 * level instead (see {@link de.teamlapen.faction.api.client.IShaderPackDeferredRenderer}). The silhouettes take no part
 * in the pack's rendering, so the vision looks the same with and without one.
 */
public class BloodVisionRenderer implements IMinecraftAccessor {
    private static final int BLOOD_VISION_FADE_TICKS = 80;
    private static final Identifier POST_CHAIN = VIdentifier.mod("blood_vision");
    private static final Identifier TARGET_ID = VIdentifier.mod("blood_vision");
    private static final Identifier PARAMS_TARGET_ID = VIdentifier.mod("blood_vision_params");
    private static final Set<Identifier> TARGETS = Set.of(PostChain.MAIN_TARGET_ID, TARGET_ID, PARAMS_TARGET_ID);

    private static @Nullable RenderTarget bloodVisionTarget;
    private static @Nullable RenderTarget paramsTarget;

    private int bloodVisionTicks = 0;
    private int lastBloodVisionTicks = 0;
    private boolean hasGarlicVision;
    private double maxDistanceSq;

    private final SubmitNodeStorage nodeCollector = new SubmitNodeStorage();
    private final OutlineBufferSource noOp = new NoOpOutlineBufferSource();
    @UnknownNullability
    private SilhouetteBufferSource silhouetteBuffer;
    private List<IEntityEntry> cachedEntityRenderStates = List.of();

    /**
     * @return the target the blood vision silhouettes are rendered to. Used by {@link de.teamlapen.vampirism.client.core.ModRenderPipelines#BLOOD_VISION_TARGET}
     */
    public static @Nullable RenderTarget bloodVisionTarget() {
        return bloodVisionTarget;
    }

    public void create(RegisterRenderBuffersEvent event) {
        this.silhouetteBuffer = new SilhouetteBufferSource(new ByteBufferBuilder(786432));
    }

    @SubscribeEvent
    public void onExtract(ExtractLevelRenderStateEvent event) {
        if (!shouldRenderBloodVision()) {
            this.cachedEntityRenderStates = List.of();
            return;
        }
        this.hasGarlicVision = VampirePlayer.get(player()).getSkillProperties().blood_vision_garlic;
        this.maxDistanceSq = ModConfig.balance().vsBloodVisionDistanceSq.get();
        this.cachedEntityRenderStates = event.getRenderState().entityRenderStates.stream().filter(x -> x.distanceToCameraSq < this.maxDistanceSq).filter(LivingEntityRenderState.class::isInstance).mapMulti(this::createEntry).toList();
    }

    private void createEntry(EntityRenderState renderState, Consumer<IEntityEntry> consumer) {
        Integer blood = renderState.getRenderDataOrDefault(ModEntityRenderStates.BLOOD, 0);
        Boolean poisonBlood = renderState.getRenderDataOrDefault(ModEntityRenderStates.POISON_BLOOD, false);
        if (blood > 0 && !poisonBlood) {
            consumer.accept(new BloodEntityEntry(renderState, (float) blood / renderState.getRenderDataOrDefault(ModEntityRenderStates.MAX_BLOOD, 1)));
        } else if (hasGarlicVision && (poisonBlood || renderState.getRenderDataOrDefault(ModEntityRenderStates.HUNTER, false))) {
            consumer.accept(new PoisonBloodEntry(renderState));
        }
    }

    @SubscribeEvent
    public void onRenderLevelAfterWeather(RenderLevelStageEvent.AfterWeather event) {
        if (!ShaderHandler.renderer().drawAfterLevel()) {
            renderBloodVision(event);
        }
    }

    @SubscribeEvent
    public void onRenderLevelAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (ShaderHandler.renderer().drawAfterLevel()) {
            // The level's view rotation has been popped off the stack by now, the entities are submitted camera-relative without it
            Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
            modelViewStack.pushMatrix();
            modelViewStack.mul(event.getModelViewMatrix());
            try {
                renderBloodVision(event);
            } finally {
                modelViewStack.popMatrix();
            }
        }
    }

    private void renderBloodVision(RenderLevelStageEvent event) {
        if (!shouldRenderBloodVision() || this.silhouetteBuffer == null) {
            this.cachedEntityRenderStates = List.of();
            return;
        }
        PostChain chain = this.mc().getShaderManager().getPostChain(POST_CHAIN, TARGETS);
        if (chain == null) {
            this.cachedEntityRenderStates = List.of();
            return;
        }
        RenderTarget main = this.mc().getMainRenderTarget();
        RenderTarget target = getOrResizeTargets(main.width, main.height);

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.clearColorAndDepthTextures(target.getColorTexture(), 0, target.getDepthTexture(), 1.0);
        encoder.clearColorTexture(paramsTarget.getColorTexture(), ARGB.colorFromFloat(1, getBloodVisionProgress(), 0, 0));

        renderSilhouettes(event);

        FrameGraphBuilder frame = new FrameGraphBuilder();
        PostChain.TargetBundle targets = new BloodVisionTargetBundle(frame.importExternal("main", main), frame.importExternal("vampirism_blood_vision", target), frame.importExternal("vampirism_blood_vision_params", paramsTarget));
        chain.addToFrame(frame, main.width, main.height, targets);
        frame.execute(this.mc().gameRenderer.resourcePool);
    }

    private void renderSilhouettes(RenderLevelStageEvent event) {
        PoseStack poseStack = new PoseStack();
        ILevelRenderer levelRenderer = event.getLevelRenderer();
        ModelPartFeatureRenderer parts = this.mc().gameRenderer.getFeatureRenderDispatcher().vampirism$modelPartFeatureRenderer();
        ModelFeatureRenderer models = this.mc().gameRenderer.getFeatureRenderDispatcher().vampirism$modelFeatureFeatureRenderer();
        EntityRenderDispatcher dispatcher = levelRenderer.vampirism$entityRenderDispatcher();

        // make sure the draws end up in the blood vision target
        GpuTextureView colorOverride = RenderSystem.outputColorTextureOverride;
        GpuTextureView depthOverride = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = null;
        RenderSystem.outputDepthTextureOverride = null;
        try {
            for (IEntityEntry entry : this.cachedEntityRenderStates) {
                double distanceToCameraSq = entry.renderState().distanceToCameraSq;
                // full strength in the nearer half of the range (by squared distance), then fading out towards its end
                float strength = Mth.clamp((float) (2 - 2 * distanceToCameraSq / this.maxDistanceSq), 0, 1);
                if (strength <= 0) {
                    continue;
                }
                // premultiplied, so that the blur fades the clouds of far away entities out instead of darkening them
                this.silhouetteBuffer.setColor(ARGB.color(ARGB.as8BitChannel(strength), ARGB.scaleRGB(entry.color(), strength)));

                submitEntity(poseStack, event.getLevelRenderState(), entry.renderState(), dispatcher);
                for (SubmitNodeCollection value : this.nodeCollector.getSubmitsPerOrder().values()) {
                    parts.renderSolid(value, this.silhouetteBuffer, this.noOp, this.silhouetteBuffer);
                    parts.renderTranslucent(value, this.silhouetteBuffer, this.noOp, this.silhouetteBuffer);
                    models.renderSolid(value, this.silhouetteBuffer, this.noOp, this.silhouetteBuffer);
                    models.renderTranslucent(value, this.silhouetteBuffer, this.noOp, this.silhouetteBuffer);
                }
                this.nodeCollector.clear();
                this.silhouetteBuffer.endBatch();
            }
        } finally {
            RenderSystem.outputColorTextureOverride = colorOverride;
            RenderSystem.outputDepthTextureOverride = depthOverride;
            this.cachedEntityRenderStates = List.of();
        }
    }

    private void submitEntity(PoseStack poseStack, LevelRenderState levelRenderState, EntityRenderState state, EntityRenderDispatcher dispatcher) {
        Vec3 camera = levelRenderState.cameraRenderState.pos;
        // Blood vision should reveal entities regardless of invisibility, so temporarily clear the flags
        // that would otherwise make the entity renderer skip the model or draw it near-transparent.
        boolean wasInvisible = state.isInvisible;
        boolean wasInvisibleToPlayer = state instanceof LivingEntityRenderState living && living.isInvisibleToPlayer;
        state.isInvisible = false;
        if (state instanceof LivingEntityRenderState living) {
            living.isInvisibleToPlayer = false;
        }
        try {
            dispatcher.submit(state, levelRenderState.cameraRenderState, state.x - camera.x(), state.y - camera.y(), state.z - camera.z(), poseStack, this.nodeCollector);
        } finally {
            state.isInvisible = wasInvisible;
            if (state instanceof LivingEntityRenderState living) {
                living.isInvisibleToPlayer = wasInvisibleToPlayer;
            }
        }
    }

    private static RenderTarget getOrResizeTargets(int width, int height) {
        if (bloodVisionTarget == null) {
            bloodVisionTarget = new TextureTarget("Vampirism Blood Vision", width, height, true);
        } else if (bloodVisionTarget.width != width || bloodVisionTarget.height != height) {
            bloodVisionTarget.resize(width, height);
        }
        if (paramsTarget == null) {
            paramsTarget = new TextureTarget("Vampirism Blood Vision Params", 1, 1, false);
        }
        return bloodVisionTarget;
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent.Pre event) {
        if (!playerAlive()) return;
        this.lastBloodVisionTicks = this.bloodVisionTicks;
        VampirePlayer vampire = VampirePlayer.get(player());
        if (vampire.getSkillProperties().blood_vision && ModConfig.client().renderBloodVision.get() && !vampire.isGettingSundamage(level())) {
            if (this.bloodVisionTicks < BLOOD_VISION_FADE_TICKS) {
                this.bloodVisionTicks++;
            }
        } else {
            if (this.bloodVisionTicks > 0) {
                this.bloodVisionTicks = Math.max(0, this.bloodVisionTicks - 2);
            }
        }
    }

    @SubscribeEvent
    public void onWorldLoad(LevelEvent.Load event) {
        this.bloodVisionTicks = 0;
        this.lastBloodVisionTicks = 0;
    }

    public boolean shouldRenderBloodVision() {
        return this.bloodVisionTicks > 0 && Minecraft.getInstance().player != null;
    }

    private float getBloodVisionProgress() {
        float partialTicks = this.mc().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return Mth.clamp(Mth.lerp(partialTicks, this.lastBloodVisionTicks, this.bloodVisionTicks) / BLOOD_VISION_FADE_TICKS, 0, 1);
    }

    private static class BloodVisionTargetBundle implements PostChain.TargetBundle {
        private ResourceHandle<RenderTarget> main;
        private ResourceHandle<RenderTarget> bloodVision;
        private ResourceHandle<RenderTarget> params;

        private BloodVisionTargetBundle(ResourceHandle<RenderTarget> main, ResourceHandle<RenderTarget> bloodVision, ResourceHandle<RenderTarget> params) {
            this.main = main;
            this.bloodVision = bloodVision;
            this.params = params;
        }

        @Override
        public void replace(Identifier id, ResourceHandle<RenderTarget> handle) {
            if (id.equals(PostChain.MAIN_TARGET_ID)) {
                this.main = handle;
            } else if (id.equals(TARGET_ID)) {
                this.bloodVision = handle;
            } else if (id.equals(PARAMS_TARGET_ID)) {
                this.params = handle;
            } else {
                throw new IllegalArgumentException("No target with id " + id);
            }
        }

        @Override
        public @Nullable ResourceHandle<RenderTarget> get(Identifier id) {
            if (id.equals(PostChain.MAIN_TARGET_ID)) {
                return this.main;
            } else if (id.equals(TARGET_ID)) {
                return this.bloodVision;
            } else if (id.equals(PARAMS_TARGET_ID)) {
                return this.params;
            }
            return null;
        }
    }
}
