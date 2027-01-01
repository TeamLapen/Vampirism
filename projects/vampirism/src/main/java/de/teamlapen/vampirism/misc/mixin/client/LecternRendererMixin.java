package de.teamlapen.vampirism.misc.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import de.teamlapen.vampirism.client.renderer.blockentity.HeritageResearchRenderer;
import de.teamlapen.vampirism.misc.extension.client.ILecternRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.LecternRenderer;
import net.minecraft.client.renderer.blockentity.state.LecternRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LecternRenderer.class)
public class LecternRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/LecternBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/LecternRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At("TAIL"))
    private void vampirism$extractHeritageResearch(LecternBlockEntity blockEntity, LecternRenderState state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress, CallbackInfo ci) {
        ((ILecternRenderState) state).vampirism$setHeritageResearch(state.hasBook ? HeritageResearchRenderer.extract(blockEntity, cameraPosition) : null);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/LecternRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("TAIL"))
    private void vampirism$submitHeritageResearch(LecternRenderState state, PoseStack poseStack, SubmitNodeCollector nodeCollector, CameraRenderState camera, CallbackInfo ci) {
        HeritageResearchRenderer.RenderState research = ((ILecternRenderState) state).vampirism$getHeritageResearch();
        if (research != null) {
            HeritageResearchRenderer.submit(research, poseStack, nodeCollector, camera);
        }
    }

    /**
     * The runes circle outside the vanilla bounds and would disappear at the edge of the screen
     */
    @ModifyReturnValue(method = "getRenderBoundingBox(Lnet/minecraft/world/level/block/entity/LecternBlockEntity;)Lnet/minecraft/world/phys/AABB;", at = @At("RETURN"))
    private AABB vampirism$includeHeritageResearch(AABB original) {
        return original.inflate(0.25, 0, 0.25).expandTowards(0, 0.75, 0);
    }
}
