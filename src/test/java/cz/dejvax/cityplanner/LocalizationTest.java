package cz.dejvax.cityplanner;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class LocalizationTest {
    @Test void bothLanguagesCoverEveryCatalogMessageWithMatchingPlaceholders() throws Exception {
        try (var cs = getClass().getResourceAsStream("/assets/dejvax_city_planner/lang/cs_cz.json");
             var en = getClass().getResourceAsStream("/assets/dejvax_city_planner/lang/en_us.json");
             var defaults = getClass().getResourceAsStream("/cityplanner-texts.json")) {
            var czech=JsonParser.parseReader(new InputStreamReader(cs,StandardCharsets.UTF_8)).getAsJsonObject();
            var english=JsonParser.parseReader(new InputStreamReader(en,StandardCharsets.UTF_8)).getAsJsonObject();
            var catalog=JsonParser.parseReader(new InputStreamReader(defaults,StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(czech.keySet(),english.keySet());
            assertTrue(czech.keySet().containsAll(catalog.keySet()));
            var placeholders=java.util.regex.Pattern.compile("%(?:[0-9.]*[sf]|%)");
            for(var key:czech.keySet()) {
                assertFalse(czech.get(key).getAsString().isBlank(),key);
                assertFalse(english.get(key).getAsString().isBlank(),key);
                assertEquals(placeholders.matcher(czech.get(key).getAsString()).results().map(java.util.regex.MatchResult::group).toList(),
                    placeholders.matcher(english.get(key).getAsString()).results().map(java.util.regex.MatchResult::group).toList(),key);
            }
        }
    }
}
