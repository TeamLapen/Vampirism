package de.teamlapen.vampirism.misc.extension.client;

import de.teamlapen.vampirism.client.renderer.blockentity.HeritageResearchRenderer;
import org.jspecify.annotations.Nullable;

public interface ILecternRenderState {

    HeritageResearchRenderer.@Nullable RenderState vampirism$getHeritageResearch();

    void vampirism$setHeritageResearch(HeritageResearchRenderer.@Nullable RenderState research);
}
