package com.oalgocraft.core.progression;

import java.util.List;

public final class AgeKeys {
    private static final List<String> KEYS = List.of(
            "primitive", "stone", "copper", "bronze", "iron", "medieval", "renaissance", "industrial",
            "electrical", "atomic", "futuristic", "cosmic", "divine", "dimensional", "oblivion", "singularity");

    private AgeKeys() {
    }

    public static String key(int age) {
        if (age < 1 || age > KEYS.size()) throw new IllegalArgumentException("Age must be 1..16: " + age);
        return KEYS.get(age - 1);
    }
}
