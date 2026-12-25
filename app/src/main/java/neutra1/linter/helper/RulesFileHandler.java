package neutra1.linter.helper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import lombok.Getter;
import neutra1.linter.models.enums.CountUnit;
import neutra1.linter.models.enums.RegexScope;
import neutra1.linter.models.enums.Section;
import neutra1.linter.rules.CustomRule;
import neutra1.linter.rules.impl.file.CountRule;
import neutra1.linter.rules.impl.file.RegexRule;

@Getter
public class RulesFileHandler {

    public static final String RULES_FILE_NAME = "madrlint.yml";
    private final Set<Integer> disabledRules = new HashSet<>();
    private final List<CustomRule> customRules = new ArrayList<>();

    /**
     * Reads the rules file of an ADR directory. The file is optional.
     */
    public RulesFileHandler(Path adrDirectory, Set<Integer> ruleNumbers) throws IOException {
        Path rulesFile = adrDirectory.resolve(RULES_FILE_NAME);
        // A broken link is an error, not a missing file
        if (Files.notExists(rulesFile, LinkOption.NOFOLLOW_LINKS)){
            return;
        }
        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setAllowDuplicateKeys(false);
        Object document = new Yaml(new SafeConstructor(loaderOptions)).load(Files.readString(rulesFile));
        Map<?, ?> rules = getSetting(getSettings(document, "rules"), "rules", Map.class, null);
        rules.forEach((ruleId, settings) -> readRule(String.valueOf(ruleId), settings, ruleNumbers));
    }

    private void readRule(String ruleId, Object settings, Set<Integer> ruleNumbers){
        try {
            if (ruleId.matches("MADR\\d{2}") && ruleNumbers.contains(Integer.parseInt(ruleId.substring(4)))){
                if (!getSetting(getSettings(settings, "enable"), "enable", Boolean.class, null)){
                    disabledRules.add(Integer.parseInt(ruleId.substring(4)));
                }
            }
            else if (ruleId.matches("[a-z][a-z0-9-]*")){
                readCustomRule(ruleId, getSettings(settings, "enable", "message", "count", "regex"));
            }
            else {
                throw new IllegalArgumentException("Expected a rule ID (e.g. MADR01) or the name of a custom rule (e.g. no-todo).");
            }
        }
        catch (IllegalArgumentException e){
            throw new IllegalArgumentException("Invalid rule '" + ruleId + "'. " + e.getMessage(), e);
        }
    }

    private void readCustomRule(String ruleName, Map<?, ?> settings){
        boolean enable = getSetting(settings, "enable", Boolean.class, true);
        String message = getSetting(settings, "message", String.class, null);
        // Neither a control character nor '##[', which could start a GitHub Actions workflow command
        if (!message.matches("\\P{Cc}+") || message.contains("##[")){
            throw new IllegalArgumentException("Expected 'message' with one line of plain text.");
        }
        if (settings.containsKey("count") == settings.containsKey("regex")){
            throw new IllegalArgumentException("Expected either 'count' or 'regex'.");
        }
        CustomRule customRule = settings.containsKey("count") ? readCountRule(ruleName, message, settings.get("count")) : readRegexRule(ruleName, message, settings.get("regex"));
        if (enable){
            customRules.add(customRule);
        }
    }

    private CountRule readCountRule(String ruleName, String message, Object settings){
        Map<?, ?> count = getSettings(settings, "section", "includeSubsections", "unit", "most");
        CountUnit unit = CountUnit.fromLabel(getSetting(count, "unit", String.class, null));
        int most = getSetting(count, "most", Integer.class, null);
        if (most < 0){
            throw new IllegalArgumentException("Expected 'most' with a value of 0 or more.");
        }
        return new CountRule(ruleName, message, getSections(count.get("section")), getSetting(count, "includeSubsections", Boolean.class, false), unit, most);
    }

    private RegexRule readRegexRule(String ruleName, String message, Object settings){
        Map<?, ?> regex = getSettings(settings, "section", "includeSubsections", "scope", "pattern");
        RegexScope scope = RegexScope.fromLabel(getSetting(regex, "scope", String.class, RegexScope.PARAGRAPH.toString()));
        Pattern pattern = Pattern.compile(getSetting(regex, "pattern", String.class, null));
        if (scope == RegexScope.METADATA && regex.containsKey("section")){
            throw new IllegalArgumentException("Expected no 'section' with the scope " + scope + ".");
        }
        if (regex.containsKey("includeSubsections") && !regex.containsKey("section")){
            throw new IllegalArgumentException("Expected 'includeSubsections' with a 'section'.");
        }
        boolean includeSubsections = getSetting(regex, "includeSubsections", Boolean.class, false);
        if (scope == RegexScope.HEADING && regex.containsKey("section") && !includeSubsections){
            throw new IllegalArgumentException("Expected 'includeSubsections: true' with a 'section' and the scope " + scope + ".");
        }
        List<Section> sections = regex.containsKey("section") ? getSections(regex.get("section")) : List.of();
        return new RegexRule(ruleName, message, sections, includeSubsections, scope, pattern);
    }

    private List<Section> getSections(Object setting){
        List<?> names = (setting instanceof List<?> list) ? list : Arrays.asList(setting);
        List<Section> sections = Arrays.stream(Section.values()).filter(section -> names.contains(section.name())).toList();
        if (names.isEmpty() || sections.size() != names.size()){
            throw new IllegalArgumentException("Expected 'section' with one or more of: " + Arrays.toString(Section.values()) + ".");
        }
        return sections;
    }

    private Map<?, ?> getSettings(Object value, String... permittedKeys){
        if (value instanceof Map<?, ?> settings && Arrays.asList(permittedKeys).containsAll(settings.keySet())){
            return settings;
        }
        throw new IllegalArgumentException("Expected a map with no other key than: " + String.join(", ", permittedKeys) + ".");
    }

    /**
     * Returns the value of a key, or the default value if the key is missing. A key without default value is mandatory.
     */
    private <T> T getSetting(Map<?, ?> settings, String key, Class<T> type, T defaultValue){
        Object value = settings.containsKey(key) ? settings.get(key) : defaultValue;
        if (!type.isInstance(value)){
            throw new IllegalArgumentException("Expected '" + key + "' with a value of type " + type.getSimpleName() + ".");
        }
        return type.cast(value);
    }
}
