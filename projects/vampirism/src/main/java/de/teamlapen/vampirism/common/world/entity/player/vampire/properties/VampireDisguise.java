package de.teamlapen.vampirism.common.world.entity.player.vampire.properties;

import de.teamlapen.faction.api.factions.IDisguise;
import de.teamlapen.faction.api.factions.IFaction;
import de.teamlapen.faction.api.factions.IPlayableFaction;
import de.teamlapen.faction.common.util.ModCodecs;
import de.teamlapen.sync.PropertyParentSync;
import de.teamlapen.vampirism.api.util.VIdentifier;
import de.teamlapen.vampirism.common.world.entity.player.vampire.VampirePlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class VampireDisguise extends PropertyParentSync implements IDisguise {
    private final VampirePlayer vampire;
    private boolean isDisguised;
    @Nullable
    private Holder<? extends IFaction<?>> disguiseFaction;
    /**
     * Entities the player attacked while being disguised. Server only, not saved
     */
    private final Set<UUID> attackedWhileDisguised = new HashSet<>();

    public VampireDisguise(VampirePlayer vampire) {
        super(vampire);
        this.vampire = vampire;
    }

    @Override
    public void unDisguise() {
        disguiseAs(null);
    }

    @Override
    public void disguiseAs(@Nullable Holder<? extends IFaction<?>> faction) {
        if (faction != null && !this.isDisguised) {
            this.attackedWhileDisguised.clear();
        }
        this.disguiseFaction = faction;
        this.isDisguised = faction != null && !IFaction.is(faction, actualFaction());
        this.vampire.asEntity().refreshDisplayName();
    }

    @Override
    public Holder<? extends IPlayableFaction<?>> actualFaction() {
        return this.vampire.getFaction();
    }

    @Override
    public Holder<? extends IFaction<?>> getViewedFaction(@Nullable Holder<? extends IFaction<?>> viewerFaction) {
        return this.disguiseFaction == null ? actualFaction() : this.disguiseFaction;
    }

    /**
     * Remember that the player attacked the given entity, if currently disguised
     */
    public void onAttack(Entity target) {
        if (this.isDisguised) {
            this.attackedWhileDisguised.add(target.getUUID());
        }
    }

    /**
     * @return whether the player attacked the entity during the last/current disguise
     */
    public boolean hasAttackedWhileDisguised(Entity target) {
        return this.attackedWhileDisguised.contains(target.getUUID());
    }

    public void clearAttackedEntities() {
        this.attackedWhileDisguised.clear();
    }

    @Override
    public boolean isDisguised() {
        return this.isDisguised;
    }

    @Override
    protected void registerProperties() {
        this.registerProperty(VIdentifier.mod("disguise_faction")).nullable(ModCodecs.faction()).provider(() -> disguiseFaction).commonLoader(d -> {
            var old = this.disguiseFaction;
            this.disguiseFaction = d;
            this.isDisguised = disguiseFaction != null && !IFaction.is(this.disguiseFaction, actualFaction());
            return IFaction.is(old, this.disguiseFaction);
        }).register();
    }

    @Override
    protected void onPropertyChanged() {
        this.vampire.asEntity().refreshDisplayName();
    }

}
