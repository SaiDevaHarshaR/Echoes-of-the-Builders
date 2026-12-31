package com.ancientbuilders.ai;

import java.util.Locale;

public enum AiProviderType {
    GEMINI,
    COHERE,
    OPENROUTER,
    CUSTOM;

    public static AiProviderType fromConfig(String value) {
        if (value == null) return GEMINI;
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return GEMINI;
        }
    }
}
