package de.teamlapen.vampirism.common.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.google.gson.stream.JsonReader;
import com.mojang.serialization.JsonOps;
import de.teamlapen.vampirism.VampirismMod;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.common.util.supporter.Supporter;
import de.teamlapen.vampirism.common.world.heritage.HeritageName;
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
        InputStream inputStream = VampirismMod.class.getResourceAsStream("/supporters.json");
        if (inputStream != null) {
            JsonReader jsonReader = new JsonReader(new InputStreamReader(inputStream));
            try (jsonReader) {
                var ops = RegistryOps.create(JsonOps.INSTANCE, registryAccess);
                List<Supporter> loadedSupporters = Supporter.CODEC.codec().listOf().parse(ops, JsonParser.parseReader(jsonReader)).getPartialOrThrow();
                Map<String, Supporter> supportersByPlayer = new HashMap<>();
                for (Supporter supporter : loadedSupporters) {
                    if (!supporter.player().isBlank() && supportersByPlayer.putIfAbsent(supporter.player(), supporter) != null) {
                        throw new IllegalStateException("Duplicate supporter player name " + supporter.player());
                    }
                }
                Map<String, PredefinedHeritage> heritagesByMember = new HashMap<>();
                Map<String, PredefinedHeritage> heritagesById = new HashMap<>();
                for (Supporter supporter : loadedSupporters) {
                    if (supporter.heritage().isEmpty()) {
                        continue;
                    }
                    if (supporter.player().isBlank()) {
                        throw new IllegalStateException("Supporter with predefined heritage must define a player name");
                    }

                    Supporter.Heritage heritage = supporter.heritage().orElseThrow();
                    if (heritage.members().stream().noneMatch(member -> member.id().equals(supporter.player()))) {
                        throw new IllegalStateException("Predefined heritage for " + supporter.player() + " does not contain its supporter");
                    }

                    List<PredefinedHeritageMember> members = heritage.members().stream()
                            .map(member -> new PredefinedHeritageMember(member.id(), resolveHeritageMemberName(member, supportersByPlayer), member.parent().orElse(null), member.lostHistory(), resolveHeritageMemberFace(member, supportersByPlayer)))
                            .toList();
                    HeritageName heritageName = heritage.name().map(name -> parseHeritageName(name.getString(), "Predefined heritage for " + supporter.player())).orElse(null);
                    PredefinedHeritage predefinedHeritage = new PredefinedHeritage(supporter.player(), heritageName, members);
                    heritagesById.put(supporter.player(), predefinedHeritage);
                    for (PredefinedHeritageMember member : members) {
                        PredefinedHeritage previous = heritagesByMember.putIfAbsent(member.id(), predefinedHeritage);
                        if (previous != null) {
                            throw new IllegalStateException("Predefined heritage member " + member.id() + " is defined by both " + previous.id() + " and " + supporter.player());
                        }
                    }
                }
                this.supporters = loadedSupporters.stream().collect(Collectors.groupingBy(Supporter::faction));
                this.supportersByPlayer = Map.copyOf(supportersByPlayer);
                this.heritagesByMember = Map.copyOf(heritagesByMember);
                this.heritagesById = Map.copyOf(heritagesById);
            } catch (JsonSyntaxException | IOException ex) {
                LOGGER.error("Failed to retrieve supporter from file", ex);
            }
        }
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

    private static HeritageName resolveHeritageMemberName(Supporter.Member member, Map<String, Supporter> supportersByPlayer) {
        Supporter supporter = supportersByPlayer.get(member.id());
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
            throw new IllegalStateException("Heritage member " + member.id() + " must define a name because it is not a supporter (only a root with lost history may omit it)");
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

    private static @Nullable String resolveHeritageMemberFace(Supporter.Member member, Map<String, Supporter> supportersByPlayer) {
        if (member.face().isPresent() && supportersByPlayer.containsKey(member.id())) {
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
