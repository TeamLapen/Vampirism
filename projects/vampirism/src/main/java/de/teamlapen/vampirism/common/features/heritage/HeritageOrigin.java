package de.teamlapen.vampirism.common.features.heritage;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum HeritageOrigin implements StringRepresentable {
    INDEPENDENT("independent"),
    INHERITED("inherited");

    public static final Codec<HeritageOrigin> CODEC = StringRepresentable.fromEnum(HeritageOrigin::values);

    private final String name;

    HeritageOrigin(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
