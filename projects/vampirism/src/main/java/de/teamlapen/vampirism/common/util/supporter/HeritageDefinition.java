package de.teamlapen.vampirism.common.util.supporter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Predefined heritage tree from heritages.json. Members without a parent are at the top of the tree, members whose id
 * is the player name of a supporter are that supporter's NPC.
 *
 * @param id   stored in saved worlds, so it must not change once released
 * @param name shown as the heading of the heritage instead of naming it after its founder
 */
public record HeritageDefinition(String id, Optional<Component> name, List<Member> members) {
    public static final Codec<HeritageDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(HeritageDefinition::id),
            ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(HeritageDefinition::name),
            Member.CODEC.listOf().fieldOf("members").forGetter(HeritageDefinition::members)
    ).apply(instance, HeritageDefinition::new));

    public HeritageDefinition {
        if (id.isBlank()) {
            throw new IllegalArgumentException("Heritage id cannot be blank");
        }
        if (members.isEmpty()) {
            throw new IllegalArgumentException("Heritage " + id + " has no members");
        }
        members = List.copyOf(members);

        Map<String, Member> membersById = new HashMap<>();
        for (Member member : members) {
            if (membersById.putIfAbsent(member.id(), member) != null) {
                throw new IllegalArgumentException("Duplicate heritage member id " + member.id());
            }
        }
        for (Member member : members) {
            member.parent().ifPresent(parent -> {
                if (!membersById.containsKey(parent)) {
                    throw new IllegalArgumentException("Heritage member " + member.id() + " references unknown parent " + parent);
                }
            });
            ensureAcyclic(member, membersById);
        }
    }

    private static void ensureAcyclic(Member member, Map<String, Member> membersById) {
        Set<String> visited = new HashSet<>();
        Member current = member;
        while (current.parent().isPresent()) {
            if (!visited.add(current.id())) {
                throw new IllegalArgumentException("Heritage cycle found at member " + current.id());
            }
            current = membersById.get(current.parent().orElseThrow());
        }
    }

    /**
     * @param face sprite below {@code vampirism:heritage/face/} shown for members that are not supporters. Without it the member is shown as unknown.
     */
    public record Member(String id, Optional<Component> name, Optional<String> parent, boolean lostHistory, Optional<String> face) {
        public static final Codec<Member> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(Member::id),
                ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(Member::name),
                Codec.STRING.optionalFieldOf("parent").forGetter(Member::parent),
                Codec.BOOL.optionalFieldOf("lost_history", false).forGetter(Member::lostHistory),
                Codec.STRING.optionalFieldOf("face").forGetter(Member::face)
        ).apply(instance, Member::new));

        public Member {
            if (id.isBlank()) {
                throw new IllegalArgumentException("Heritage member id cannot be blank");
            }
            face.ifPresent(path -> {
                if (path.isBlank() || !Identifier.isValidPath(path)) {
                    throw new IllegalArgumentException("Heritage member " + id + " has an invalid face " + path);
                }
            });
        }
    }
}
