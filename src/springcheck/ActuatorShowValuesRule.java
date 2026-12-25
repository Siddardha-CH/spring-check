package springcheck;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Flags the actuator env and configprops endpoints when they are configured
 * to show the values of secrets to everyone, for example
 * {@code management.endpoint.env.show-values=ALWAYS}. These endpoints mask
 * sensitive values by default, so passwords and tokens stay hidden unless
 * someone turns masking off. {@code when_authorized} and {@code never} are
 * not flagged.
 */
public class ActuatorShowValuesRule implements Rule {

    private static final Pattern PROPERTY = setting(
            "management\\.endpoint\\.(?:env|configprops)\\.show-?values");
    private static final Pattern YAML = setting(
            "(?:(?:(?:management\\.)?endpoint\\.)?(?:env|configprops)\\.)?show-?values");

    private static Pattern setting(String name) {
        return Pattern.compile(
                "(?i)^\\s*" + name + "\\s*[=:]\\s*[\"']?always\\s*(?:#.*)?$");
    }

    @Override
    public String name() {
        return "actuator-show-values";
    }

    @Override
    public boolean checks(String path) {
        String lower = path.toLowerCase();
        String file = lower.substring(lower.lastIndexOf('/') + 1);
        return (file.startsWith("application") || file.startsWith("bootstrap"))
                && (file.endsWith(".properties") || file.endsWith(".yml") || file.endsWith(".yaml"))
                && !lower.contains("src/test/");
    }

    @Override
    public List<Problem> run(String path, List<String> lines) {
        String lower = path.toLowerCase();
        boolean yaml = lower.endsWith(".yml") || lower.endsWith(".yaml");
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if ((yaml ? YAML : PROPERTY).matcher(lines.get(i)).matches()) {
                problems.add(new Problem(path, i + 1, name(),
                        "This prints the values of secrets in plain text to anyone who can reach the endpoint. "
                                + "Use never, or when_authorized only if the endpoint is secured."));
            }
        }
        return problems;
    }
}
