package neutra1.linter.helper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import lombok.Getter;

@Getter
public class RulesFileHandler {

    public static final String RULES_FILE_NAME = "madrlint.yml";
    private final Set<Integer> disabledRules = new HashSet<>();

    /**
     * Reads the rules file of an ADR directory. The file is optional.
     */
    public RulesFileHandler(Path adrDirectory) throws IOException {
        Path rulesFile = adrDirectory.resolve(RULES_FILE_NAME);
        if (!Files.exists(rulesFile)){
            return;
        }
        Object document = new Yaml(new SafeConstructor(new LoaderOptions())).load(Files.readString(rulesFile));
        Object rules = getOnlyValue(document, "rules");
        if (!(rules instanceof Map<?, ?> ruleMap)){
            throw new IllegalArgumentException("Expected the key 'rules' with a map of rules.");
        }
        ruleMap.forEach((ruleId, settings) -> readRule(String.valueOf(ruleId), settings));
    }

    private void readRule(String ruleId, Object settings){
        if (!ruleId.matches("MADR\\d{2}")){
            throw new IllegalArgumentException("Invalid rule '" + ruleId + "'. Expected a rule ID (e.g. MADR01).");
        }
        if (!(getOnlyValue(settings, "enable") instanceof Boolean enable)){
            throw new IllegalArgumentException("Invalid rule '" + ruleId + "'. Expected 'enable: true' or 'enable: false'.");
        }
        if (!enable){
            disabledRules.add(Integer.parseInt(ruleId.substring(4)));
        }
    }

    private Object getOnlyValue(Object map, String key){
        if (map instanceof Map<?, ?> values && values.keySet().equals(Set.of(key))){
            return values.get(key);
        }
        return null;
    }
}
