package de.teamlapen.vampirism.misc.mixin.client;

import de.teamlapen.vampirism.client.renderer.blockentity.HeritageResearchRenderer;
import de.teamlapen.vampirism.misc.extension.client.ILecternRenderState;
import net.minecraft.client.renderer.blockentity.state.LecternRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LecternRenderState.class)
public class LecternRenderStateMixin implements ILecternRenderState {

    @Unique
    private HeritageResearchRenderer.@Nullable RenderState vampirism$heritageResearch;

    @Override
    public HeritageResearchRenderer.@Nullable RenderState vampirism$getHeritageResearch() {
        return this.vampirism$heritageResearch;
    }

    @Override
    public void vampirism$setHeritageResearch(HeritageResearchRenderer.@Nullable RenderState research) {
        this.vampirism$heritageResearch = research;
    }
}
