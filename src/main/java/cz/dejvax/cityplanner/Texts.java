package cz.dejvax.cityplanner;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Function;

/** Localizable engine messages without a client dependency. Standalone tools use Czech. */
public final class Texts {
    private static final Map<String,String> DEFAULTS;
    static {
        try (var stream = Texts.class.getResourceAsStream("/cityplanner-texts.json")) {
            if (stream == null) throw new IllegalStateException("Missing City Planner text catalog");
            DEFAULTS = Map.copyOf(new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), new TypeToken<Map<String,String>>() {}.getType()));
        } catch (java.io.IOException e) { throw new ExceptionInInitializerError(e); }
    }
    private static volatile Function<String,String> resolver = key -> DEFAULTS.getOrDefault(key, key);
    public static void setResolver(Function<String,String> value) { resolver = java.util.Objects.requireNonNull(value); }
    public static String get(String key) { return resolver.apply(key); }
    /** Enum labels can be created before the client language has finished loading. */
    public static String label(String value) {
        if (DEFAULTS.containsKey(value)) return get(value);
        for (var entry : DEFAULTS.entrySet()) if (entry.getValue().equals(value)) return get(entry.getKey());
        return value;
    }
    private Texts() {}
}
