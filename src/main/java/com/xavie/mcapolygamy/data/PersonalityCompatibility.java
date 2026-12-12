package com.xavie.mcapolygamy.data;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Exact implementation of the 6-trait personality compatibility matrix from
 * "Tabla de compatibilidades.xlsx" (16 MCA personalities, 136 symmetric pairs).
 */
public class PersonalityCompatibility {

    public record TraitProfile(
            int pace,
            int sociability,
            int playfulness,
            int warmth,
            int reactivity,
            int supportNeed
    ) {}

    public enum Category {
        COMPATIBLE,
        MEDIUM,
        LOW
    }

    public record JealousyPenalty(int hearts, int mood, double score, Category category) {}

    private static final double W_PACE = 24.0;
    private static final double W_SOCIABILITY = 16.0;
    private static final double W_PLAYFULNESS = 12.0;
    private static final double W_WARMTH = 18.0;
    private static final double W_CALM = 14.0;
    private static final double W_CROSS_SUPPORT = 16.0;
    private static final double W_MAX_FRICTION = 12.0;

    private static final Map<String, TraitProfile> PROFILES;

    static {
        Map<String, TraitProfile> map = new HashMap<>();
        map.put("confident", new TraitProfile(7, 7, 5, 6, 4, 3));
        map.put("peppy", new TraitProfile(10, 8, 8, 7, 5, 3));
        map.put("friendly", new TraitProfile(6, 8, 5, 9, 2, 3));
        map.put("flirty", new TraitProfile(7, 8, 8, 7, 4, 3));
        map.put("playful", new TraitProfile(8, 7, 10, 7, 4, 4));
        map.put("gloomy", new TraitProfile(3, 3, 2, 4, 6, 8));
        map.put("sensitive", new TraitProfile(5, 5, 4, 7, 7, 9));
        map.put("greedy", new TraitProfile(7, 5, 3, 3, 7, 4));
        map.put("odd", new TraitProfile(6, 4, 8, 5, 4, 5));
        map.put("crabby", new TraitProfile(5, 3, 2, 2, 9, 4));
        map.put("extroverted", new TraitProfile(8, 10, 7, 7, 4, 3));
        map.put("introverted", new TraitProfile(3, 2, 4, 6, 3, 5));
        map.put("relaxed", new TraitProfile(2, 4, 5, 7, 1, 3));
        map.put("anxious", new TraitProfile(6, 3, 3, 6, 8, 10));
        map.put("peaceful", new TraitProfile(3, 4, 3, 9, 1, 4));
        map.put("upbeat", new TraitProfile(8, 7, 7, 8, 3, 2));
        PROFILES = Collections.unmodifiableMap(map);
    }

    public static String normalizeKey(String idOrName) {
        if (idOrName == null || idOrName.isBlank()) {
            return "unassigned";
        }
        String lower = idOrName.toLowerCase(Locale.ROOT);
        int colon = lower.lastIndexOf(':');
        if (colon >= 0 && colon + 1 < lower.length()) {
            lower = lower.substring(colon + 1);
        }
        return lower;
    }

    public static double computeScore(String personalityA, String personalityB) {
        TraitProfile a = PROFILES.get(normalizeKey(personalityA));
        TraitProfile b = PROFILES.get(normalizeKey(personalityB));
        if (a == null || b == null) {
            return 0.65; // Neutral fallback for UNASSIGNED or custom traits
        }

        double f = W_PACE * (1.0 - Math.abs(a.pace() - b.pace()) / 10.0);
        double g = W_SOCIABILITY * (1.0 - Math.abs(a.sociability() - b.sociability()) / 10.0);
        double h = W_PLAYFULNESS * (1.0 - Math.abs(a.playfulness() - b.playfulness()) / 10.0);
        double i = W_WARMTH * (a.warmth() + b.warmth()) / 20.0;
        double j = W_CALM * (20.0 - a.reactivity() - b.reactivity()) / 20.0;
        double k = W_CROSS_SUPPORT * (1.0 - (a.supportNeed() * (10.0 - b.warmth()) + b.supportNeed() * (10.0 - a.warmth())) / 200.0);
        double l = -W_MAX_FRICTION * a.reactivity() * b.reactivity() / 100.0;

        double raw = Math.round(f + g + h + i + j + k + l) / 100.0;
        return Math.max(0.0, Math.min(1.0, raw));
    }

    public static Category categorize(double score) {
        if (score >= 0.75) {
            return Category.COMPATIBLE;
        }
        if (score >= 0.60) {
            return Category.MEDIUM;
        }
        return Category.LOW;
    }

    public static JealousyPenalty computeDirectPenalty(String existingPersonality, String newPersonality, boolean usePersonality) {
        if (!usePersonality) {
            return new JealousyPenalty(-10, -20, 0.65, Category.MEDIUM);
        }
        double score = computeScore(existingPersonality, newPersonality);
        Category category = categorize(score);
        return switch (category) {
            case COMPATIBLE -> new JealousyPenalty(-5, -10, score, category);
            case MEDIUM -> new JealousyPenalty(-10, -20, score, category);
            case LOW -> new JealousyPenalty(-15, -30, score, category);
        };
    }

    public static JealousyPenalty computePenalty(String existingPersonality, String newPersonality, boolean wasEngaged, boolean usePersonality) {
        if (!usePersonality) {
            int hearts = wasEngaged ? -5 : -10;
            int mood = wasEngaged ? -8 : -20;
            return new JealousyPenalty(hearts, mood, 0.65, Category.MEDIUM);
        }

        double score = computeScore(existingPersonality, newPersonality);
        Category category = categorize(score);
        return switch (category) {
            case COMPATIBLE -> new JealousyPenalty(wasEngaged ? -2 : -5, wasEngaged ? -4 : -10, score, category);
            case MEDIUM -> new JealousyPenalty(wasEngaged ? -5 : -10, wasEngaged ? -8 : -20, score, category);
            case LOW -> new JealousyPenalty(wasEngaged ? -8 : -15, wasEngaged ? -14 : -30, score, category);
        };
    }
}
