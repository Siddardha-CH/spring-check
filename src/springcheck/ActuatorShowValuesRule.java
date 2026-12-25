package springcheck;

import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Flags actuator env/configprops endpoints configured to show the values of
 * secrets to everyone, for example
 * {@code management.endpoint.env.show-values=ALWAYS}. The endpoints mask
 * sensitive values by default; {@code ALWAYS} prints passwords and tokens in
 * plain text to anyone who can reach the endpoint. {@code WHEN_AUTHORIZED}
 * and {@code NEVER} are not flagged.
 */
public final class ActuatorShowValuesRule implements Rule {

    private static final Pattern PROPERTIES = Pattern.compile(
            "(?im)^[ \\t]*management\\.endpoint\\.(?:env|configprops)\\.show-?values[ \\t]*[=:][ \\t]*[\"']?always\\b");
    private static final Pattern YAML = Pattern.compile(
            "(?im)^[ \\t]*(?:(?:(?:management\\.)?endpoint\\.)?(?:env|configprops)\\.)?show-?values[ \\t]*:[ \\t]*[\"']?always\\b");

    @Override
    public String id() {
        return "actuator-show-values";
    }

    @Override
    public String title() {
        return "Actuator shows the values of secrets";
    }

    @Override
    public Severity severity() {
        return Severity.WARNING;
    }

    @Override
    public List<Finding> check(Path file, String text) {
        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".properties")) {
            return Lines.findAll(file, text, PROPERTIES, id(), severity(),
                    "This prints the values of secrets in plain text to anyone who can reach the endpoint. "
                            + "Remove it, or use when_authorized only if the endpoint is secured.");
        }
        if (name.endsWith(".yml") || name.endsWith(".yaml")) {
            return Lines.findAll(file, text, YAML, id(), severity(),
                    "This prints the values of secrets in plain text to anyone who can reach the endpoint. "
                            + "Remove it, or use when_authorized only if the endpoint is secured.");
        }
        return List.of();
    }
}
