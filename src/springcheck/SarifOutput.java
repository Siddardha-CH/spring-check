package springcheck;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Writes SARIF 2.1.0 for GitHub code scanning, built by hand like JsonOutput. */
public final class SarifOutput {
    private static final String SCHEMA = "https://json.schemastore.org/sarif-2.1.0.json";
    // Every result is a warning: spring-check is a helper, not a security scanner.
    private static final String LEVEL = "warning";

    private SarifOutput() {
    }

    /** One run, with a rule for each registered rule and a result for each problem. */
    static String log(List<Problem> problems, Path base) {
        List<String> rules = Rules.all().stream().map(SarifOutput::rule).toList();
        List<String> results = problems.stream().map(problem -> result(problem, base)).toList();
        return "{\n"
                + "  \"$schema\": " + JsonOutput.quote(SCHEMA) + ",\n"
                + "  \"version\": \"2.1.0\",\n"
                + "  \"runs\": [\n"
                + "    {\n"
                + "      \"tool\": {\n"
                + "        \"driver\": {\n"
                + "          \"name\": \"spring-check\",\n"
                + "          \"rules\": " + JsonOutput.array(rules, "          ") + "\n"
                + "        }\n"
                + "      },\n"
                + "      \"results\": " + JsonOutput.array(results, "      ") + "\n"
                + "    }\n"
                + "  ]\n"
                + "}";
    }

    /**
     * The file as a relative URI, the way GitHub matches paths: forward slashes, and every byte
     * except letters, digits and - . _ ~ / percent-encoded. A path outside base keeps its ../ parts.
     */
    static String uri(String file, Path base) {
        Path path = Path.of(file).normalize();
        if (path.isAbsolute()) {
            path = base.relativize(path).normalize();
        }
        String text = path.toString().replace('\\', '/');
        StringBuilder out = new StringBuilder();
        for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
            char c = (char) (b & 0xff);
            if (isUnreserved(c) || c == '/') {
                out.append(c);
            } else {
                out.append(String.format("%%%02X", b & 0xff));
            }
        }
        return out.toString();
    }

    private static boolean isUnreserved(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || "-._~".indexOf(c) >= 0;
    }

    /** The rule name as a short title: "field-injection" becomes "Field injection". */
    static String title(String name) {
        return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1).replace('-', ' ');
    }

    private static String rule(Rule rule) {
        return "{\"id\": " + JsonOutput.quote(rule.name())
                + ", \"shortDescription\": {\"text\": " + JsonOutput.quote(title(rule.name())) + "}"
                + ", \"defaultConfiguration\": {\"level\": " + JsonOutput.quote(LEVEL) + "}}";
    }

    private static String result(Problem problem, Path base) {
        return "{\"ruleId\": " + JsonOutput.quote(problem.rule())
                + ", \"level\": " + JsonOutput.quote(LEVEL)
                + ", \"message\": {\"text\": " + JsonOutput.quote(problem.message()) + "}"
                + ", \"locations\": [{\"physicalLocation\": {\"artifactLocation\": {\"uri\": "
                + JsonOutput.quote(uri(problem.file(), base))
                + "}, \"region\": {\"startLine\": " + problem.line() + "}}}]}";
    }
}
