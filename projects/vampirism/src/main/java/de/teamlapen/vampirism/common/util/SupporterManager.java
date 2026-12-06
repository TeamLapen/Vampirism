package de.teamlapen.vampirism.common.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.google.gson.stream.JsonReader;
import com.mojang.serialization.JsonOps;
import de.teamlapen.vampirism.VampirismMod;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.common.features.heritage.HeritageName;
import de.teamlapen.vampirism.common.util.supporter.HeritageDefinition;
import de.teamlapen.vampirism.common.util.supporter.Supporter;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class SupporterManager {
    private static final Logger LOGGER = LogManager.getLogger();

    private Map<Identifier, List<Supporter>> supporters = new HashMap<>();
    private Map<String, Supporter> supportersByPlayer = Map.of();
    private Map<String, PredefinedHeritage> heritagesByMember = Map.of();
    private Map<String, PredefinedHeritage> heritagesById = Map.of();

    /**
     * Returns a randomly picked hunter
     */
    public Supporter getRandomHunter(@NotNull RandomSource rnd) {
        List<Supporter> hunters = this.supporters.getOrDefault(VReference.HUNTER_FACTION_ID, List.of());
        if (!hunters.isEmpty()) {
            return hunters.get(rnd.nextInt(hunters.size()));
        }
        return Supporter.FALLBACK;
    }

    /**
     * Returns a randomly picked vampire
     */
    public Supporter getRandomVampire(@NotNull RandomSource rnd) {
        List<Supporter> vampires = this.supporters.getOrDefault(VReference.VAMPIRE_FACTION_ID, List.of());
        if (!vampires.isEmpty()) {
            return vampires.get(rnd.nextInt(vampires.size()));
        }
        return Supporter.FALLBACK;
    }

    /**
     * Load supporter when we have access to the registries
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLoadLevel(LevelEvent.Load event) {
        loadSupporter(event.getLevel().registryAccess());
    }

    public void loadSupporter(RegistryAccess registryAccess) {
        var ops = RegistryOps.create(JsonOps.INSTANCE, registryAccess);
        InputStream inputStream = VampirismMod.class.getResourceAsStream("/supporters.json");
        if (inputStream != null) {
            JsonReader jsonReader = new JsonReader(new InputStreamReader(inputStream));
            try (jsonReader) {
                List<Supporter> loadedSupporters = Supporter.CODEC.codec().listOf().parse(ops, JsonParser.parseReader(jsonReader)).getPartialOrThrow();
                Map<String, Supporter> supportersByPlayer = new HashMap<>();
                List<Supporter> supporters = new ArrayList<>();
                for (Supporter supporter : loadedSupporters) {
                    if (!supporter.player().isBlank() && supportersByPlayer.putIfAbsent(supporter.player(), supporter) != null) {
                        LOGGER.warn("Skipping supporter {} because the player name is already used", supporter.player());
                        continue;
                    }
                    supporters.add(supporter);
                }
                this.supporters = supporters.stream().collect(Collectors.groupingBy(Supporter::faction));
                this.supportersByPlayer = Map.copyOf(supportersByPlayer);
            } catch (JsonSyntaxException | IOException ex) {
                LOGGER.error("Failed to retrieve supporter from file", ex);
            }
        }
        loadHeritages(ops);
    }

    /**
     * Loads the predefined heritages. Supporters are referenced by their player name, so the supporters have to be loaded first.
     * Invalid heritages are skipped, so the others are still available.
     */
    private void loadHeritages(RegistryOps<JsonElement> ops) {
        InputStream inputStream = VampirismMod.class.getResourceAsStream("/heritages.json");
        if (inputStream == null) {
            return;
        }
        JsonReader jsonReader = new JsonReader(new InputStreamReader(inputStream));
        try (jsonReader) {
            Map<String, PredefinedHeritage> heritagesByMember = new HashMap<>();
            Map<String, PredefinedHeritage> heritagesById = new HashMap<>();
            JsonArray definitions = JsonParser.parseReader(jsonReader).getAsJsonArray();
            for (int i = 0; i < definitions.size(); i++) {
                try {
                    PredefinedHeritage heritage = this.createHeritage(HeritageDefinition.CODEC.parse(ops, definitions.get(i)).getOrThrow());
                    if (heritagesById.containsKey(heritage.id())) {
                        throw new IllegalStateException("Duplicate heritage id " + heritage.id());
                    }
                    for (PredefinedHeritageMember member : heritage.members()) {
                        PredefinedHeritage previous = heritagesByMember.get(member.id());
                        if (previous != null) {
                            throw new IllegalStateException("Heritage member " + member.id() + " is already part of " + previous.id());
                        }
                    }
                    heritagesById.put(heritage.id(), heritage);
                    heritage.members().forEach(member -> heritagesByMember.put(member.id(), heritage));
                } catch (RuntimeException ex) {
                    LOGGER.error("Skipping heritage #{} in heritages.json: {}", i + 1, ex.getMessage());
                }
            }
            this.heritagesByMember = Map.copyOf(heritagesByMember);
            this.heritagesById = Map.copyOf(heritagesById);
        } catch (JsonSyntaxException | IllegalStateException | IOException ex) {
            LOGGER.error("Failed to retrieve heritages from file", ex);
        }
    }

    private PredefinedHeritage createHeritage(HeritageDefinition definition) {
        List<PredefinedHeritageMember> members = definition.members().stream()
                .map(member -> new PredefinedHeritageMember(member.id(), this.resolveHeritageMemberName(definition, member), member.parent().orElse(null), member.lostHistory(), this.resolveHeritageMemberFace(member)))
                .toList();
        HeritageName name = definition.name().map(text -> parseHeritageName(text.getString(), "Heritage " + definition.id())).orElse(null);
        return new PredefinedHeritage(definition.id(), name, members);
    }

    public Stream<Supporter> getSupporter() {
        return supporters.values().stream().flatMap(List::stream);
    }

    public Optional<Supporter> getSupporter(String player) {
        return Optional.ofNullable(this.supportersByPlayer.get(player));
    }

    public Optional<PredefinedHeritage> getPredefinedHeritage(String memberId) {
        return Optional.ofNullable(this.heritagesByMember.get(memberId));
    }

    public Optional<PredefinedHeritage> getPredefinedHeritageById(String id) {
        return Optional.ofNullable(this.heritagesById.get(id));
    }

    private HeritageName resolveHeritageMemberName(HeritageDefinition heritage, HeritageDefinition.Member member) {
        Supporter supporter = this.supportersByPlayer.get(member.id());
        if (member.name().isPresent()) {
            if (supporter != null) {
                throw new IllegalStateException("Heritage member " + member.id() + " must use its supporter name instead of defining a duplicate name");
            }
            return parseHeritageName(member.name().orElseThrow().getString(), "Heritage member " + member.id());
        }
        if (supporter == null) {
            if (member.lostHistory() && member.parent().isEmpty()) {
                // a nameless root only shows the lost history above its children
                return HeritageName.EMPTY;
            }
            // most likely a supporter that was renamed or removed, which should not break the heritage
            LOGGER.warn("Heritage member {} of {} is neither a supporter nor has a name", member.id(), heritage.id());
            return HeritageName.literal(member.id());
        }
        return HeritageName.literal(supporter.name().getString());
    }

    private static HeritageName parseHeritageName(String text, String owner) {
        HeritageName name;
        try {
            name = HeritageName.parse(text);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(owner + " has an invalid name: " + e.getMessage(), e);
        }
        if (name.plain().isBlank()) {
            throw new IllegalStateException(owner + " has a blank name");
        }
        return name;
    }

    private @Nullable String resolveHeritageMemberFace(HeritageDefinition.Member member) {
        if (member.face().isPresent() && this.supportersByPlayer.containsKey(member.id())) {
            throw new IllegalStateException("Heritage member " + member.id() + " must use its supporter skin instead of defining a face");
        }
        return member.face().orElse(null);
    }

    public record PredefinedHeritage(String id, @Nullable HeritageName name, List<PredefinedHeritageMember> members) {
        public PredefinedHeritage {
            members = List.copyOf(members);
        }
    }

    public record PredefinedHeritageMember(String id, HeritageName name, @Nullable String parentId, boolean lostHistory, @Nullable String face) {
    }

}
