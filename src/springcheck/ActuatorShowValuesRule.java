package springcheck;

import java.nio.file.Path;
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
public final class ActuatorShowValuesRule implements Rule {

    private static final Pattern PROPERTY = setting(
            "management\\.endpoint\\.(?:env|configprops)\\.show-?values");
    private static final Pattern YAML = setting(
            "(?:(?:(?:management\\.)?endpoint\\.)?(?:env|configprops)\\.)?show-?values");

    private static Pattern setting(String name) {
        return Pattern.compile(
                "(?i)^\\s*" + name + "\\s*[=:]\\s*[\"']?always\\s*(?:#.*)?$");
    }

    @Override
    public String id() {
        return "actuator-show-values";
    }

    @Override
    public String summary() {
        return "Actuator shows the values of secrets";
    }

    @Override
    public boolean checks(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        String path = file.toString().replace('\\', '/').toLowerCase();
        return (name.startsWith("application") || name.startsWith("bootstrap"))
                && (name.endsWith(".properties") || name.endsWith(".yml") || name.endsWith(".yaml"))
                && !path.contains("src/test/");
    }

    @Override
    public List<Problem> run(Path file, List<String> lines) {
        boolean yaml = file.toString().toLowerCase().endsWith(".yml")
                || file.toString().toLowerCase().endsWith(".yaml");
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if ((yaml ? YAML : PROPERTY).matcher(lines.get(i)).matches()) {
                problems.add(new Problem(id(), file, i + 1,
                        "This prints the values of secrets in plain text to anyone who can reach the endpoint. "
                                + "Use never, or when_authorized only if the endpoint is secured."));
            }
        }
        return problems;
    }
}
