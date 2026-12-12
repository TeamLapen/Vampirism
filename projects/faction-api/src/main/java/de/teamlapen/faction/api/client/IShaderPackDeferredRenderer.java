package de.teamlapen.faction.api.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

public interface IShaderPackDeferredRenderer {

    boolean drawAfterLevel();

    boolean isShadowPass();

    void submitCustomGeometry(SubmitNodeCollector collector, PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer renderer);

    void withLevelFog(Runnable draw);
}
